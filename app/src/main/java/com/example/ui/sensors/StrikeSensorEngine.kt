package com.example.ui.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

enum class SensorMountMode(
    val label: String,
    val hint: String,
    val triggerDeltaG: Float,
    val powerFullScaleG: Float,
    val speedScaleFactor: Float,
) {
    BAG_STRAP(
        label = "Heavy Bag",
        hint = "Mount tightly to bag top/side strap",
        triggerDeltaG = 1.45f,
        powerFullScaleG = 11.5f,
        speedScaleFactor = 1.15f,
    ),
    BODY_MOUNT(
        label = "Waist / Pocket",
        hint = "Tight armband or waist belt during kicks",
        triggerDeltaG = 1.85f,
        powerFullScaleG = 12.5f,
        speedScaleFactor = 1.05f,
    ),
    HAND_SHADOW(
        label = "Hand Snap",
        hint = "Grip securely for shadow/pad snap speed",
        triggerDeltaG = 2.10f,
        powerFullScaleG = 14.0f,
        speedScaleFactor = 1.00f,
    ),
}

enum class StrikePowerTier(val label: String) {
    LIGHT("LIGHT"),
    SNAP("SNAP"),
    SOLID("SOLID"),
    HEAVY("HEAVY"),
    KO("KO POWER"),
}

data class StrikeEvent(
    val id: Long,
    val strikeNumber: Int,
    val peakG: Float,
    val speedKmh: Float,
    val speedMs: Float,
    val powerScore: Int, // 1..100
    val tier: StrikePowerTier,
    val timestampElapsedMs: Long,
    val sessionSecond: Int,
)

data class StrikeSensorSnapshot(
    val isSensorAvailable: Boolean = true,
    val usingLinearAccel: Boolean = false,
    val isMonitoring: Boolean = false,
    val mountMode: SensorMountMode = SensorMountMode.BAG_STRAP,
    val liveG: Float = 0f,
    val baselineG: Float = 0f,
    val effectiveThresholdG: Float = SensorMountMode.BAG_STRAP.triggerDeltaG,
    val peakG: Float = 0f,
    val avgG: Float = 0f,
    val peakSpeedKmh: Float = 0f,
    val avgSpeedKmh: Float = 0f,
    val peakPowerScore: Int = 0,
    val totalStrikes: Int = 0,
    val strikesPerMinute: Int = 0,
    val currentCombo: Int = 0,
    val bestCombo: Int = 0,
    val lastStrike: StrikeEvent? = null,
    val recentStrikes: List<StrikeEvent> = emptyList(),
    val waveform: List<Float> = List(StrikeSensorEngine.WAVEFORM_SIZE) { 0f },
)

/**
 * Real-time Android accelerometer strike peak & speed detector.
 * Prefers TYPE_LINEAR_ACCELERATION (hardware gravity removal) with an automatic
 * low-pass gravity filter fallback on TYPE_ACCELEROMETER. Requires zero permissions.
 */
class StrikeSensorEngine(context: Context) : SensorEventListener {

    private val sensorManager = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val linearSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    private val accelSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val activeSensor: Sensor? = linearSensor ?: accelSensor
    private val usingLinear: Boolean = linearSensor != null

    private val _state = MutableStateFlow(
        StrikeSensorSnapshot(
            isSensorAvailable = activeSensor != null,
            usingLinearAccel = usingLinear,
        )
    )
    val state: StateFlow<StrikeSensorSnapshot> = _state.asStateFlow()

    // Gravity isolation for TYPE_ACCELEROMETER fallback
    private val gravity = FloatArray(3)
    private var gravityInitialized = false

    // Baseline & peak capture state
    private var baselineG = 0f
    private var mountMode: SensorMountMode = SensorMountMode.BAG_STRAP
    private var sessionActive = false
    private var sessionStartMs = 0L

    private var capturingStrike = false
    private var captureStartMs = 0L
    private var capturePeakG = 0f
    private var captureImpulseMs = 0f
    private var lastSampleTimestampNs = 0L
    private var lastStrikeEndMs = 0L
    private var lastEmitUiMs = 0L

    // Accumulated metrics
    private var nextStrikeId = 1L
    private var strikeCount = 0
    private var sumG = 0f
    private var sumSpeedKmh = 0f
    private var peakG = 0f
    private var peakSpeedKmh = 0f
    private var peakPowerScore = 0
    private var currentCombo = 0
    private var bestCombo = 0
    private var lastStrikeTimeMs = 0L

    private val recentStrikes = ArrayDeque<StrikeEvent>(MAX_RECENT_STRIKES)
    private val waveform = FloatArray(WAVEFORM_SIZE)
    private var waveformIdx = 0

    var onStrikeDetected: ((StrikeEvent) -> Unit)? = null

    fun setMountMode(mode: SensorMountMode) {
        mountMode = mode
        _state.value = _state.value.copy(
            mountMode = mode,
            effectiveThresholdG = baselineG + mode.triggerDeltaG,
        )
    }

    /**
     * Captures live sensor stream. Call while the screen/drill is active.
     * When countStrikes is true, peaks above threshold are logged as strikes.
     */
    fun startListening(countStrikes: Boolean) {
        val mgr = sensorManager ?: return
        val sensor = activeSensor ?: return
        sessionActive = countStrikes
        if (countStrikes && sessionStartMs == 0L) {
            sessionStartMs = SystemClock.elapsedRealtime()
        }
        runCatching {
            mgr.unregisterListener(this)
            mgr.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
        }
        _state.value = _state.value.copy(
            isMonitoring = true,
            isSensorAvailable = true,
            usingLinearAccel = usingLinear,
            effectiveThresholdG = baselineG + mountMode.triggerDeltaG,
        )
    }

    fun setCountingActive(active: Boolean) {
        sessionActive = active
        if (active && sessionStartMs == 0L) {
            sessionStartMs = SystemClock.elapsedRealtime()
        }
        if (!active) {
            capturingStrike = false
            capturePeakG = 0f
            captureImpulseMs = 0f
        }
    }

    fun stopListening() {
        sessionActive = false
        capturingStrike = false
        runCatching { sensorManager?.unregisterListener(this) }
        _state.value = _state.value.copy(isMonitoring = false)
    }

    fun calibrateBaseline() {
        // Re-center baseline quickly to current ambient resting vibration
        baselineG = (_state.value.liveG).coerceIn(0f, 0.85f)
        gravityInitialized = false
        _state.value = _state.value.copy(
            baselineG = baselineG,
            effectiveThresholdG = baselineG + mountMode.triggerDeltaG,
        )
    }

    fun resetSessionStats() {
        capturingStrike = false
        capturePeakG = 0f
        captureImpulseMs = 0f
        lastStrikeEndMs = 0L
        lastStrikeTimeMs = 0L
        sessionStartMs = if (sessionActive) SystemClock.elapsedRealtime() else 0L
        strikeCount = 0
        sumG = 0f
        sumSpeedKmh = 0f
        peakG = 0f
        peakSpeedKmh = 0f
        peakPowerScore = 0
        currentCombo = 0
        bestCombo = 0
        recentStrikes.clear()
        waveform.fill(0f)
        waveformIdx = 0
        _state.value = _state.value.copy(
            peakG = 0f,
            avgG = 0f,
            peakSpeedKmh = 0f,
            avgSpeedKmh = 0f,
            peakPowerScore = 0,
            totalStrikes = 0,
            strikesPerMinute = 0,
            currentCombo = 0,
            bestCombo = 0,
            lastStrike = null,
            recentStrikes = emptyList(),
            waveform = List(WAVEFORM_SIZE) { 0f },
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        val nowMs = SystemClock.elapsedRealtime()
        val dtSec = if (lastSampleTimestampNs > 0L) {
            ((event.timestamp - lastSampleTimestampNs) / 1_000_000_000f).coerceIn(0.002f, 0.08f)
        } else {
            0.02f
        }
        lastSampleTimestampNs = event.timestamp

        // Compute gravity-removed linear acceleration (m/s^2)
        val ax: Float
        val ay: Float
        val az: Float
        if (event.sensor.type == Sensor.TYPE_LINEAR_ACCELERATION) {
            ax = event.values[0]
            ay = event.values[1]
            az = event.values[2]
        } else {
            if (!gravityInitialized) {
                gravity[0] = event.values[0]
                gravity[1] = event.values[1]
                gravity[2] = event.values[2]
                gravityInitialized = true
            } else {
                val alpha = 0.80f
                gravity[0] = alpha * gravity[0] + (1f - alpha) * event.values[0]
                gravity[1] = alpha * gravity[1] + (1f - alpha) * event.values[1]
                gravity[2] = alpha * gravity[2] + (1f - alpha) * event.values[2]
            }
            ax = event.values[0] - gravity[0]
            ay = event.values[1] - gravity[1]
            az = event.values[2] - gravity[2]
        }

        val magMs2 = sqrt(ax * ax + ay * ay + az * az)
        val rawG = (magMs2 / GRAVITY_MS2).coerceIn(0f, 32f)

        // Track slow ambient baseline only when calm
        if (!capturingStrike && rawG < mountMode.triggerDeltaG * 0.6f) {
            baselineG = (baselineG * 0.96f) + (rawG * 0.04f)
        }

        val netG = max(0f, rawG - baselineG)
        waveform[waveformIdx % WAVEFORM_SIZE] = netG
        waveformIdx++

        val threshold = mountMode.triggerDeltaG

        if (sessionActive) {
            if (!capturingStrike) {
                val cooledDown = (nowMs - lastStrikeEndMs) >= REFRACTORY_MS
                if (cooledDown && netG >= threshold) {
                    capturingStrike = true
                    captureStartMs = nowMs
                    capturePeakG = netG
                    captureImpulseMs = magMs2 * dtSec
                }
            } else {
                if (netG > capturePeakG) {
                    capturePeakG = netG
                }
                if (netG >= threshold * 0.45f) {
                    captureImpulseMs += magMs2 * dtSec
                }
                val windowElapsed = nowMs - captureStartMs
                if (windowElapsed >= PEAK_CAPTURE_WINDOW_MS || (windowElapsed >= 55L && netG < threshold * 0.5f)) {
                    finalizeStrike(nowMs)
                    capturingStrike = false
                    lastStrikeEndMs = nowMs
                }
            }
        }

        // Throttle UI state emission to ~30 Hz for buttery Compose rendering
        if (nowMs - lastEmitUiMs >= UI_EMIT_INTERVAL_MS) {
            lastEmitUiMs = nowMs
            emitState(nowMs, netG)
        }
    }

    private fun finalizeStrike(nowMs: Long) {
        val g = capturePeakG.coerceIn(mountMode.triggerDeltaG, 30f)

        // Combine impulse integral (delta-v proxy) and calibrated peak G envelope
        // for a consistent, realistic striking snap velocity estimate in m/s and km/h.
        val speedMsFromPeak = sqrt(2f * g * GRAVITY_MS2 * EFFECTIVE_CONTACT_DISP_M)
        val rawSpeedMs = (captureImpulseMs * 0.45f + speedMsFromPeak * 0.55f) * mountMode.speedScaleFactor
        val speedMs = rawSpeedMs.coerceIn(1.2f, 24.5f)
        val speedKmh = speedMs * 3.6f

        // Smooth logarithmic power index (1..100) so both snappy taps and heavy roundhouses differentiate clearly
        val normalized = (log10(1f + g * 1.4f) / log10(1f + mountMode.powerFullScaleG * 1.4f))
        val powerScore = (normalized * 100f).toInt().coerceIn(5, 100)

        val tier = when {
            powerScore >= 86 -> StrikePowerTier.KO
            powerScore >= 68 -> StrikePowerTier.HEAVY
            powerScore >= 48 -> StrikePowerTier.SOLID
            powerScore >= 28 -> StrikePowerTier.SNAP
            else -> StrikePowerTier.LIGHT
        }

        strikeCount++
        sumG += g
        sumSpeedKmh += speedKmh
        if (g > peakG) peakG = g
        if (speedKmh > peakSpeedKmh) peakSpeedKmh = speedKmh
        if (powerScore > peakPowerScore) peakPowerScore = powerScore

        currentCombo = if (lastStrikeTimeMs > 0L && (nowMs - lastStrikeTimeMs) <= COMBO_WINDOW_MS) {
            currentCombo + 1
        } else {
            1
        }
        if (currentCombo > bestCombo) bestCombo = currentCombo
        lastStrikeTimeMs = nowMs

        val elapsedSec = if (sessionStartMs > 0L) ((nowMs - sessionStartMs) / 1000L).toInt().coerceAtLeast(0) else 0
        val strike = StrikeEvent(
            id = nextStrikeId++,
            strikeNumber = strikeCount,
            peakG = g,
            speedKmh = speedKmh,
            speedMs = speedMs,
            powerScore = powerScore,
            tier = tier,
            timestampElapsedMs = nowMs,
            sessionSecond = elapsedSec,
        )
        recentStrikes.addFirst(strike)
        while (recentStrikes.size > MAX_RECENT_STRIKES) {
            recentStrikes.removeLast()
        }

        emitState(nowMs, g, lastStrikeOverride = strike)
        onStrikeDetected?.invoke(strike)
    }

    private fun emitState(
        nowMs: Long,
        liveNetG: Float,
        lastStrikeOverride: StrikeEvent? = _state.value.lastStrike,
    ) {
        val elapsedMin = if (sessionStartMs > 0L) {
            ((nowMs - sessionStartMs).coerceAtLeast(4000L)) / 60_000f
        } else {
            1f
        }
        val spm = if (strikeCount > 0) (strikeCount / elapsedMin).toInt().coerceIn(1, 240) else 0
        val orderedWaveform = List(WAVEFORM_SIZE) { i ->
            waveform[(waveformIdx + i) % WAVEFORM_SIZE]
        }

        val activeCombo = if (lastStrikeTimeMs > 0L && (nowMs - lastStrikeTimeMs) > COMBO_WINDOW_MS + 400L) {
            0
        } else {
            currentCombo
        }

        _state.value = StrikeSensorSnapshot(
            isSensorAvailable = activeSensor != null,
            usingLinearAccel = usingLinear,
            isMonitoring = true,
            mountMode = mountMode,
            liveG = liveNetG,
            baselineG = baselineG,
            effectiveThresholdG = baselineG + mountMode.triggerDeltaG,
            peakG = peakG,
            avgG = if (strikeCount > 0) sumG / strikeCount else 0f,
            peakSpeedKmh = peakSpeedKmh,
            avgSpeedKmh = if (strikeCount > 0) sumSpeedKmh / strikeCount else 0f,
            peakPowerScore = peakPowerScore,
            totalStrikes = strikeCount,
            strikesPerMinute = spm,
            currentCombo = activeCombo,
            bestCombo = bestCombo,
            lastStrike = lastStrikeOverride,
            recentStrikes = recentStrikes.toList(),
            waveform = orderedWaveform,
        )
    }

    companion object {
        private const val GRAVITY_MS2 = 9.80665f
        private const val EFFECTIVE_CONTACT_DISP_M = 0.24f
        private const val PEAK_CAPTURE_WINDOW_MS = 115L
        private const val REFRACTORY_MS = 280L
        private const val COMBO_WINDOW_MS = 1900L
        private const val UI_EMIT_INTERVAL_MS = 33L
        private const val MAX_RECENT_STRIKES = 24
        const val WAVEFORM_SIZE = 56
    }
}
