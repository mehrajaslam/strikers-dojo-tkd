package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdvancedDojoStats
import com.example.data.ExerciseCategory
import com.example.ui.sensors.SensorMountMode
import com.example.ui.sensors.StrikeEvent
import com.example.ui.sensors.StrikePowerTier
import com.example.ui.sensors.StrikeSensorEngine
import com.example.ui.sensors.StrikeSensorSnapshot
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.DojoEmerald
import com.example.ui.theme.DojoNavy
import com.example.ui.theme.DojoNavyDeep
import com.example.ui.theme.DojoSlate
import com.example.ui.theme.KineticCobalt
import com.example.ui.theme.MonoFontFamily
import com.example.ui.trainer.DojoAudioCoach
import com.example.ui.trainer.DojoBellPlayer
import com.example.ui.trainer.DojoHaptics
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private enum class DrillDurationOption(val label: String, val seconds: Int) {
    FREE("Free", 0),
    SEC_30("30s", 30),
    SEC_60("60s", 60),
    MIN_2("2:00", 120),
    MIN_3("3:00", 180),
}

private fun tierColor(tier: StrikePowerTier): Color = when (tier) {
    StrikePowerTier.LIGHT -> Color(0xFF94A3B8)
    StrikePowerTier.SNAP -> KineticCobalt
    StrikePowerTier.SOLID -> DojoEmerald
    StrikePowerTier.HEAVY -> ChampionshipGold
    StrikePowerTier.KO -> CrimsonStrike
}

@Composable
fun StrikePowerMeterScreen(
    advancedStats: AdvancedDojoStats,
    soundCuesEnabled: Boolean,
    voiceCoachEnabled: Boolean,
    hapticsEnabled: Boolean,
    onBack: () -> Unit,
    onSaveDrill: (
        mountLabel: String,
        durationSeconds: Int,
        totalStrikes: Int,
        peakG: Float,
        peakSpeedKmh: Float,
        peakPowerScore: Int,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val sensorEngine = remember { StrikeSensorEngine(context) }
    val audioCoach = remember { DojoAudioCoach(context) }
    val bellPlayer = remember { DojoBellPlayer(context) }
    val haptics = remember { DojoHaptics(context) }

    val snapshot by sensorEngine.state.collectAsStateWithLifecycle()

    var localSoundEnabled by remember(soundCuesEnabled) { mutableStateOf(soundCuesEnabled) }
    var localHapticsEnabled by remember(hapticsEnabled) { mutableStateOf(hapticsEnabled) }
    var selectedDuration by remember { mutableStateOf(DrillDurationOption.SEC_60) }
    var isDrillRunning by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var drillSaved by remember { mutableStateOf(false) }
    val impactFlash = remember { Animatable(0f) }
    var lastFlashedStrikeId by remember { mutableStateOf(0L) }

    // Wire real-time sensor listener lifecycle safely
    DisposableEffect(sensorEngine) {
        sensorEngine.startListening(countStrikes = false)
        onDispose {
            sensorEngine.onStrikeDetected = null
            sensorEngine.stopListening()
            audioCoach.release()
            bellPlayer.release()
            haptics.cancel()
        }
    }

    // Immediate haptic & voice callouts on every real strike peak
    LaunchedEffect(sensorEngine, localHapticsEnabled, localSoundEnabled, voiceCoachEnabled) {
        sensorEngine.onStrikeDetected = { strike ->
            haptics.triggerImpact(
                if (strike.powerScore >= 60) ExerciseCategory.KICKS else ExerciseCategory.PUNCHES,
                localHapticsEnabled,
            )
            if (strike.tier == StrikePowerTier.KO || strike.tier == StrikePowerTier.HEAVY) {
                audioCoach.playRepChime(localSoundEnabled, isComplete = strike.tier == StrikePowerTier.KO)
            }
            if (strike.tier == StrikePowerTier.KO && voiceCoachEnabled) {
                audioCoach.speakCue("Power strike! ${"%.0f".format(strike.speedKmh)} kilometers per hour", enabled = true)
            }
        }
    }

    // Trigger visual shockwave flash on each newly logged strike
    LaunchedEffect(snapshot.lastStrike?.id) {
        val strikeId = snapshot.lastStrike?.id ?: return@LaunchedEffect
        if (strikeId != lastFlashedStrikeId) {
            lastFlashedStrikeId = strikeId
            impactFlash.snapTo(1f)
            impactFlash.animateTo(0f, animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing))
        }
    }

    // Heavy bag countdown / stopwatch loop with bells & haptics
    LaunchedEffect(isDrillRunning, selectedDuration) {
        if (!isDrillRunning) return@LaunchedEffect
        while (isDrillRunning) {
            delay(1000L)
            elapsedSec++
            if (selectedDuration.seconds > 0) {
                val left = selectedDuration.seconds - elapsedSec
                when {
                    left == 10 -> {
                        bellPlayer.playTenSecondClapper(localSoundEnabled)
                        haptics.triggerCountdownCue(10, localHapticsEnabled)
                        audioCoach.speakCue("Ten seconds! Finish strong!", enabled = voiceCoachEnabled)
                    }
                    left in 1..3 -> {
                        bellPlayer.playCountdownBeep(localSoundEnabled, finalSecond = left == 1)
                        haptics.triggerCountdownCue(left, localHapticsEnabled)
                        audioCoach.speakCue("$left", enabled = voiceCoachEnabled)
                    }
                    left <= 0 -> {
                        isDrillRunning = false
                        sensorEngine.setCountingActive(false)
                        bellPlayer.playRoundEndTripleBell(localSoundEnabled)
                        haptics.triggerRoundComplete(localHapticsEnabled)
                        audioCoach.speakCue(
                            "Time! ${snapshot.totalStrikes} strikes logged.",
                            enabled = voiceCoachEnabled,
                        )
                    }
                }
            }
        }
    }

    fun startOrStopDrill() {
        if (!isDrillRunning) {
            if (selectedDuration.seconds > 0 && elapsedSec >= selectedDuration.seconds) {
                elapsedSec = 0
                sensorEngine.resetSessionStats()
                drillSaved = false
            }
            isDrillRunning = true
            sensorEngine.setCountingActive(true)
            bellPlayer.playRoundStartBell(localSoundEnabled)
            haptics.triggerIntervalTransition(isStartingActive = true, enabled = localHapticsEnabled)
            audioCoach.speakCue("Round start! Strike the bag.", enabled = voiceCoachEnabled)
        } else {
            isDrillRunning = false
            sensorEngine.setCountingActive(false)
            haptics.triggerIntervalTransition(isStartingActive = false, enabled = localHapticsEnabled)
        }
    }

    fun resetDrill() {
        isDrillRunning = false
        elapsedSec = 0
        drillSaved = false
        sensorEngine.setCountingActive(false)
        sensorEngine.resetSessionStats()
    }

    fun saveDrill() {
        if (snapshot.totalStrikes <= 0 || drillSaved) return
        drillSaved = true
        onSaveDrill(
            snapshot.mountMode.label,
            elapsedSec.coerceAtLeast(15),
            snapshot.totalStrikes,
            snapshot.peakG,
            snapshot.peakSpeedKmh,
            snapshot.peakPowerScore,
        )
    }

    val clockLabel = remember(elapsedSec, selectedDuration) {
        val display = if (selectedDuration.seconds > 0) {
            (selectedDuration.seconds - elapsedSec).coerceAtLeast(0)
        } else {
            elapsedSec
        }
        "%02d:%02d".format(display / 60, display % 60)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("power_meter_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                text = "Strike Power Meter",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "Live accelerometer speed & impact G-force",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row {
                        IconButton(
                            onClick = { localSoundEnabled = !localSoundEnabled },
                            modifier = Modifier.testTag("power_meter_audio_toggle"),
                        ) {
                            Icon(
                                if (localSoundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = "Toggle round bells and audio",
                                tint = if (localSoundEnabled) KineticCobalt else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { localHapticsEnabled = !localHapticsEnabled },
                            modifier = Modifier.testTag("power_meter_haptics_toggle"),
                        ) {
                            Icon(
                                Icons.Rounded.Vibration,
                                contentDescription = "Toggle vibration haptics",
                                tint = if (localHapticsEnabled) ChampionshipGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Live hardware status & zero-drift calibration bar
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (snapshot.isSensorAvailable) DojoNavy else MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = if (snapshot.isSensorAvailable) Icons.Rounded.Sensors else Icons.Rounded.SensorsOff,
                                contentDescription = null,
                                tint = if (snapshot.isSensorAvailable) DojoEmerald else MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Column {
                                Text(
                                    text = when {
                                        !snapshot.isSensorAvailable -> "NO ACCELEROMETER DETECTED"
                                        snapshot.usingLinearAccel -> "LIVE · LINEAR ACCEL SENSOR"
                                        else -> "LIVE · ACCELEROMETER + HPF"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp,
                                    ),
                                    color = if (snapshot.isSensorAvailable) DojoEmerald else MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Text(
                                    text = if (snapshot.isSensorAvailable) {
                                        "Threshold ${"%.1f".format(snapshot.mountMode.triggerDeltaG)}G · ${snapshot.mountMode.hint}"
                                    } else {
                                        "This device does not expose a hardware accelerometer."
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = if (snapshot.isSensorAvailable) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onErrorContainer,
                                    maxLines = 1,
                                )
                            }
                        }

                        if (snapshot.isSensorAvailable) {
                            OutlinedButton(
                                onClick = { sensorEngine.calibrateBaseline() },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("power_meter_calibrate_button"),
                            ) {
                                Icon(Icons.Rounded.Adjust, contentDescription = null, tint = KineticCobalt, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Zero", color = Color.White, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }

            // Sensor Mount Mode Picker
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SensorMountMode.entries) { mode ->
                        val selected = snapshot.mountMode == mode
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) KineticCobalt.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) KineticCobalt else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(999.dp),
                                )
                                .clickable { sensorEngine.setMountMode(mode) }
                                .testTag("mount_mode_${mode.name.lowercase()}"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) KineticCobalt else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            // Hero Radial Tachometer Gauge & Live Oscilloscope Card
            item {
                StrikeGaugeHeroCard(
                    snapshot = snapshot,
                    impactFlash = impactFlash.value,
                    clockLabel = clockLabel,
                    isDrillRunning = isDrillRunning,
                )
            }

            // Heavy Bag Round Timer Duration Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DrillDurationOption.entries) { opt ->
                        val selected = selectedDuration == opt
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) CrimsonStrike.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) CrimsonStrike else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable {
                                    if (!isDrillRunning) {
                                        selectedDuration = opt
                                        elapsedSec = 0
                                    }
                                }
                                .testTag("power_duration_${opt.name.lowercase()}"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = opt.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = if (selected) CrimsonStrike else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            // Primary Drill Transport Controls
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { startOrStopDrill() },
                        enabled = snapshot.isSensorAvailable,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDrillRunning) DojoSlate else CrimsonStrike,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("power_meter_start_stop_button"),
                    ) {
                        Icon(
                            imageVector = if (isDrillRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isDrillRunning) "Pause Drill" else "Start Bag Drill",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .clickable(onClick = { resetDrill() })
                            .testTag("power_meter_reset_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset drill")
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (snapshot.totalStrikes > 0 && !drillSaved) DojoEmerald else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                1.dp,
                                if (snapshot.totalStrikes > 0 && !drillSaved) DojoEmerald else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                RoundedCornerShape(16.dp),
                            )
                            .clickable(enabled = snapshot.totalStrikes > 0 && !drillSaved) { saveDrill() }
                            .testTag("power_meter_save_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Save,
                                contentDescription = "Save drill records",
                                tint = if (snapshot.totalStrikes > 0 && !drillSaved) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // 4-Tile Live Telemetry KPIs
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TelemetryTile(
                            label = "PEAK IMPACT",
                            value = "${"%.1f".format(snapshot.peakG)}G",
                            sub = if (advancedStats.bestPeakG > 0f) "PR ${"%.1f".format(advancedStats.bestPeakG)}G" else "Session max",
                            accent = CrimsonStrike,
                            modifier = Modifier.weight(1f),
                        )
                        TelemetryTile(
                            label = "PEAK SPEED",
                            value = "${"%.0f".format(snapshot.peakSpeedKmh)} km/h",
                            sub = if (advancedStats.bestStrikeSpeedKmh > 0f) "PR ${"%.0f".format(advancedStats.bestStrikeSpeedKmh)} km/h" else "Avg ${"%.0f".format(snapshot.avgSpeedKmh)} km/h",
                            accent = KineticCobalt,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TelemetryTile(
                            label = "STRIKES · SPM",
                            value = "${snapshot.totalStrikes}",
                            sub = "${snapshot.strikesPerMinute} strikes/min",
                            accent = DojoEmerald,
                            modifier = Modifier.weight(1f),
                        )
                        TelemetryTile(
                            label = "COMBO · POWER",
                            value = "${snapshot.currentCombo}x",
                            sub = "Best ${snapshot.bestCombo}x · Max ${snapshot.peakPowerScore}",
                            accent = ChampionshipGold,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Recent Strikes Log Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Impact Strike Feed",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "${snapshot.recentStrikes.size} recent",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (snapshot.recentStrikes.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = ChampionshipGold)
                            Text(
                                text = "Strap your phone securely to the heavy bag strap (or armband), tap Start Bag Drill, and strike! Every impact registers peak G-force, snap velocity, and power score in real time.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(snapshot.recentStrikes, key = { it.id }) { strike ->
                    StrikeEventRow(strike = strike)
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StrikeGaugeHeroCard(
    snapshot: StrikeSensorSnapshot,
    impactFlash: Float,
    clockLabel: String,
    isDrillRunning: Boolean,
) {
    val activeStrike = snapshot.lastStrike
    val displayScore = activeStrike?.powerScore ?: 0
    val displayTier = activeStrike?.tier ?: StrikePowerTier.LIGHT
    val activeAccent by animateColorAsState(
        targetValue = if (activeStrike != null) tierColor(displayTier) else KineticCobalt,
        label = "gauge_accent",
    )

    val liveNeedleRatio by animateFloatAsState(
        targetValue = ((max(snapshot.liveG, (activeStrike?.peakG ?: 0f) * impactFlash)) / snapshot.mountMode.powerFullScaleG).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "needle_ratio",
    )
    val peakRatio by animateFloatAsState(
        targetValue = (snapshot.peakG / snapshot.mountMode.powerFullScaleG).coerceIn(0f, 1f),
        animationSpec = tween(250),
        label = "peak_ratio",
    )

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = DojoNavy,
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = (1.2f + impactFlash * 2.2f).dp,
                color = activeAccent.copy(alpha = 0.35f + impactFlash * 0.6f),
                shape = RoundedCornerShape(26.dp),
            ),
    ) {
        Column(
            modifier = Modifier
                .background(Brush.verticalGradient(listOf(Color(0xFF0E1D36), DojoNavy, DojoNavyDeep)))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Live timer & recording dot row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isDrillRunning) CrimsonStrike.copy(alpha = 0.22f) else DojoSlate,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isDrillRunning) CrimsonStrike else Color(0xFF64748B)),
                        )
                        Text(
                            text = if (isDrillRunning) "ARMED · LOGGING" else "STANDBY MONITOR",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                            ),
                            color = if (isDrillRunning) Color(0xFFFDA4AF) else Color(0xFFCBD5E1),
                        )
                    }
                }

                Text(
                    text = clockLabel,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = Color.White,
                )
            }

            // Radial Tachometer Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(212.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.62f
                    val r = min(size.width, size.height * 1.15f) * 0.42f
                    val startAngle = 150f
                    val sweep = 240f
                    val strokeW = r * 0.14f

                    // Impact shockwave halo
                    if (impactFlash > 0.01f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(activeAccent.copy(alpha = 0.34f * impactFlash), Color.Transparent),
                                center = Offset(cx, cy),
                                radius = r * (1.15f + (1f - impactFlash) * 0.25f),
                            ),
                            radius = r * 1.25f,
                            center = Offset(cx, cy),
                        )
                    }

                    // Track background arc
                    drawArc(
                        color = Color(0xFF1E293B),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(cx - r, cy - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )

                    // Colored active sweep gradient arc
                    if (liveNeedleRatio > 0.01f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(KineticCobalt, DojoEmerald, ChampionshipGold, CrimsonStrike, KineticCobalt),
                                center = Offset(cx, cy),
                            ),
                            startAngle = startAngle,
                            sweepAngle = sweep * liveNeedleRatio,
                            useCenter = false,
                            topLeft = Offset(cx - r, cy - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        )
                    }

                    // Subtle tick marks
                    for (i in 0..10) {
                        val frac = i / 10f
                        val angRad = Math.toRadians((startAngle + sweep * frac).toDouble())
                        val inner = r - strokeW * 0.92f
                        val outer = r - strokeW * 0.62f
                        drawLine(
                            color = Color.White.copy(alpha = if (i % 5 == 0) 0.72f else 0.28f),
                            start = Offset(cx + (cos(angRad) * inner).toFloat(), cy + (sin(angRad) * inner).toFloat()),
                            end = Offset(cx + (cos(angRad) * outer).toFloat(), cy + (sin(angRad) * outer).toFloat()),
                            strokeWidth = if (i % 5 == 0) 3.2f else 1.8f,
                            cap = StrokeCap.Round,
                        )
                    }

                    // Peak-hold marker dot
                    if (peakRatio > 0.02f) {
                        val pRad = Math.toRadians((startAngle + sweep * peakRatio).toDouble())
                        val px = cx + (cos(pRad) * r).toFloat()
                        val py = cy + (sin(pRad) * r).toFloat()
                        drawCircle(color = Color.White, radius = strokeW * 0.36f, center = Offset(px, py))
                        drawCircle(color = CrimsonStrike, radius = strokeW * 0.22f, center = Offset(px, py))
                    }

                    // Live sweeping needle
                    val nRad = Math.toRadians((startAngle + sweep * liveNeedleRatio).toDouble())
                    val nx = cx + (cos(nRad) * (r * 0.80f)).toFloat()
                    val ny = cy + (sin(nRad) * (r * 0.80f)).toFloat()
                    drawLine(
                        color = activeAccent,
                        start = Offset(cx, cy),
                        end = Offset(nx, ny),
                        strokeWidth = 5f,
                        cap = StrokeCap.Round,
                    )
                    drawCircle(color = DojoNavyDeep, radius = 10f, center = Offset(cx, cy))
                    drawCircle(color = activeAccent, radius = 5.5f, center = Offset(cx, cy))
                }

                // Center digital power score readout
                Column(
                    modifier = Modifier.padding(top = 34.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = if (activeStrike != null) "$displayScore" else "${"%.1f".format(snapshot.liveG)}",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 46.sp,
                        ),
                        color = Color.White,
                    )
                    Text(
                        text = if (activeStrike != null) "POWER SCORE · ${"%.1f".format(activeStrike.peakG)}G" else "LIVE SENSOR G-FORCE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = Color(0xFF94A3B8),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = activeAccent.copy(alpha = 0.22f),
                        ) {
                            Text(
                                text = if (activeStrike != null) displayTier.label else "READY",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.7.sp,
                                ),
                                color = activeAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        if (activeStrike != null) {
                            Text(
                                text = "${"%.0f".format(activeStrike.speedKmh)} km/h",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color(0xFFBAE6FD),
                            )
                        }
                    }
                }
            }

            // Live Oscilloscope Waveform Strip
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "LIVE ACCELEROMETER STREAM",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontSize = 9.sp,
                            letterSpacing = 0.7.sp,
                        ),
                        color = Color(0xFF64748B),
                    )
                    Text(
                        text = "${"%.2f".format(snapshot.liveG)}G",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        ),
                        color = KineticCobalt,
                    )
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF060C18))
                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp)),
                ) {
                    val samples = snapshot.waveform
                    if (samples.size < 2) return@Canvas
                    val maxScaleG = max(snapshot.mountMode.triggerDeltaG * 2.4f, snapshot.peakG * 1.15f).coerceAtLeast(4f)

                    // Trigger threshold dashed line
                    val threshY = size.height - (snapshot.mountMode.triggerDeltaG / maxScaleG).coerceIn(0f, 1f) * (size.height - 10f) - 5f
                    drawLine(
                        color = CrimsonStrike.copy(alpha = 0.55f),
                        start = Offset(0f, threshY),
                        end = Offset(size.width, threshY),
                        strokeWidth = 1.6f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                    )

                    val stepX = size.width / (samples.size - 1)
                    val path = Path()
                    samples.forEachIndexed { idx, gVal ->
                        val x = idx * stepX
                        val norm = (gVal / maxScaleG).coerceIn(0f, 1f)
                        val y = size.height - norm * (size.height - 10f) - 5f
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = activeAccent,
                        style = Stroke(width = 2.6f, cap = StrokeCap.Round),
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryTile(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(18.dp)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    fontSize = 10.sp,
                ),
                color = accent,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Black,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun StrikeEventRow(strike: StrikeEvent) {
    val accent = tierColor(strike.tier)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "#${strike.strikeNumber}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = accent,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${"%.1f".format(strike.peakG)}G",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                        )
                        Text(
                            text = "· ${"%.0f".format(strike.speedKmh)} km/h (${"%.1f".format(strike.speedMs)} m/s)",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = strike.tier.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                // Crisp power meter bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(strike.powerScore / 100f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(accent),
                    )
                }
            }
        }
    }
}
