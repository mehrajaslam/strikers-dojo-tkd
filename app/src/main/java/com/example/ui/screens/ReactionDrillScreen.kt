package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdvancedDojoStats
import com.example.data.ExerciseDefinition
import com.example.data.ReactionMode
import com.example.data.ReactionPace
import com.example.data.TaekwondoCatalog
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
import com.example.ui.trainer.DojoSfxEngine
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class ReflexStage { SETUP, ACTIVE, RESULTS }

@Composable
fun ReactionDrillScreen(
    advancedStats: AdvancedDojoStats,
    voiceCoachEnabled: Boolean,
    soundCuesEnabled: Boolean,
    hapticsEnabled: Boolean,
    onBack: () -> Unit,
    onCompleteDrill: (
        modeLabel: String,
        durationSeconds: Int,
        hitsCompleted: Int,
        bestReactionMs: Int,
        bestCombo: Int,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val audioCoach = remember { DojoAudioCoach(context) }
    val bellPlayer = remember { DojoBellPlayer(context) }
    val sfxEngine = remember { DojoSfxEngine(context) }
    val haptics = remember { DojoHaptics(context) }
    DisposableEffect(Unit) {
        onDispose {
            audioCoach.release()
            bellPlayer.release()
            sfxEngine.release()
            haptics.cancel()
        }
    }

    var stage by remember { mutableStateOf(ReflexStage.SETUP) }
    var mode by remember { mutableStateOf(ReactionMode.COMBAT) }
    var pace by remember { mutableStateOf(ReactionPace.PRO) }
    var durationSec by remember { mutableIntStateOf(60) }

    var remainingSec by remember { mutableIntStateOf(60) }
    var activeExercise by remember { mutableStateOf<ExerciseDefinition?>(null) }
    var waitingForStrike by remember { mutableStateOf(false) }
    var promptShownAtMs by remember { mutableLongStateOf(0L) }
    var promptToken by remember { mutableIntStateOf(0) }
    var lastReactionMs by remember { mutableIntStateOf(0) }
    var lastWasMiss by remember { mutableStateOf(false) }
    var comboStreak by remember { mutableIntStateOf(0) }
    var bestSessionCombo by remember { mutableIntStateOf(0) }
    var missesCount by remember { mutableIntStateOf(0) }
    val reactionHistory = remember { mutableStateListOf<Int>() }

    val exercisePool = remember(mode) {
        TaekwondoCatalog.exercises.filter { it.category in mode.categories }
            .ifEmpty { TaekwondoCatalog.exercises }
    }

    fun finishSession() {
        stage = ReflexStage.RESULTS
        waitingForStrike = false
        activeExercise = null
        val elapsed = (durationSec - remainingSec).coerceAtLeast(1)
        val bestMs = reactionHistory.minOrNull() ?: 0
        bellPlayer.playRoundEndTripleBell(soundCuesEnabled)
        haptics.triggerRoundComplete(hapticsEnabled)
        audioCoach.speakCue("Time! Great reflex round.", enabled = voiceCoachEnabled)
        if (reactionHistory.isNotEmpty() || elapsed >= 15) {
            onCompleteDrill(mode.label, elapsed, reactionHistory.size, bestMs, bestSessionCombo)
        }
    }

    fun startSession() {
        remainingSec = durationSec
        activeExercise = null
        waitingForStrike = false
        lastReactionMs = 0
        lastWasMiss = false
        comboStreak = 0
        bestSessionCombo = 0
        missesCount = 0
        reactionHistory.clear()
        promptToken++
        stage = ReflexStage.ACTIVE
        bellPlayer.playRoundStartBell(soundCuesEnabled)
        haptics.triggerIntervalTransition(isStartingActive = true, enabled = hapticsEnabled)
        audioCoach.speakCue("Guard up. Begin!", enabled = voiceCoachEnabled)
    }

    // Main session clock with voice-guided interval countdowns
    LaunchedEffect(stage) {
        if (stage != ReflexStage.ACTIVE) return@LaunchedEffect
        while (stage == ReflexStage.ACTIVE && remainingSec > 0) {
            delay(1000L)
            remainingSec--
            when {
                durationSec >= 60 && remainingSec == 30 -> {
                    audioCoach.speakCue("Thirty seconds remaining.", enabled = voiceCoachEnabled, speechRate = 1.1f)
                }
                remainingSec == 10 -> {
                    bellPlayer.playTenSecondClapper(soundCuesEnabled)
                    haptics.triggerCountdownCue(secondsLeft = 10, enabled = hapticsEnabled)
                    audioCoach.speakCue("Ten seconds! Finish fast.", enabled = voiceCoachEnabled, speechRate = 1.18f)
                }
                remainingSec in 1..3 -> {
                    bellPlayer.playCountdownBeep(soundCuesEnabled, finalSecond = remainingSec == 1)
                    haptics.triggerCountdownCue(secondsLeft = remainingSec, enabled = hapticsEnabled)
                    val word = when (remainingSec) {
                        3 -> "Three"
                        2 -> "Two"
                        else -> "One"
                    }
                    audioCoach.speakCue(word, enabled = voiceCoachEnabled, speechRate = 1.2f)
                }
            }
            if (remainingSec == 0) {
                finishSession()
            }
        }
    }

    // Random strike prompt loop
    LaunchedEffect(stage, promptToken) {
        if (stage != ReflexStage.ACTIVE) return@LaunchedEffect
        val waitMs = Random.nextInt(pace.minDelayMs, pace.maxDelayMs + 1).toLong()
        delay(waitMs)
        if (stage != ReflexStage.ACTIVE) return@LaunchedEffect

        val nextMove = exercisePool.random()
        activeExercise = nextMove
        waitingForStrike = true
        lastWasMiss = false
        promptShownAtMs = System.currentTimeMillis()
        audioCoach.speakCue(nextMove.name, enabled = voiceCoachEnabled, speechRate = 1.22f)
        haptics.triggerImpact(nextMove.category, hapticsEnabled)

        // Timeout window if athlete doesn't tap in time
        val currentToken = promptToken
        delay(pace.windowMs.toLong())
        if (stage == ReflexStage.ACTIVE && waitingForStrike && promptToken == currentToken) {
            waitingForStrike = false
            activeExercise = null
            lastWasMiss = true
            comboStreak = 0
            missesCount++
            promptToken++
        }
    }

    fun registerHit() {
        val current = activeExercise ?: return
        if (!waitingForStrike || stage != ReflexStage.ACTIVE) return
        val delta = (System.currentTimeMillis() - promptShownAtMs).toInt().coerceIn(80, pace.windowMs)
        waitingForStrike = false
        activeExercise = null
        lastReactionMs = delta
        lastWasMiss = false
        reactionHistory.add(delta)
        comboStreak++
        if (comboStreak > bestSessionCombo) bestSessionCombo = comboStreak
        sfxEngine.triggerTargetImpact(
            technique = current.animation,
            sfxEnabled = soundCuesEnabled,
            kiHapEnabled = voiceCoachEnabled && comboStreak % 3 == 0,
        )
        haptics.triggerImpact(current.category, hapticsEnabled)
        promptToken++
    }

    val elapsedSec = (durationSec - remainingSec).coerceAtLeast(0)
    val estCalories = ((elapsedSec / 60f) * (8.8f * 70f * 3.5f / 200f)).roundToInt()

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
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("reflex_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                text = "Reflex Strike Coach",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "Live reaction timing (ms) & combo callouts",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (advancedStats.bestReactionMs > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ChampionshipGold.copy(alpha = 0.16f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "PR ${advancedStats.bestReactionMs}ms",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = ChampionshipGold,
                                )
                            }
                        }
                    }
                }
            }

            item {
                AnimatedContent(targetState = stage, label = "reflex_stage") { currentStage ->
                    when (currentStage) {
                        ReflexStage.SETUP -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            // PR Banner
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = DojoNavy,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .background(Brush.linearGradient(listOf(DojoNavy, Color(0xFF3B0764), Color(0xFF0E2A47))))
                                        .padding(18.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "REACT · STRIKE · RECORD",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                letterSpacing = 1.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = KineticCobalt,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Tap the glowing pad the instant each strike flashes.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White,
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "Best Combo: ${advancedStats.bestComboStreak} · Drills: ${advancedStats.totalReactionDrills}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            color = Color(0xFFCBD5E1),
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = KineticCobalt.copy(alpha = 0.22f),
                                        modifier = Modifier.size(56.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Speed, contentDescription = null, tint = KineticCobalt, modifier = Modifier.size(28.dp))
                                        }
                                    }
                                }
                            }

                            Text("Drill Focus", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReactionMode.entries.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        pair.forEach { m ->
                                            val selected = mode == m
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = if (selected) KineticCobalt.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .border(
                                                        width = if (selected) 1.5.dp else 1.dp,
                                                        color = if (selected) KineticCobalt else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                                        shape = RoundedCornerShape(16.dp),
                                                    )
                                                    .clickable { mode = m }
                                                    .padding(14.dp)
                                                    .testTag("reflex_mode_${m.name.lowercase()}"),
                                            ) {
                                                Column {
                                                    Text(
                                                        text = m.label,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (selected) KineticCobalt else MaterialTheme.colorScheme.onSurface,
                                                    )
                                                    Text(
                                                        text = m.subtitle,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Text("Reaction Pace", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ReactionPace.entries.forEach { p ->
                                    val selected = pace == p
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) CrimsonStrike else MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(
                                                1.dp,
                                                if (selected) CrimsonStrike else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                                RoundedCornerShape(14.dp),
                                            )
                                            .clickable { pace = p }
                                            .testTag("reflex_pace_${p.name.lowercase()}"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = p.label,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }

                            Text("Round Length", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(45, 60, 90, 120).forEach { sec ->
                                    val selected = durationSec == sec
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) DojoSlate else MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(
                                                1.dp,
                                                if (selected) KineticCobalt else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                                RoundedCornerShape(14.dp),
                                            )
                                            .clickable { durationSec = sec }
                                            .testTag("reflex_dur_$sec"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "${sec}s",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = MonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = { startSession() },
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonStrike),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("reflex_start_button"),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Launch Reflex Arena",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }

                        ReflexStage.ACTIVE -> {
                            val infinite = rememberInfiniteTransition(label = "pulse")
                            val pulseScale by infinite.animateFloat(
                                initialValue = 0.88f,
                                targetValue = 1.06f,
                                animationSpec = infiniteRepeatable(
                                    tween(520, easing = FastOutSlowInEasing),
                                    RepeatMode.Reverse,
                                ),
                                label = "pulse_scale",
                            )
                            val activeMove = activeExercise
                            val arenaBg = when {
                                waitingForStrike -> Color(0xFF7F1D1D)
                                lastWasMiss -> Color(0xFF451A03)
                                else -> DojoNavy
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                // Live HUD Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    ReflexHudChip(label = "TIME", value = "${remainingSec}s", color = KineticCobalt, modifier = Modifier.weight(1f))
                                    ReflexHudChip(label = "COMBO", value = "x$comboStreak", color = ChampionshipGold, modifier = Modifier.weight(1f))
                                    ReflexHudChip(label = "LAST", value = if (lastReactionMs > 0) "${lastReactionMs}ms" else "--", color = DojoEmerald, modifier = Modifier.weight(1f))
                                    ReflexHudChip(label = "KCAL", value = "$estCalories", color = CrimsonStrike, modifier = Modifier.weight(1f))
                                }

                                // Massive Interactive Target Strike Pad
                                Surface(
                                    shape = RoundedCornerShape(28.dp),
                                    color = arenaBg,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(340.dp)
                                        .clip(RoundedCornerShape(28.dp))
                                        .border(
                                            width = if (waitingForStrike) 3.dp else 1.5.dp,
                                            color = if (waitingForStrike) CrimsonStrike else KineticCobalt.copy(alpha = 0.45f),
                                            shape = RoundedCornerShape(28.dp),
                                        )
                                        .clickable(enabled = waitingForStrike) { registerHit() }
                                        .testTag("reflex_target_pad"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val r = size.minDimension * 0.34f * if (waitingForStrike) pulseScale else 0.92f
                                            drawCircle(
                                                color = if (waitingForStrike) CrimsonStrike.copy(alpha = 0.25f) else KineticCobalt.copy(alpha = 0.1f),
                                                radius = r * 1.25f,
                                            )
                                            drawCircle(
                                                color = if (waitingForStrike) ChampionshipGold else KineticCobalt.copy(alpha = 0.4f),
                                                radius = r,
                                                style = Stroke(width = if (waitingForStrike) 8f else 3f),
                                            )
                                        }

                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(24.dp),
                                        ) {
                                            if (waitingForStrike && activeMove != null) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = ChampionshipGold,
                                                ) {
                                                    Text(
                                                        text = "STRIKE NOW · ${activeMove.side.label.uppercase()}",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.ExtraBold,
                                                            letterSpacing = 1.sp,
                                                        ),
                                                        color = DojoNavy,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(14.dp))
                                                Text(
                                                    text = activeMove.name,
                                                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = Color.White,
                                                    textAlign = TextAlign.Center,
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = activeMove.koreanName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = Color(0xFFFDE68A),
                                                )
                                                Spacer(modifier = Modifier.height(16.dp))
                                                Text(
                                                    text = "TAP PAD ON IMPACT",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        letterSpacing = 1.sp,
                                                    ),
                                                    color = Color(0xFFFECDD3),
                                                )
                                            } else {
                                                Icon(
                                                    Icons.Rounded.Bolt,
                                                    contentDescription = null,
                                                    tint = if (lastWasMiss) ChampionshipGold else KineticCobalt,
                                                    modifier = Modifier.size(44.dp),
                                                )
                                                Spacer(modifier = Modifier.height(10.dp))
                                                Text(
                                                    text = if (lastWasMiss) "TOO SLOW — GUARD UP!" else "STAY LIGHT · GUARD UP",
                                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White,
                                                    textAlign = TextAlign.Center,
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = if (lastReactionMs > 0) "Previous strike: ${lastReactionMs}ms" else "Waiting for callout…",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                                                    color = Color(0xFF94A3B8),
                                                )
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = { finishSession() },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("reflex_stop_button"),
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Finish & View Telemetry")
                                }
                            }
                        }

                        ReflexStage.RESULTS -> {
                            val avgMs = if (reactionHistory.isNotEmpty()) reactionHistory.average().roundToInt() else 0
                            val bestMs = reactionHistory.minOrNull() ?: 0
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = DojoNavy,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .background(Brush.linearGradient(listOf(DojoNavy, DojoSlate)))
                                            .padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Text(
                                            text = "REFLEX TELEMETRY REPORT",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                letterSpacing = 1.1.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = ChampionshipGold,
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            ReflexHudChip("FASTEST", if (bestMs > 0) "${bestMs}ms" else "--", DojoEmerald, Modifier.weight(1f))
                                            ReflexHudChip("AVERAGE", if (avgMs > 0) "${avgMs}ms" else "--", KineticCobalt, Modifier.weight(1f))
                                            ReflexHudChip("HITS", "${reactionHistory.size}", ChampionshipGold, Modifier.weight(1f))
                                            ReflexHudChip("MISSES", "$missesCount", CrimsonStrike, Modifier.weight(1f))
                                        }

                                        // Reaction Latency Sparkline Graph
                                        if (reactionHistory.size >= 2) {
                                            Text(
                                                text = "Strike Reaction Curve (lower is faster)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFCBD5E1),
                                            )
                                            ReactionSparklineChart(
                                                samplesMs = reactionHistory.toList(),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(130.dp),
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = "Best combo: x$bestSessionCombo · Est. burn: $estCalories kcal",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFFE2E8F0),
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = { startSession() },
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonStrike),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("reflex_retry_button"),
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Run Again")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReflexHudChip(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = DojoSlate,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = color,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color(0xFF94A3B8),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ReactionSparklineChart(
    samplesMs: List<Int>,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val minVal = (samplesMs.minOrNull() ?: 200).toFloat()
        val maxVal = (samplesMs.maxOrNull() ?: 1200).toFloat().coerceAtLeast(minVal + 100f)
        val pad = 16.dp.toPx()
        val chartW = size.width - pad * 2
        val chartH = size.height - pad * 2

        val points = samplesMs.mapIndexed { idx, ms ->
            val x = pad + chartW * (idx.toFloat() / (samplesMs.size - 1).coerceAtLeast(1))
            val norm = (ms - minVal) / (maxVal - minVal)
            val y = pad + chartH * (1f - norm)
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, size.height - pad)
            lineTo(points.first().x, size.height - pad)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(KineticCobalt.copy(alpha = 0.35f), Color.Transparent)
            ),
        )
        drawPath(
            path = linePath,
            color = KineticCobalt,
            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
        )
        points.forEach { pt ->
            drawCircle(color = ChampionshipGold, radius = 4.5.dp.toPx(), center = pt)
        }
    }
}
