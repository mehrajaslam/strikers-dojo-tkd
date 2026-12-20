package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AnimationTechnique
import com.example.data.BurnIntensity
import com.example.data.CalorieEstimator
import com.example.data.ExerciseDefinition
import com.example.data.ExerciseSide
import com.example.data.TaekwondoCatalog
import com.example.data.formatDurationColon
import com.example.ui.theme.BeltBlack
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.DojoEmerald
import com.example.ui.theme.KineticCobalt
import com.example.ui.theme.MonoFontFamily
import com.example.ui.trainer.CameraPreset3D
import com.example.ui.trainer.DojoAudioCoach
import com.example.ui.trainer.DojoHaptics
import com.example.ui.trainer.DojoSfxEngine
import com.example.ui.trainer.Taekwondo3DTrainerView
import com.example.ui.trainer.TechniqueThumbnailCanvas
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisePlayerScreen(
    titlePrefix: String,
    beltId: String,
    beltColorHex: Long,
    exercises: List<ExerciseDefinition>,
    startIndex: Int,
    athleteName: String,
    streakDays: Int,
    voiceCoachEnabled: Boolean,
    soundCuesEnabled: Boolean,
    hapticsEnabled: Boolean = true,
    isSingleTechnique: Boolean,
    onBack: () -> Unit,
    onProgressChanged: (completedCount: Int, elapsedSeconds: Int, lastIndex: Int) -> Unit,
    onSessionFinished: (elapsedSeconds: Int, totalReps: Int, lastExerciseName: String) -> Unit,
    onExportWorkoutPdf: ((ShareableWorkoutSummary) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val audioCoach = remember(context) { DojoAudioCoach(context) }
    val dojoHaptics = remember(context) { DojoHaptics(context) }
    val dojoSfx = remember(context) { DojoSfxEngine(context) }
    DisposableEffect(Unit) {
        onDispose {
            dojoHaptics.cancel()
            dojoSfx.release()
            audioCoach.release()
        }
    }

    var currentIndex by remember { mutableIntStateOf(startIndex.coerceIn(0, (exercises.size - 1).coerceAtLeast(0))) }
    val exercise = exercises[currentIndex]

    var isPlaying by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var showStudioPose by remember { mutableStateOf(false) }
    var showTargetGuides by remember { mutableStateOf(true) }
    var localHapticsEnabled by remember(hapticsEnabled) { mutableStateOf(hapticsEnabled) }
    var localSfxEnabled by remember(soundCuesEnabled) { mutableStateOf(soundCuesEnabled) }
    var kiHapEnabled by remember(soundCuesEnabled) { mutableStateOf(soundCuesEnabled) }
    var localVoiceEnabled by remember(voiceCoachEnabled) { mutableStateOf(voiceCoachEnabled) }
    var detailedCoachMode by remember { mutableStateOf(false) }
    var manualPhaseT by remember(currentIndex) { mutableStateOf<Float?>(null) }
    var cameraPreset by remember { mutableStateOf(CameraPreset3D.THREE_QUARTER) }
    var tempoMs by remember { mutableIntStateOf(1800) }

    // Auto rest interval state between moves (default 15s with Skip & +15s)
    var isResting by remember { mutableStateOf(false) }
    var restRemainingSec by remember { mutableIntStateOf(15) }
    var restTotalSec by remember { mutableIntStateOf(15) }

    var remainingSec by remember(currentIndex) { mutableIntStateOf(exercise.durationSec) }
    var completedReps by remember(currentIndex) { mutableIntStateOf(0) }
    var totalElapsedSec by remember { mutableIntStateOf(0) }
    var burnedKcal by remember { mutableDoubleStateOf(0.0) }
    var accumulatedReps by remember { mutableIntStateOf(0) }
    var sessionCompleted by remember { mutableStateOf(false) }

    val targetSessionKcal = remember(exercises) {
        CalorieEstimator.estimateTotalSessionKcal(exercises).coerceAtLeast(1.0)
    }
    val currentMet = remember(exercise.id, tempoMs) {
        CalorieEstimator.effectiveMet(exercise, tempoMs)
    }
    val currentKcalPerMin = remember(currentMet) {
        CalorieEstimator.kcalPerMinute(currentMet)
    }
    val currentIntensity = remember(currentMet) {
        CalorieEstimator.intensityFor(currentMet)
    }

    val belt = remember(beltId) { TaekwondoCatalog.beltById(beltId) }
    val beltColor = if (beltId == "black") BeltBlack else Color(beltColorHex)
    var showHeroCard by remember { mutableStateOf(false) }
    val studioDrawable = when {
        exercise.animation == AnimationTechnique.BACK_KICK -> R.drawable.img_back_kick_pose
        exercise.animation == AnimationTechnique.SIDE_KICK -> R.drawable.img_black_belt_banner
        exercise.animation == AnimationTechnique.GUARD_BOUNCE -> R.drawable.img_white_belt_dobok
        else -> null
    }

    val nextExercise = if (!isSingleTechnique && currentIndex < exercises.lastIndex) {
        exercises[currentIndex + 1]
    } else null

    fun advanceToNextOrFinish(countAsRest: Boolean) {
        if (isSingleTechnique || currentIndex >= exercises.lastIndex) {
            sessionCompleted = true
            isResting = false
            dojoHaptics.triggerRoundComplete(localHapticsEnabled)
            onSessionFinished(totalElapsedSec.coerceAtLeast(15), accumulatedReps, exercise.name)
        } else {
            val nextIdx = currentIndex + 1
            onProgressChanged(nextIdx, totalElapsedSec, nextIdx)
            if (countAsRest) {
                restTotalSec = 15
                restRemainingSec = 15
                isResting = true
                isPlaying = true
                dojoHaptics.triggerIntervalTransition(isStartingActive = false, enabled = localHapticsEnabled)
                audioCoach.speakCue(
                    text = "Rest 15 seconds. Next up: ${exercises[nextIdx].name.replace("-", " ")}",
                    enabled = voiceCoachEnabled && !isMuted,
                )
            } else {
                isResting = false
                currentIndex = nextIdx
                dojoHaptics.triggerIntervalTransition(isStartingActive = true, enabled = localHapticsEnabled)
            }
        }
    }

    // Voice cue when starting an exercise (not while resting)
    LaunchedEffect(currentIndex, isResting) {
        if (isResting || sessionCompleted) return@LaunchedEffect
        showStudioPose = false
        audioCoach.speakCue(
            text = exercise.name.replace("-", " "),
            enabled = voiceCoachEnabled && !isMuted,
        )
    }

    // Rest interval countdown loop
    LaunchedEffect(isResting, isPlaying, restRemainingSec, sessionCompleted) {
        if (!isResting || !isPlaying || sessionCompleted) return@LaunchedEffect
        while (isResting && isPlaying && restRemainingSec > 0 && !sessionCompleted) {
            delay(1000L)
            restRemainingSec = (restRemainingSec - 1).coerceAtLeast(0)
            totalElapsedSec += 1
            burnedKcal += CalorieEstimator.restKcalPerSecond()
            if (restRemainingSec in 1..3) {
                audioCoach.playRepChime(enabled = soundCuesEnabled && !isMuted, isComplete = false)
                dojoHaptics.triggerCountdownCue(secondsLeft = restRemainingSec, enabled = localHapticsEnabled)
            }
        }
        if (isResting && restRemainingSec == 0 && !sessionCompleted) {
            audioCoach.playRepChime(enabled = soundCuesEnabled && !isMuted, isComplete = true)
            dojoHaptics.triggerIntervalTransition(isStartingActive = true, enabled = localHapticsEnabled)
            isResting = false
            currentIndex = (currentIndex + 1).coerceAtMost(exercises.lastIndex)
        }
    }

    // Exercise countdown timer + rep cadence + auto-rest
    LaunchedEffect(currentIndex, isPlaying, isResting, remainingSec, tempoMs, sessionCompleted) {
        if (!isPlaying || isResting || sessionCompleted) return@LaunchedEffect
        val secPerRep = (exercise.durationSec.toFloat() / exercise.reps.coerceAtLeast(1)).coerceAtLeast(0.6f)
        while (isPlaying && !isResting && remainingSec > 0 && !sessionCompleted) {
            delay(1000L)
            remainingSec = (remainingSec - 1).coerceAtLeast(0)
            totalElapsedSec += 1
            burnedKcal += CalorieEstimator.kcalPerSecond(exercise, tempoMs)
            val elapsedInExercise = exercise.durationSec - remainingSec
            val newReps = ((elapsedInExercise / secPerRep).toInt()).coerceIn(0, exercise.reps)
            if (newReps > completedReps) {
                completedReps = newReps
                val isMilestone = newReps == exercise.reps || newReps % 5 == 0
                audioCoach.playRepChime(enabled = soundCuesEnabled && !isMuted, isComplete = false)
                dojoHaptics.triggerRepTick(enabled = localHapticsEnabled, isMilestone = isMilestone)
            }
            if (remainingSec in 1..3 && remainingSec > 0) {
                dojoHaptics.triggerCountdownCue(secondsLeft = remainingSec, enabled = localHapticsEnabled)
            }
        }
        if (!isResting && remainingSec == 0 && !sessionCompleted) {
            accumulatedReps += exercise.reps
            audioCoach.playRepChime(enabled = soundCuesEnabled && !isMuted, isComplete = true)
            advanceToNextOrFinish(countAsRest = true)
        }
    }

    val exerciseProgress = if (exercise.durationSec > 0) {
        ((exercise.durationSec - remainingSec).toFloat() / exercise.durationSec).coerceIn(0f, 1f)
    } else 0f

    Column(modifier = modifier.fillMaxSize()) {
        CenterAlignedTopAppBar(
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isResting) "Rest & Recover" else exercise.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                    Text(
                        text = if (isSingleTechnique) {
                            "${exercise.koreanName} · Single Drill"
                        } else if (isResting && nextExercise != null) {
                            "Next: ${nextExercise.name} (${currentIndex + 2}/${exercises.size})"
                        } else {
                            "$titlePrefix · ${currentIndex + 1}/${exercises.size}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = {
                        if (!isSingleTechnique && !sessionCompleted) {
                            onProgressChanged(currentIndex, totalElapsedSec, currentIndex)
                        }
                        onBack()
                    },
                    modifier = Modifier.testTag("player_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(
                    onClick = { isMuted = !isMuted },
                    modifier = Modifier.testTag("player_mute_button"),
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff
                        else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = if (isMuted) "Unmute coach audio" else "Mute coach audio",
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        )

        if (sessionCompleted) {
            val summary = ShareableWorkoutSummary(
                title = if (isSingleTechnique) exercise.name else titlePrefix,
                beltName = belt.name,
                beltColorHex = belt.beltColorHex,
                athleteName = athleteName,
                durationSeconds = totalElapsedSec.coerceAtLeast(1),
                exercisesCompleted = if (isSingleTechnique) 1 else exercises.size,
                repsCompleted = accumulatedReps.coerceAtLeast(exercise.reps),
                streakDays = streakDays,
                subtitle = if (isSingleTechnique) "Single Technique Drill" else "Session Completed",
                estimatedCalories = kotlin.math.round(burnedKcal).toInt().coerceAtLeast(1),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(modifier = Modifier.widthIn(max = 520.dp)) {
                    WorkoutSummaryCard(summary = summary)
                }
                Button(
                    onClick = { shareWorkoutSummary(context, summary) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonStrike,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .height(52.dp)
                        .testTag("player_share_summary_button"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share Completion Card", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
                if (onExportWorkoutPdf != null) {
                    OutlinedButton(
                        onClick = { onExportWorkoutPdf(summary) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                            .height(50.dp)
                            .testTag("player_export_pdf_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            tint = KineticCobalt,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Export PDF Report",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = KineticCobalt,
                        )
                    }
                }
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .height(50.dp)
                        .testTag("player_done_return_button"),
                ) {
                    Text("Back to Plan")
                }
            }
        } else if (isResting && nextExercise != null) {
            // Auto Rest Interval UI with +15s & Skip Rest buttons
            val restProgress = if (restTotalSec > 0) {
                (restRemainingSec.toFloat() / restTotalSec).coerceIn(0f, 1f)
            } else 0f

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .navigationBarsPadding(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Text(
                        text = "TAKE A BREATHER",
                        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp),
                        color = KineticCobalt,
                    )

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ChampionshipGold.copy(alpha = 0.14f),
                        modifier = Modifier.border(1.dp, ChampionshipGold.copy(alpha = 0.4f), RoundedCornerShape(999.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Live calories burned",
                                tint = ChampionshipGold,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${CalorieEstimator.formatLiveKcal(burnedKcal)} kcal burned · Active recovery",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier.size(190.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 12.dp.toPx()
                            val inset = stroke / 2f
                            val arcSize = Size(size.width - stroke, size.height - stroke)
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round),
                            )
                            drawArc(
                                color = KineticCobalt,
                                startAngle = -90f,
                                sweepAngle = restProgress * 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round),
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "00:${"%02d".format(restRemainingSec)}",
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = if (isPlaying) "RESTING" else "PAUSED",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // +15s and Skip Rest controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                restRemainingSec = (restRemainingSec + 15).coerceAtMost(120)
                                restTotalSec = maxOf(restTotalSec, restRemainingSec)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("rest_add_15s_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("+15s")
                        }
                        Button(
                            onClick = {
                                dojoHaptics.triggerIntervalTransition(isStartingActive = true, enabled = localHapticsEnabled)
                                isResting = false
                                currentIndex = (currentIndex + 1).coerceAtMost(exercises.lastIndex)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonStrike,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("rest_skip_button"),
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Skip Rest")
                        }
                    }

                    // Pause / Resume rest toggle
                    TextButton(onClick = { isPlaying = !isPlaying }) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isPlaying) "Pause Rest Timer" else "Resume Rest Timer")
                    }

                    // Up Next Exercise Preview Card
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TechniqueThumbnailCanvas(
                                technique = nextExercise.animation,
                                side = nextExercise.side,
                                beltColor = beltColor,
                                modifier = Modifier
                                    .size(width = 88.dp, height = 64.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "UP NEXT · ${currentIndex + 2}/${exercises.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrimsonStrike,
                                )
                                Text(
                                    text = nextExercise.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = "${nextExercise.reps} reps · ${nextExercise.durationSec}s · ${nextExercise.level.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Interactive 3D WebGL Taekwondo Athlete Stage (drag 360° to orbit, pinch to zoom)
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.06f)
                            .clip(RoundedCornerShape(24.dp)),
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (showHeroCard) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0xFFEAF2FA)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_practice_athlete),
                                        contentDescription = "Strikers Dojo practice athlete character",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize().padding(8.dp),
                                    )
                                }
                                Surface(
                                    color = Color(0xCC0B1528),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(12.dp),
                                ) {
                                    Text(
                                        text = "PRACTICE CHARACTER",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            } else if (showStudioPose && studioDrawable != null) {
                                Image(
                                    painter = painterResource(id = studioDrawable),
                                    contentDescription = "${exercise.name} studio reference pose",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Surface(
                                    color = Color(0xCC0B1528),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(12.dp),
                                ) {
                                    Text(
                                        text = if (exercise.side == ExerciseSide.BOTH) "BOTH SIDES"
                                        else "${exercise.side.label.uppercase()} SIDE",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            } else {
                                Taekwondo3DTrainerView(
                                    technique = exercise.animation,
                                    side = exercise.side,
                                    beltColor = beltColor,
                                    isPlaying = isPlaying,
                                    cycleDurationMs = tempoMs,
                                    showTargetGuides = showTargetGuides,
                                    cameraPreset = cameraPreset,
                                    manualPhaseT = manualPhaseT,
                                    onTargetImpact = {
                                        if (!isResting && !sessionCompleted) {
                                            dojoHaptics.triggerImpact(
                                                category = exercise.category,
                                                enabled = localHapticsEnabled,
                                            )
                                            dojoSfx.triggerTargetImpact(
                                                technique = exercise.animation,
                                                sfxEnabled = localSfxEnabled && !isMuted,
                                                kiHapEnabled = kiHapEnabled && !isMuted,
                                            )
                                        }
                                    },
                                    onPhaseChanged = { phaseCode ->
                                        if (!isResting && !sessionCompleted && !isMuted) {
                                            audioCoach.speakMovementPhase(
                                                phaseCode = phaseCode,
                                                technique = exercise.animation,
                                                tempoMs = tempoMs,
                                                enabled = localVoiceEnabled,
                                                detailedMode = detailedCoachMode,
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("tkd_3d_stage"),
                                )
                            }

                            // Live Real-Time Calorie Burn Floating Pill on 3D Stage
                            Surface(
                                color = Color(0xCC0B1528),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                                    .border(
                                        width = 1.dp,
                                        color = if (isPlaying) ChampionshipGold.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(999.dp),
                                    )
                                    .testTag("live_calorie_stage_pill"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = "Estimated calories burned",
                                        tint = if (isPlaying) ChampionshipGold else Color(0xFF94A3B8),
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = "${CalorieEstimator.formatLiveKcal(burnedKcal)} kcal",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "· ${"%.1f".format(currentKcalPerMin)}/m",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = MonoFontFamily,
                                            fontSize = 10.sp,
                                        ),
                                        color = Color(0xFFCBD5E1),
                                    )
                                }
                            }

                            // Attached Hero Athlete Avatar Badge (tap to toggle full character view)
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(bottom = 28.dp, start = 10.dp)
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEAF2FA))
                                    .border(2.dp, if (showHeroCard) CrimsonStrike else Color.White, CircleShape)
                                    .clickable {
                                        showHeroCard = !showHeroCard
                                        if (showHeroCard) showStudioPose = false
                                    }
                                    .testTag("player_character_badge"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_practice_athlete),
                                    contentDescription = if (showHeroCard) "Return to live 3D athlete" else "View practice character",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                )
                            }

                            if (studioDrawable != null || showHeroCard) {
                                Surface(
                                    color = Color(0xDD0B1528),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(bottom = 28.dp, end = 10.dp),
                                ) {
                                    TextButton(
                                        onClick = {
                                            if (showHeroCard) {
                                                showHeroCard = false
                                            } else {
                                                showStudioPose = !showStudioPose
                                            }
                                        },
                                    ) {
                                        Text(
                                            text = if (showHeroCard || showStudioPose) "Live 3D" else "Photo",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = KineticCobalt,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3D Camera Angle Presets Row (inspect kicks from every angle)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = "Camera angles",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        CameraPreset3D.entries.forEach { preset ->
                            FilterChip(
                                selected = cameraPreset == preset,
                                onClick = {
                                    showStudioPose = false
                                    cameraPreset = preset
                                },
                                label = { Text(preset.label) },
                                modifier = Modifier.testTag("cam_preset_${preset.jsKey.lowercase()}"),
                            )
                        }
                    }

                    // Tempo, Voice Coach & Target Guides toggle chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    ) {
                        FilterChip(
                            selected = localVoiceEnabled,
                            onClick = { localVoiceEnabled = !localVoiceEnabled },
                            leadingIcon = {
                                Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Voice") },
                            modifier = Modifier.testTag("toggle_voice_coach_chip"),
                        )
                        FilterChip(
                            selected = detailedCoachMode,
                            onClick = {
                                detailedCoachMode = !detailedCoachMode
                                if (detailedCoachMode) {
                                    localVoiceEnabled = true
                                    tempoMs = 3200
                                }
                            },
                            label = { Text(if (detailedCoachMode) "Step Coach ON" else "Step Coach") },
                            modifier = Modifier.testTag("toggle_step_coach_chip"),
                        )
                        FilterChip(
                            selected = showTargetGuides,
                            onClick = { showTargetGuides = !showTargetGuides },
                            leadingIcon = {
                                Icon(Icons.Rounded.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Guides") },
                            modifier = Modifier.testTag("toggle_target_guides_chip"),
                        )
                        FilterChip(
                            selected = localHapticsEnabled,
                            onClick = { localHapticsEnabled = !localHapticsEnabled },
                            leadingIcon = {
                                Icon(Icons.Rounded.Vibration, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Haptics") },
                            modifier = Modifier.testTag("toggle_haptics_chip"),
                        )
                        FilterChip(
                            selected = localSfxEnabled,
                            onClick = { localSfxEnabled = !localSfxEnabled },
                            leadingIcon = {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("SFX") },
                            modifier = Modifier.testTag("toggle_sfx_chip"),
                        )
                        FilterChip(
                            selected = kiHapEnabled,
                            onClick = { kiHapEnabled = !kiHapEnabled },
                            leadingIcon = {
                                Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Ki-Hap") },
                            modifier = Modifier.testTag("toggle_kihap_chip"),
                        )
                        FilterChip(
                            selected = tempoMs >= 2600 && !detailedCoachMode,
                            onClick = {
                                detailedCoachMode = false
                                tempoMs = 2600
                            },
                            label = { Text("Slow") },
                        )
                        FilterChip(
                            selected = tempoMs == 1800,
                            onClick = {
                                detailedCoachMode = false
                                tempoMs = 1800
                            },
                            label = { Text("Normal") },
                        )
                        FilterChip(
                            selected = tempoMs == 1200,
                            onClick = {
                                detailedCoachMode = false
                                tempoMs = 1200
                            },
                            label = { Text("Fast") },
                        )
                    }

                    // Self-Practice Kick Phase Stepper & Frame Scrubber
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "PRACTICE STEP INSPECTOR",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                    ),
                                    color = KineticCobalt,
                                )
                                if (manualPhaseT != null) {
                                    TextButton(
                                        onClick = {
                                            manualPhaseT = null
                                            isPlaying = true
                                        },
                                    ) {
                                        Text("Resume Live", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                val phaseSteps = listOf(
                                    0.02f to "Guard",
                                    0.18f to "Pivot",
                                    0.35f to "Chamber",
                                    0.52f to "Impact!",
                                    0.72f to "Retract",
                                    0.92f to "Return",
                                )
                                phaseSteps.forEachIndexed { idx, (tVal, label) ->
                                    val active = manualPhaseT != null && kotlin.math.abs((manualPhaseT ?: -1f) - tVal) < 0.08f
                                    FilterChip(
                                        selected = active,
                                        onClick = {
                                            isPlaying = false
                                            showStudioPose = false
                                            manualPhaseT = tVal
                                            audioCoach.speakMovementPhase(
                                                phaseCode = idx,
                                                technique = exercise.animation,
                                                tempoMs = 3200,
                                                enabled = localVoiceEnabled && !isMuted,
                                                detailedMode = true,
                                            )
                                        },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("phase_step_${label.lowercase().replace("!", "")}"),
                                    )
                                }
                            }
                            Slider(
                                value = manualPhaseT ?: 0.52f,
                                onValueChange = { newT ->
                                    isPlaying = false
                                    showStudioPose = false
                                    manualPhaseT = newT
                                },
                                valueRange = 0f..1f,
                                modifier = Modifier.fillMaxWidth().testTag("kick_phase_slider"),
                            )
                        }
                    }

                    // Live Rep Counter, Progress Ring %, Remaining Timer
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(
                                        text = "REPS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "$completedReps / ${exercise.reps}",
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }

                                DayPercentBadge(percent = (exerciseProgress * 100).toInt(), size = 56.dp)

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "REMAINING",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = formatDurationColon(remainingSec),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = CrimsonStrike,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            LinearProgressIndicator(
                                progress = { exerciseProgress },
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(99.dp)),
                                color = KineticCobalt,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Live Calorie Burn & Intensity Meter Strip
                            val intensityColor = when (currentIntensity) {
                                BurnIntensity.PEAK -> CrimsonStrike
                                BurnIntensity.VIGOROUS -> ChampionshipGold
                                BurnIntensity.MODERATE -> KineticCobalt
                                BurnIntensity.RECOVERY -> DojoEmerald
                            }
                            val burnFraction = (burnedKcal / targetSessionKcal).toFloat().coerceIn(0f, 1f)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = intensityColor.copy(alpha = 0.09f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, intensityColor.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                                    .testTag("live_calorie_meter_card"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocalFireDepartment,
                                                contentDescription = "Calories burned",
                                                tint = intensityColor,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Column {
                                                Text(
                                                    text = "${CalorieEstimator.formatLiveKcal(burnedKcal)} kcal burned",
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontFamily = MonoFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = "${"%.1f".format(currentKcalPerMin)} kcal/min · MET ${"%.1f".format(currentMet)} · est. 70kg",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = MonoFontFamily,
                                                        fontSize = 10.sp,
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = intensityColor.copy(alpha = 0.18f),
                                            ) {
                                                Text(
                                                    text = currentIntensity.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        letterSpacing = 0.5.sp,
                                                    ),
                                                    color = intensityColor,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                )
                                            }
                                            Text(
                                                text = "Goal ~${CalorieEstimator.formatWholeKcal(targetSessionKcal)}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = MonoFontFamily,
                                                    fontSize = 10.sp,
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                    ) {
                                        if (burnFraction > 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(burnFraction.coerceAtLeast(0.02f))
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(99.dp))
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            listOf(ChampionshipGold, CrimsonStrike)
                                                        )
                                                    ),
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = { if (currentIndex > 0) currentIndex -= 1 },
                                    enabled = !isSingleTechnique && currentIndex > 0,
                                    modifier = Modifier.testTag("player_prev_button"),
                                ) {
                                    Icon(
                                        Icons.Rounded.SkipPrevious,
                                        contentDescription = "Previous exercise",
                                        modifier = Modifier.size(32.dp),
                                    )
                                }

                                Button(
                                    onClick = {
                                        if (!isPlaying) manualPhaseT = null
                                        isPlaying = !isPlaying
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CrimsonStrike,
                                        contentColor = Color.White,
                                    ),
                                    modifier = Modifier.size(64.dp).testTag("player_play_pause_button"),
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause workout" else "Resume workout",
                                        modifier = Modifier.size(30.dp),
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        accumulatedReps += completedReps.coerceAtLeast(exercise.reps)
                                        advanceToNextOrFinish(countAsRest = !isSingleTechnique)
                                    },
                                    modifier = Modifier.testTag("player_skip_button"),
                                ) {
                                    Icon(
                                        Icons.Rounded.SkipNext,
                                        contentDescription = "Finish move and start rest timer",
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Level | Target | Name + Description & Steps
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = exercise.level.label,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = "Level",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = exercise.target,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = "Target",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = exercise.koreanName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "Name",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = exercise.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Form Checklist",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            exercise.steps.forEachIndexed { idx, step ->
                                Row(modifier = Modifier.padding(vertical = 3.dp)) {
                                    Text(
                                        text = "${idx + 1}. ",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                        ),
                                        color = KineticCobalt,
                                    )
                                    Text(
                                        text = step,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    if (!isSingleTechnique) {
                        OutlinedButton(
                            onClick = {
                                val totalRepsEst = exercises.sumOf { it.reps }
                                accumulatedReps = (accumulatedReps + totalRepsEst / 4).coerceAtLeast(exercise.reps)
                                sessionCompleted = true
                                isResting = false
                                dojoHaptics.triggerRoundComplete(localHapticsEnabled)
                                onSessionFinished(
                                    totalElapsedSec.coerceAtLeast(exercise.durationSec),
                                    accumulatedReps,
                                    exercise.name,
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("complete_day_button"),
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Finish & Unlock Next Day (100%)")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}
