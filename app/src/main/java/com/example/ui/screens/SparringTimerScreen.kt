package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.SportsMartialArts
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExerciseCategory
import com.example.data.SparringPreset
import com.example.data.SparringPresets
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.DojoEmerald
import com.example.ui.theme.DojoNavy
import com.example.ui.theme.DojoSlate
import com.example.ui.theme.KineticCobalt
import com.example.ui.theme.MonoFontFamily
import com.example.ui.trainer.DojoAudioCoach
import com.example.ui.trainer.DojoBellPlayer
import com.example.ui.trainer.DojoHaptics
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class SparringPhase { READY, ROUND, REST, FINISHED }

private data class ScoreAction(
    val isBlue: Boolean,
    val points: Int,
    val isPenalty: Boolean,
    val label: String,
    val round: Int,
    val timestampLabel: String,
)

@Composable
fun SparringTimerScreen(
    soundCuesEnabled: Boolean,
    voiceCoachEnabled: Boolean,
    hapticsEnabled: Boolean,
    onBack: () -> Unit,
    onSaveMatch: (summaryTitle: String, durationSeconds: Int, roundsCompleted: Int, totalPoints: Int) -> Unit,
    onOpenAiTactics: (() -> Unit)? = null,
    onOpenStrikeMeter: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val audioCoach = remember { DojoAudioCoach(context) }
    val bellPlayer = remember { DojoBellPlayer(context) }
    val haptics = remember { DojoHaptics(context) }
    DisposableEffect(Unit) {
        onDispose {
            audioCoach.release()
            bellPlayer.release()
            haptics.cancel()
        }
    }

    var selectedPreset by remember { mutableStateOf(SparringPresets.presets.first()) }
    var currentRound by remember { mutableIntStateOf(1) }
    var phase by remember { mutableStateOf(SparringPhase.READY) }
    var secondsLeft by remember { mutableIntStateOf(selectedPreset.roundSeconds) }
    var isRunning by remember { mutableStateOf(false) }
    var localHapticsEnabled by remember(hapticsEnabled) { mutableStateOf(hapticsEnabled) }
    var lastAudioCueLabel by remember { mutableStateOf("Brass bell & voice countdown ready") }
    val isHeavyBagPreset = selectedPreset.id == "heavy_bag" || selectedPreset.id == "bag_hiit"

    var blueScore by remember { mutableIntStateOf(0) }
    var redScore by remember { mutableIntStateOf(0) }
    var blueGamJeom by remember { mutableIntStateOf(0) }
    var redGamJeom by remember { mutableIntStateOf(0) }
    var blueRoundsWon by remember { mutableIntStateOf(0) }
    var redRoundsWon by remember { mutableIntStateOf(0) }
    var totalElapsedSec by remember { mutableIntStateOf(0) }
    var matchSaved by remember { mutableStateOf(false) }

    val history = remember { mutableStateListOf<ScoreAction>() }

    fun formatClock(sec: Int): String {
        val safe = sec.coerceAtLeast(0)
        return "%02d:%02d".format(safe / 60, safe % 60)
    }

    fun finishRound(winnerBlue: Boolean?, reason: String) {
        isRunning = false
        if (winnerBlue == true) blueRoundsWon++ else if (winnerBlue == false) redRoundsWon++
        bellPlayer.playRoundEndTripleBell(soundCuesEnabled)
        haptics.triggerRoundComplete(localHapticsEnabled)

        val roundsNeededToWin = (selectedPreset.totalRounds / 2) + 1
        val matchOver = currentRound >= selectedPreset.totalRounds ||
            (!isHeavyBagPreset && (blueRoundsWon >= roundsNeededToWin || redRoundsWon >= roundsNeededToWin))

        if (matchOver) {
            phase = SparringPhase.FINISHED
            secondsLeft = 0
            lastAudioCueLabel = "Triple bell · Session complete"
            audioCoach.speakCue(
                if (isHeavyBagPreset) {
                    "Time! Heavy bag session complete. Great work."
                } else when {
                    blueRoundsWon > redRoundsWon -> "Time! Match over. Chong blue wins."
                    redRoundsWon > blueRoundsWon -> "Time! Match over. Hong red wins."
                    else -> "Time! Match complete. Draw."
                },
                enabled = voiceCoachEnabled,
            )
        } else {
            phase = SparringPhase.REST
            secondsLeft = selectedPreset.restSeconds
            lastAudioCueLabel = "Triple bell · Rest ${selectedPreset.restSeconds}s"
            audioCoach.speakCue(
                "Time! Round $currentRound complete. $reason. Rest and breathe.",
                enabled = voiceCoachEnabled,
            )
        }
    }

    fun applyScore(isBlue: Boolean, points: Int, label: String, isPenalty: Boolean = false) {
        if (phase == SparringPhase.FINISHED) return
        if (isPenalty) {
            // Penalty on blue awards +1 to red and vice versa
            if (isBlue) {
                blueGamJeom++
                redScore += 1
            } else {
                redGamJeom++
                blueScore += 1
            }
        } else {
            if (isBlue) blueScore += points else redScore += points
        }
        history.add(
            0,
            ScoreAction(
                isBlue = isBlue,
                points = points,
                isPenalty = isPenalty,
                label = label,
                round = currentRound,
                timestampLabel = formatClock(secondsLeft),
            ),
        )
        haptics.triggerImpact(
            if (points >= 3) ExerciseCategory.KICKS else ExerciseCategory.PUNCHES,
            localHapticsEnabled,
        )
        audioCoach.playRepChime(soundCuesEnabled, isComplete = false)

        // Authentic WT 12-point gap rule during active round
        if (phase == SparringPhase.ROUND && abs(blueScore - redScore) >= 12) {
            val winnerBlue = blueScore > redScore
            finishRound(winnerBlue = winnerBlue, reason = "12-point gap")
        }
    }

    fun undoLastAction() {
        val last = history.removeFirstOrNull() ?: return
        if (last.isPenalty) {
            if (last.isBlue) {
                blueGamJeom = (blueGamJeom - 1).coerceAtLeast(0)
                redScore = (redScore - 1).coerceAtLeast(0)
            } else {
                redGamJeom = (redGamJeom - 1).coerceAtLeast(0)
                blueScore = (blueScore - 1).coerceAtLeast(0)
            }
        } else {
            if (last.isBlue) {
                blueScore = (blueScore - last.points).coerceAtLeast(0)
            } else {
                redScore = (redScore - last.points).coerceAtLeast(0)
            }
        }
    }

    fun resetMatch(preset: SparringPreset = selectedPreset) {
        selectedPreset = preset
        currentRound = 1
        phase = SparringPhase.READY
        secondsLeft = preset.roundSeconds
        isRunning = false
        blueScore = 0
        redScore = 0
        blueGamJeom = 0
        redGamJeom = 0
        blueRoundsWon = 0
        redRoundsWon = 0
        totalElapsedSec = 0
        matchSaved = false
        history.clear()
    }

    LaunchedEffect(isRunning, phase) {
        if (!isRunning) return@LaunchedEffect
        while (isRunning && secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
            if (phase == SparringPhase.ROUND) {
                totalElapsedSec++
            }
            if (phase == SparringPhase.ROUND) {
                val halfway = selectedPreset.roundSeconds / 2
                when {
                    selectedPreset.roundSeconds >= 60 && secondsLeft == halfway && halfway != 30 -> {
                        lastAudioCueLabel = "Halfway · Keep guard high"
                        audioCoach.speakCue(
                            if (isHeavyBagPreset) "Halfway through the round. Keep hitting the bag!" else "Halfway. Keep your guard high.",
                            enabled = voiceCoachEnabled,
                            speechRate = 1.05f,
                        )
                    }
                    selectedPreset.roundSeconds >= 60 && secondsLeft == 30 -> {
                        lastAudioCueLabel = "30s warning · Pick up pace"
                        audioCoach.speakCue(
                            "Thirty seconds remaining.",
                            enabled = voiceCoachEnabled,
                            speechRate = 1.08f,
                        )
                    }
                    secondsLeft == 10 -> {
                        lastAudioCueLabel = "10s clapper · Finish strong"
                        bellPlayer.playTenSecondClapper(soundCuesEnabled)
                        haptics.triggerCountdownCue(secondsLeft = 10, enabled = localHapticsEnabled)
                        audioCoach.speakCue(
                            if (isHeavyBagPreset) "Ten seconds! Flurry on the bag!" else "Ten seconds! Finish strong.",
                            enabled = voiceCoachEnabled,
                            speechRate = 1.15f,
                        )
                    }
                }
            }
            if ((phase == SparringPhase.ROUND || phase == SparringPhase.REST) && secondsLeft in 1..3) {
                val word = when (secondsLeft) {
                    3 -> "Three"
                    2 -> "Two"
                    else -> "One"
                }
                lastAudioCueLabel = if (phase == SparringPhase.REST) "Next round in $secondsLeft…" else "Round ends in $secondsLeft…"
                bellPlayer.playCountdownBeep(soundCuesEnabled, finalSecond = secondsLeft == 1)
                haptics.triggerCountdownCue(secondsLeft = secondsLeft, enabled = localHapticsEnabled)
                audioCoach.speakCue(word, enabled = voiceCoachEnabled, speechRate = 1.15f)
            }
            if (secondsLeft == 0) {
                when (phase) {
                    SparringPhase.ROUND -> {
                        val winnerBlue = when {
                            blueScore > redScore -> true
                            redScore > blueScore -> false
                            else -> null
                        }
                        finishRound(winnerBlue, "Time")
                    }
                    SparringPhase.REST -> {
                        currentRound++
                        blueScore = 0
                        redScore = 0
                        blueGamJeom = 0
                        redGamJeom = 0
                        phase = SparringPhase.ROUND
                        secondsLeft = selectedPreset.roundSeconds
                        lastAudioCueLabel = "Round $currentRound bell · Sijak!"
                        bellPlayer.playRoundStartBell(soundCuesEnabled)
                        haptics.triggerIntervalTransition(isStartingActive = true, enabled = localHapticsEnabled)
                        audioCoach.speakCue(
                            if (isHeavyBagPreset) "Round $currentRound. Begin!" else "Round $currentRound. Sijak!",
                            enabled = voiceCoachEnabled,
                        )
                    }
                    else -> isRunning = false
                }
            }
        }
    }

    val totalPhaseSec = when (phase) {
        SparringPhase.REST -> selectedPreset.restSeconds
        else -> selectedPreset.roundSeconds
    }.coerceAtLeast(1)
    val sweepFraction by animateFloatAsState(
        targetValue = (secondsLeft.toFloat() / totalPhaseSec).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 350),
        label = "sparring_sweep",
    )
    val estCalories = ((totalElapsedSec / 60f) * (9.2f * 70f * 3.5f / 200f)).roundToInt()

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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("sparring_back_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                text = "WT Sparring Scoreboard",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "${selectedPreset.title} · Best of ${selectedPreset.totalRounds}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                bellPlayer.playRoundStartBell(enabled = true)
                                lastAudioCueLabel = "Bell tested (MediaPlayer)"
                                haptics.triggerIntervalTransition(isStartingActive = true, enabled = localHapticsEnabled)
                            },
                            modifier = Modifier.testTag("sparring_test_bell_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "Test round bell sound",
                                tint = ChampionshipGold,
                            )
                        }
                        IconButton(
                            onClick = {
                                val next = !localHapticsEnabled
                                localHapticsEnabled = next
                                if (next) haptics.triggerRepTick(enabled = true, isMilestone = true)
                            },
                            modifier = Modifier.testTag("sparring_haptics_toggle_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Vibration,
                                contentDescription = if (localHapticsEnabled) "Disable sparring haptics" else "Enable sparring haptics",
                                tint = if (localHapticsEnabled) KineticCobalt else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { undoLastAction() },
                            enabled = history.isNotEmpty(),
                            modifier = Modifier.testTag("sparring_undo_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo last point")
                        }
                        IconButton(
                            onClick = { resetMatch() },
                            modifier = Modifier.testTag("sparring_reset_button"),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset match")
                        }
                    }
                }
            }

            // Preset selector chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SparringPresets.presets, key = { it.id }) { preset ->
                        val selected = preset.id == selectedPreset.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) KineticCobalt.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) KineticCobalt else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable { resetMatch(preset) }
                                .testTag("sparring_preset_${preset.id}"),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(
                                    text = preset.title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) KineticCobalt else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = preset.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Quick AI Corner Tactics & Heavy Bag Strike Power Meter shortcuts
            if (onOpenAiTactics != null || (onOpenStrikeMeter != null && isHeavyBagPreset)) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (onOpenStrikeMeter != null && isHeavyBagPreset) {
                            FilledTonalButton(
                                onClick = onOpenStrikeMeter,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("sparring_open_power_meter_button"),
                            ) {
                                Icon(Icons.Rounded.Sensors, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Measure Bag Impact? Open Strike Power Meter")
                            }
                        }
                        if (onOpenAiTactics != null) {
                            FilledTonalButton(
                                onClick = onOpenAiTactics,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("sparring_open_ai_tactics_button"),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Need Counter Strategy? Ask AI Corner Coach")
                            }
                        }
                    }
                }
            }

            // Center Arena Timer + Round Indicator Card
            item {
                val ringColor = when {
                    phase == SparringPhase.REST -> DojoEmerald
                    phase == SparringPhase.FINISHED -> ChampionshipGold
                    secondsLeft <= 10 && phase == SparringPhase.ROUND -> CrimsonStrike
                    else -> KineticCobalt
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = DojoNavy,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .background(Brush.linearGradient(listOf(DojoNavy, DojoSlate, Color(0xFF0E223D))))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = ringColor.copy(alpha = 0.2f),
                            ) {
                                Text(
                                    text = when (phase) {
                                        SparringPhase.READY -> "ROUND $currentRound READY"
                                        SparringPhase.ROUND -> "ROUND $currentRound / ${selectedPreset.totalRounds}"
                                        SparringPhase.REST -> "REST INTERVAL"
                                        SparringPhase.FINISHED -> "MATCH COMPLETE"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                    ),
                                    color = ringColor,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = ChampionshipGold,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "$estCalories kcal",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color(0xFFFDE68A),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(164.dp),
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 12.dp.toPx()
                                drawArc(
                                    color = Color.White.copy(alpha = 0.12f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                                )
                                drawArc(
                                    color = ringColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f * sweepFraction,
                                    useCenter = false,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = formatClock(secondsLeft),
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.5.sp,
                                    ),
                                    color = Color.White,
                                )
                                Text(
                                    text = if (isRunning) "LIVE" else if (phase == SparringPhase.FINISHED) "DONE" else "PAUSED",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                    color = Color(0xFF94A3B8),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Live Audio Cue / Bell Status Pill
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.09f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = ChampionshipGold,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = lastAudioCueLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFE2E8F0),
                                    maxLines = 1,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = {
                                    when (phase) {
                                        SparringPhase.READY -> {
                                            phase = SparringPhase.ROUND
                                            isRunning = true
                                            lastAudioCueLabel = "Round $currentRound bell · Sijak!"
                                            bellPlayer.playRoundStartBell(soundCuesEnabled)
                                            haptics.triggerIntervalTransition(isStartingActive = true, enabled = localHapticsEnabled)
                                            audioCoach.speakCue(
                                                if (isHeavyBagPreset) "Round $currentRound. Begin!" else "Round $currentRound. Sijak!",
                                                enabled = voiceCoachEnabled,
                                            )
                                        }
                                        SparringPhase.FINISHED -> resetMatch()
                                        else -> {
                                            val nextRunning = !isRunning
                                            isRunning = nextRunning
                                            if (nextRunning) {
                                                lastAudioCueLabel = "Round resumed · Gyesok"
                                                haptics.triggerIntervalTransition(isStartingActive = true, enabled = localHapticsEnabled)
                                                audioCoach.speakCue("Gyesok!", enabled = voiceCoachEnabled)
                                            } else {
                                                lastAudioCueLabel = "Paused · Kalyeo"
                                                haptics.triggerRepTick(enabled = localHapticsEnabled, isMilestone = false)
                                                audioCoach.speakCue("Kalyeo.", enabled = voiceCoachEnabled)
                                            }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isRunning) ChampionshipGold else CrimsonStrike,
                                    contentColor = if (isRunning) DojoNavy else Color.White,
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("sparring_start_pause_button"),
                            ) {
                                Icon(
                                    imageVector = when {
                                        phase == SparringPhase.FINISHED -> Icons.Rounded.Refresh
                                        isRunning -> Icons.Rounded.Pause
                                        else -> Icons.Rounded.PlayArrow
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        phase == SparringPhase.FINISHED -> "New Match"
                                        isRunning -> "Kalyeo (Pause)"
                                        phase == SparringPhase.READY -> "Sijak (Start)"
                                        else -> "Gyesok (Resume)"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                )
                            }

                            if (phase == SparringPhase.ROUND) {
                                OutlinedButton(
                                    onClick = {
                                        val winnerBlue = when {
                                            blueScore > redScore -> true
                                            redScore > blueScore -> false
                                            else -> null
                                        }
                                        finishRound(winnerBlue, "Called")
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("sparring_end_round_button"),
                                ) {
                                    Text("End Rd", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            // Chong (Blue) vs Hong (Red) Live Electronic Scoreboard
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FighterScoreColumn(
                        fighterLabel = "CHONG · BLUE",
                        score = blueScore,
                        roundsWon = blueRoundsWon,
                        gamJeom = blueGamJeom,
                        gradient = listOf(Color(0xFF0C4A6E), Color(0xFF0369A1)),
                        accent = Color(0xFF38BDF8),
                        enabled = phase != SparringPhase.FINISHED,
                        onScore = { pts, label -> applyScore(true, pts, label) },
                        onPenalty = { applyScore(true, 1, "Gam-jeom", isPenalty = true) },
                        tagPrefix = "blue",
                        modifier = Modifier.weight(1f),
                    )
                    FighterScoreColumn(
                        fighterLabel = "HONG · RED",
                        score = redScore,
                        roundsWon = redRoundsWon,
                        gamJeom = redGamJeom,
                        gradient = listOf(Color(0xFF7F1D1D), Color(0xFFB91C1C)),
                        accent = Color(0xFFFDA4AF),
                        enabled = phase != SparringPhase.FINISHED,
                        onScore = { pts, label -> applyScore(false, pts, label) },
                        onPenalty = { applyScore(false, 1, "Gam-jeom", isPenalty = true) },
                        tagPrefix = "red",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Save Match Button
            item {
                AnimatedVisibility(visible = totalElapsedSec >= 10 || history.isNotEmpty()) {
                    FilledTonalButton(
                        onClick = {
                            if (!matchSaved) {
                                val winnerTag = when {
                                    blueRoundsWon > redRoundsWon || (blueRoundsWon == redRoundsWon && blueScore > redScore) -> "Blue Wins"
                                    redRoundsWon > blueRoundsWon || (blueRoundsWon == redRoundsWon && redScore > blueScore) -> "Red Wins"
                                    else -> "Draw"
                                }
                                onSaveMatch(
                                    "Sparring · ${selectedPreset.title} ($winnerTag)",
                                    totalElapsedSec.coerceAtLeast(30),
                                    currentRound.coerceAtLeast(1),
                                    blueScore + redScore,
                                )
                                matchSaved = true
                            }
                        },
                        enabled = !matchSaved,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sparring_save_match_button"),
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (matchSaved) "Saved to Training History" else "Save Sparring Session to History")
                    }
                }
            }

            // Live Match Event Ticker
            item {
                Text(
                    text = "Match Event Feed",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }

            if (history.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Rounded.SportsMartialArts, contentDescription = null, tint = KineticCobalt)
                            Text(
                                text = "Tap any WT scoring button above to log punches (+1), trunk kicks (+2), head kicks (+3), turning kicks (+4/+5), or Gam-jeom penalties.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(history.take(12)) { ev ->
                    val badgeColor = if (ev.isBlue) Color(0xFF0284C7) else Color(0xFFDC2626)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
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
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(badgeColor),
                                )
                                Text(
                                    text = if (ev.isPenalty) {
                                        "${if (ev.isBlue) "Blue" else "Red"} penalty (+1 opponent)"
                                    } else {
                                        "${if (ev.isBlue) "Blue" else "Red"} · ${ev.label}"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                            Text(
                                text = "R${ev.round} ${ev.timestampLabel}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun FighterScoreColumn(
    fighterLabel: String,
    score: Int,
    roundsWon: Int,
    gamJeom: Int,
    gradient: List<Color>,
    accent: Color,
    enabled: Boolean,
    onScore: (points: Int, label: String) -> Unit,
    onPenalty: () -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = gradient.first(),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .background(Brush.verticalGradient(gradient))
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = fighterLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                ),
                color = accent,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "$score",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = Color.White,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = "$roundsWon RD",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ChampionshipGold.copy(alpha = 0.25f),
                ) {
                    Text(
                        text = "GJ $gamJeom",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFFEF08A),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            // Authentic WT Point Buttons (48.dp min touch height!)
            val buttons = listOf(
                1 to "Punch +1",
                2 to "Body +2",
                3 to "Head +3",
                4 to "Spin Body +4",
                5 to "Spin Head +5",
            )
            buttons.forEach { (pts, label) ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = if (enabled) 0.16f else 0.08f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = enabled) { onScore(pts, label) }
                        .testTag("sparring_${tagPrefix}_pts_$pts"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.Black.copy(alpha = 0.28f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = enabled, onClick = onPenalty)
                    .testTag("sparring_${tagPrefix}_penalty"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = Color(0xFFFDE047),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Gam-jeom",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFFEF08A),
                    )
                }
            }
        }
    }
}
