package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SlowMotionVideo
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ExerciseCategory
import com.example.data.PoomsaeCatalog
import com.example.data.PoomsaePattern
import com.example.ui.theme.BeltBlack
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.DojoNavy
import com.example.ui.theme.KineticCobalt
import com.example.ui.theme.MonoFontFamily
import com.example.ui.trainer.CameraPreset3D
import com.example.ui.trainer.DojoAudioCoach
import com.example.ui.trainer.DojoHaptics
import com.example.ui.trainer.DojoSfxEngine
import com.example.ui.trainer.Taekwondo3DTrainerView
import com.example.ui.trainer.TechniqueThumbnailCanvas
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PoomsaeScreen(
    onSelectPattern: (PoomsaePattern) -> Unit,
    voiceCoachEnabled: Boolean = true,
    soundCuesEnabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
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

    var selectedBeltFilter by remember { mutableStateOf("all") }
    var activePatternId by remember { mutableStateOf(PoomsaeCatalog.patterns.first().id) }
    val activePattern = remember(activePatternId) { PoomsaeCatalog.patternById(activePatternId) }

    var currentMoveIndex by remember(activePatternId) { mutableIntStateOf(0) }
    val safeMoveIndex = currentMoveIndex.coerceIn(0, activePattern.moves.lastIndex)
    val activeMove = activePattern.moves[safeMoveIndex]

    var isPlaying by remember { mutableStateOf(true) }
    var loopCurrentMove by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableStateOf(PoomsaePlaybackSpeed.NORMAL) }
    var cameraPreset by remember { mutableStateOf(CameraPreset3D.THREE_QUARTER) }
    var showTargetGuides by remember { mutableStateOf(true) }
    var localVoiceEnabled by remember(voiceCoachEnabled) { mutableStateOf(voiceCoachEnabled) }
    var localSfxEnabled by remember(soundCuesEnabled) { mutableStateOf(soundCuesEnabled) }
    var kiHapEnabled by remember(soundCuesEnabled) { mutableStateOf(soundCuesEnabled) }
    var localHapticsEnabled by remember(hapticsEnabled) { mutableStateOf(hapticsEnabled) }
    var manualPhaseT by remember { mutableStateOf<Float?>(null) }
    var scrubPhasePreview by remember { mutableFloatStateOf(0.55f) }
    var moveElapsedMs by remember(activePatternId) { mutableLongStateOf(0L) }

    val beltColor = if (activePattern.beltId == "black") BeltBlack else Color(activePattern.beltColorHex)

    // Continuous pattern demonstration ticker scaled by slow-motion playback speed.
    LaunchedEffect(activePatternId, safeMoveIndex, isPlaying, playbackSpeed, loopCurrentMove) {
        if (!isPlaying) return@LaunchedEffect
        val tickMs = 100L
        while (isPlaying) {
            delay(tickMs)
            val durationMs = playbackSpeed.moveDurationMs.coerceAtLeast(1200L)
            val nextElapsed = moveElapsedMs + tickMs
            if (nextElapsed >= durationMs) {
                moveElapsedMs = 0L
                if (!loopCurrentMove) {
                    currentMoveIndex = if (safeMoveIndex < activePattern.moves.lastIndex) {
                        safeMoveIndex + 1
                    } else {
                        0
                    }
                    break
                }
            } else {
                moveElapsedMs = nextElapsed
            }
        }
    }

    // Speak voice coach cue on each move transition while playing.
    LaunchedEffect(activePatternId, safeMoveIndex, localVoiceEnabled, isPlaying) {
        if (!isPlaying || !localVoiceEnabled) return@LaunchedEffect
        audioCoach.speakCue(
            text = activeMove.voiceInstruction,
            enabled = true,
            speechRate = playbackSpeed.speechRate,
        )
    }

    val visiblePatterns = remember(selectedBeltFilter) {
        if (selectedBeltFilter == "all") PoomsaeCatalog.patterns
        else PoomsaeCatalog.patterns.filter { it.beltId == selectedBeltFilter }
    }

    val moveProgressFraction = (moveElapsedMs.toFloat() / playbackSpeed.moveDurationMs.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        TaegeukBadge(size = 28.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Poomsae Demo Studio",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Continuous 3D pattern demonstrations with slow-motion & frame control.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                            )
                        }
                    }
                }
            }

            // Inline Pattern Video Demonstration Player
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = DojoNavy,
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("poomsae_demo_player"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Player Header Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 28.dp, height = 10.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(activePattern.beltColorHex))
                                        .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(4.dp)),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activePattern.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${activePattern.koreanName} · ${activePattern.beltName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF94A3B8),
                                        maxLines = 1,
                                    )
                                }
                            }
                            TextButton(
                                onClick = { onSelectPattern(activePattern) },
                                colors = ButtonDefaults.textButtonColors(contentColor = ChampionshipGold),
                                modifier = Modifier.testTag("poomsae_open_full_practice"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fullscreen,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Practice")
                            }
                        }

                        // 3D Stage Frame with Demo Overlays
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.12f)
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp)),
                        ) {
                            Taekwondo3DTrainerView(
                                technique = activeMove.animation,
                                side = activeMove.side,
                                beltColor = beltColor,
                                isPlaying = isPlaying && manualPhaseT == null,
                                cycleDurationMs = playbackSpeed.cycleDurationMs,
                                showTargetGuides = showTargetGuides,
                                cameraPreset = cameraPreset,
                                manualPhaseT = manualPhaseT,
                                onTargetImpact = {
                                    dojoHaptics.triggerImpact(
                                        category = ExerciseCategory.KICKS,
                                        enabled = localHapticsEnabled,
                                    )
                                    dojoSfx.triggerTargetImpact(
                                        technique = activeMove.animation,
                                        sfxEnabled = localSfxEnabled,
                                        kiHapEnabled = kiHapEnabled,
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("poomsae_demo_3d_stage"),
                            )

                            // Top-left status pill (Slow-mo indicator)
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    color = if (playbackSpeed.isSlowMotion) ChampionshipGold else DojoNavy.copy(alpha = 0.78f),
                                    shape = RoundedCornerShape(999.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (playbackSpeed.isSlowMotion) {
                                            Icon(
                                                imageVector = Icons.Rounded.SlowMotionVideo,
                                                contentDescription = null,
                                                tint = Color(0xFF0F172A),
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = if (playbackSpeed.isSlowMotion) {
                                                "${playbackSpeed.label} ${playbackSpeed.badgeText}"
                                            } else {
                                                "3D DEMO · ${playbackSpeed.label}"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = MonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                            ),
                                            color = if (playbackSpeed.isSlowMotion) Color(0xFF0F172A) else Color.White,
                                        )
                                    }
                                }
                            }

                            // Top-right move counter pill
                            Surface(
                                color = DojoNavy.copy(alpha = 0.78f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp),
                            ) {
                                Text(
                                    text = "${"%02d".format(safeMoveIndex + 1)}/${"%02d".format(activePattern.moves.size)}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }

                            // Bottom move caption overlay + smooth sub-progress line
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, DojoNavy.copy(alpha = 0.90f)),
                                        )
                                    )
                                    .padding(start = 12.dp, end = 12.dp, top = 22.dp, bottom = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "${activeMove.stance.uppercase()} · ${activeMove.directionLabel.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        letterSpacing = 0.6.sp,
                                    ),
                                    color = ChampionshipGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom,
                                ) {
                                    Text(
                                        text = "${activeMove.stepNumber}. ${activeMove.name}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = activeMove.koreanName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFCBD5E1),
                                        maxLines = 1,
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { if (manualPhaseT != null) scrubPhasePreview else moveProgressFraction },
                                    color = if (playbackSpeed.isSlowMotion) ChampionshipGold else CrimsonStrike,
                                    trackColor = Color.White.copy(alpha = 0.2f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(99.dp)),
                                )
                            }
                        }

                        // Timeline Scrubber with Move Markers
                        PoomsaeTimelineScrubber(
                            currentMoveIndex = safeMoveIndex,
                            moveCount = activePattern.moves.size,
                            moveProgressFraction = moveProgressFraction,
                            playbackSpeed = playbackSpeed,
                            loopCurrentMove = loopCurrentMove,
                            onSeekMove = { targetIdx ->
                                currentMoveIndex = targetIdx
                                moveElapsedMs = 0L
                                manualPhaseT = null
                            },
                            darkSurface = true,
                        )

                        // Frame Scrubber appears when paused for exact slow-mo frame study
                        AnimatedVisibility(visible = !isPlaying) {
                            PoomsaeFrameScrubber(
                                phaseT = manualPhaseT ?: scrubPhasePreview,
                                onScrubPhase = { newPhase ->
                                    scrubPhasePreview = newPhase
                                    manualPhaseT = newPhase
                                },
                                onResumePlay = {
                                    manualPhaseT = null
                                    isPlaying = true
                                },
                                darkSurface = true,
                            )
                        }

                        // Slow-Motion Playback Speed Selector
                        PoomsaeSpeedSelectorRow(
                            selectedSpeed = playbackSpeed,
                            onSelectSpeed = { speed ->
                                playbackSpeed = speed
                                moveElapsedMs = 0L
                            },
                            darkSurface = true,
                        )

                        // Transport Bar: Restart / Prev / Play-Pause / Next / Loop
                        PoomsaeTransportBar(
                            isPlaying = isPlaying,
                            loopCurrentMove = loopCurrentMove,
                            canGoPrev = safeMoveIndex > 0,
                            canGoNext = safeMoveIndex < activePattern.moves.lastIndex,
                            onRestart = {
                                currentMoveIndex = 0
                                moveElapsedMs = 0L
                                manualPhaseT = null
                                isPlaying = true
                            },
                            onPrev = {
                                if (safeMoveIndex > 0) {
                                    currentMoveIndex = safeMoveIndex - 1
                                    moveElapsedMs = 0L
                                    manualPhaseT = null
                                }
                            },
                            onPlayPause = {
                                if (isPlaying) {
                                    isPlaying = false
                                } else {
                                    manualPhaseT = null
                                    isPlaying = true
                                }
                            },
                            onNext = {
                                if (safeMoveIndex < activePattern.moves.lastIndex) {
                                    currentMoveIndex = safeMoveIndex + 1
                                    moveElapsedMs = 0L
                                    manualPhaseT = null
                                }
                            },
                            onToggleLoopMove = {
                                loopCurrentMove = !loopCurrentMove
                                moveElapsedMs = 0L
                            },
                            darkSurface = true,
                        )

                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                        // Current Move Coaching Caption with Practice Athlete Character Avatar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_practice_athlete),
                                contentDescription = "Practice athlete character",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEAF2FA))
                                    .border(1.5.dp, ChampionshipGold, CircleShape),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = activeMove.voiceInstruction,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE2E8F0),
                                )
                                Text(
                                    text = "TIP: ${activeMove.formTip}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF93C5FD),
                                )
                            }
                        }
                    }
                }
            }

            // Camera Angle & Quick Toggle Chips
            item {
                PoomsaeCameraAndToggleRow(
                    cameraPreset = cameraPreset,
                    onSelectCamera = { cameraPreset = it },
                    showTargetGuides = showTargetGuides,
                    onToggleGuides = { showTargetGuides = !showTargetGuides },
                    voiceEnabled = localVoiceEnabled,
                    onToggleVoice = { localVoiceEnabled = !localVoiceEnabled },
                    hapticsEnabled = localHapticsEnabled,
                    onToggleHaptics = { localHapticsEnabled = !localHapticsEnabled },
                    sfxEnabled = localSfxEnabled,
                    onToggleSfx = { localSfxEnabled = !localSfxEnabled },
                    kiHapEnabled = kiHapEnabled,
                    onToggleKiHap = { kiHapEnabled = !kiHapEnabled },
                )
            }

            // Section Title + Color Belt Filter Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Choose a Belt Pattern",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            FilterChip(
                                selected = selectedBeltFilter == "all",
                                onClick = { selectedBeltFilter = "all" },
                                label = { Text("All Belts") },
                                modifier = Modifier.testTag("poomsae_filter_all"),
                            )
                        }
                        items(PoomsaeCatalog.patterns, key = { it.id }) { pattern ->
                            val beltCol = Color(pattern.beltColorHex)
                            FilterChip(
                                selected = selectedBeltFilter == pattern.beltId,
                                onClick = { selectedBeltFilter = pattern.beltId },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 18.dp, height = 8.dp)
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(beltCol)
                                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(99.dp)),
                                    )
                                },
                                label = { Text(pattern.beltName.replace(" Belt", "").replace(" I", "")) },
                                modifier = Modifier.testTag("poomsae_filter_${pattern.beltId}"),
                            )
                        }
                    }
                }
            }

            items(visiblePatterns, key = { it.id }) { pattern ->
                val isCurrentlyLoaded = pattern.id == activePatternId
                PoomsaePatternCard(
                    pattern = pattern,
                    isCurrentlyPlaying = isCurrentlyLoaded,
                    onPlayDemo = {
                        activePatternId = pattern.id
                        currentMoveIndex = 0
                        moveElapsedMs = 0L
                        manualPhaseT = null
                        loopCurrentMove = false
                        isPlaying = true
                        scope.launch { listState.animateScrollToItem(1) }
                    },
                    onPractice = { onSelectPattern(pattern) },
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun PoomsaePatternCard(
    pattern: PoomsaePattern,
    isCurrentlyPlaying: Boolean,
    onPlayDemo: () -> Unit,
    onPractice: () -> Unit,
) {
    val beltColor = Color(pattern.beltColorHex)
    val accentColor = Color(pattern.accentColorHex)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (isCurrentlyPlaying) 4.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .then(
                if (isCurrentlyPlaying) Modifier.border(2.dp, accentColor, RoundedCornerShape(22.dp))
                else Modifier
            )
            .clickable(onClick = onPlayDemo)
            .testTag("poomsae_card_${pattern.id}"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(width = 34.dp, height = 12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(beltColor)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp)),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = pattern.rankLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            color = accentColor,
                        )
                        Text(
                            text = pattern.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Surface(
                    color = if (isCurrentlyPlaying) CrimsonStrike else accentColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = if (isCurrentlyPlaying) "WATCHING" else pattern.koreanName,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isCurrentlyPlaying) Color.White else accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = ChampionshipGold,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = pattern.trigramMeaning,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = pattern.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Mini sequence preview thumbnails
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                pattern.moves.take(4).forEach { move ->
                    TechniqueThumbnailCanvas(
                        technique = move.animation,
                        side = move.side,
                        beltColor = if (pattern.beltId == "black") BeltBlack else beltColor,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.PlayCircleFilled,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${pattern.moves.size} moves · Slow-Mo Demo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = onPractice,
                    modifier = Modifier.testTag("poomsae_practice_btn_${pattern.id}"),
                ) {
                    Text(
                        text = "Practice",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = accentColor,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoomsaePracticeScreen(
    pattern: PoomsaePattern,
    athleteName: String,
    streakDays: Int,
    voiceCoachEnabled: Boolean,
    soundCuesEnabled: Boolean = true,
    hapticsEnabled: Boolean,
    onBack: () -> Unit,
    onCompletePattern: (patternTitle: String, beltId: String, moveCount: Int, durationSec: Int) -> Unit,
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

    var currentMoveIndex by remember { mutableIntStateOf(0) }
    val move = pattern.moves[currentMoveIndex]

    var isPlaying by remember { mutableStateOf(true) }
    var autoAdvance by remember { mutableStateOf(false) }
    var loopCurrentMove by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableStateOf(PoomsaePlaybackSpeed.THREE_QUARTER) }
    var localVoiceEnabled by remember(voiceCoachEnabled) { mutableStateOf(voiceCoachEnabled) }
    var localSfxEnabled by remember(soundCuesEnabled) { mutableStateOf(soundCuesEnabled) }
    var kiHapEnabled by remember(soundCuesEnabled) { mutableStateOf(soundCuesEnabled) }
    var localHapticsEnabled by remember(hapticsEnabled) { mutableStateOf(hapticsEnabled) }
    var showTargetGuides by remember { mutableStateOf(true) }
    var cameraPreset by remember { mutableStateOf(CameraPreset3D.THREE_QUARTER) }
    var manualPhaseT by remember { mutableStateOf<Float?>(null) }
    var scrubPhasePreview by remember { mutableFloatStateOf(0.55f) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var moveElapsedMs by remember { mutableLongStateOf(0L) }
    var completed by remember { mutableStateOf(false) }

    val beltColor = if (pattern.beltId == "black") BeltBlack else Color(pattern.beltColorHex)

    // Speak the full coaching instruction on every single move change
    LaunchedEffect(currentMoveIndex, localVoiceEnabled, completed) {
        if (completed) return@LaunchedEffect
        audioCoach.speakCue(
            text = move.voiceInstruction,
            enabled = localVoiceEnabled,
            speechRate = playbackSpeed.speechRate,
        )
    }

    // Track elapsed time and optional auto-advance scaled by playback speed
    LaunchedEffect(autoAdvance, loopCurrentMove, currentMoveIndex, completed, isPlaying, playbackSpeed) {
        if (completed || !isPlaying) return@LaunchedEffect
        var secAccumMs = 0L
        val tickMs = 200L
        val holdMs = (playbackSpeed.moveDurationMs * 1.4f).toLong().coerceAtLeast(3500L)
        while (!completed && isPlaying) {
            delay(tickMs)
            secAccumMs += tickMs
            if (secAccumMs >= 1000L) {
                elapsedSec += 1
                secAccumMs -= 1000L
            }
            moveElapsedMs = (moveElapsedMs + tickMs).coerceAtMost(holdMs)
            if (autoAdvance && moveElapsedMs >= holdMs) {
                moveElapsedMs = 0L
                if (!loopCurrentMove) {
                    if (currentMoveIndex < pattern.moves.lastIndex) {
                        currentMoveIndex += 1
                    } else {
                        completed = true
                        onCompletePattern(pattern.title, pattern.beltId, pattern.moves.size, elapsedSec.coerceAtLeast(30))
                    }
                    break
                }
            }
        }
    }

    val holdDurationMs = (playbackSpeed.moveDurationMs * 1.4f).toLong().coerceAtLeast(3500L)
    val moveFraction = (moveElapsedMs.toFloat() / holdDurationMs.toFloat()).coerceIn(0f, 1f)

    Column(modifier = modifier.fillMaxSize()) {
        CenterAlignedTopAppBar(
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = pattern.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                    Text(
                        text = "${pattern.beltName} · Move ${currentMoveIndex + 1}/${pattern.moves.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("poomsae_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(
                    onClick = { localVoiceEnabled = !localVoiceEnabled },
                    modifier = Modifier.testTag("poomsae_voice_toggle"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = if (localVoiceEnabled) "Mute voice coach" else "Enable voice coach",
                        tint = if (localVoiceEnabled) CrimsonStrike else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
        )

        if (completed) {
            val summary = ShareableWorkoutSummary(
                title = "${pattern.title} Poomsae",
                beltName = pattern.beltName,
                beltColorHex = pattern.beltColorHex,
                athleteName = athleteName,
                durationSeconds = elapsedSec.coerceAtLeast(30),
                exercisesCompleted = pattern.moves.size,
                repsCompleted = pattern.moves.size,
                streakDays = streakDays,
                subtitle = "${pattern.koreanName} · Form Completed",
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(modifier = Modifier.widthIn(max = 520.dp)) {
                    WorkoutSummaryCard(summary = summary)
                }
                Button(
                    onClick = { shareWorkoutSummary(context, summary) },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonStrike, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp).height(52.dp),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share Poomsae Card")
                }
                OutlinedButton(
                    onClick = {
                        currentMoveIndex = 0
                        moveElapsedMs = 0L
                        completed = false
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp).height(50.dp),
                ) {
                    Text("Practice Form Again")
                }
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp).height(50.dp),
                ) {
                    Text("Back to Poomsae")
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Step number strip
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(pattern.moves, key = { it.stepNumber }) { itemMove ->
                            val idx = itemMove.stepNumber - 1
                            val isSelected = idx == currentMoveIndex
                            Surface(
                                shape = CircleShape,
                                color = when {
                                    isSelected -> CrimsonStrike
                                    idx < currentMoveIndex -> KineticCobalt.copy(alpha = 0.22f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        currentMoveIndex = idx
                                        moveElapsedMs = 0L
                                        manualPhaseT = null
                                    }
                                    .testTag("poomsae_step_${itemMove.stepNumber}"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${itemMove.stepNumber}",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    // 3D Athlete Stage showing exact current Poomsae move
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.08f)
                            .clip(RoundedCornerShape(24.dp)),
                    ) {
                        Taekwondo3DTrainerView(
                            technique = move.animation,
                            side = move.side,
                            beltColor = beltColor,
                            isPlaying = isPlaying && manualPhaseT == null,
                            cycleDurationMs = playbackSpeed.cycleDurationMs,
                            showTargetGuides = showTargetGuides,
                            cameraPreset = cameraPreset,
                            manualPhaseT = manualPhaseT,
                            onTargetImpact = {
                                dojoHaptics.triggerImpact(
                                    category = ExerciseCategory.KICKS,
                                    enabled = localHapticsEnabled,
                                )
                                dojoSfx.triggerTargetImpact(
                                    technique = move.animation,
                                    sfxEnabled = localSfxEnabled,
                                    kiHapEnabled = kiHapEnabled,
                                )
                            },
                            modifier = Modifier.fillMaxSize().testTag("poomsae_3d_stage"),
                        )

                        if (playbackSpeed.isSlowMotion) {
                            Surface(
                                color = ChampionshipGold,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp),
                            ) {
                                Text(
                                    text = "${playbackSpeed.label} ${playbackSpeed.badgeText}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color(0xFF0F172A),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    // Slow-Motion Speed Controls + Timeline Scrubber
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = DojoNavy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PoomsaeTimelineScrubber(
                                currentMoveIndex = currentMoveIndex,
                                moveCount = pattern.moves.size,
                                moveProgressFraction = if (autoAdvance) moveFraction else 0f,
                                playbackSpeed = playbackSpeed,
                                loopCurrentMove = loopCurrentMove,
                                onSeekMove = { idx ->
                                    currentMoveIndex = idx
                                    moveElapsedMs = 0L
                                    manualPhaseT = null
                                },
                                darkSurface = true,
                            )

                            AnimatedVisibility(visible = !isPlaying) {
                                PoomsaeFrameScrubber(
                                    phaseT = manualPhaseT ?: scrubPhasePreview,
                                    onScrubPhase = { newPhase ->
                                        scrubPhasePreview = newPhase
                                        manualPhaseT = newPhase
                                    },
                                    onResumePlay = {
                                        manualPhaseT = null
                                        isPlaying = true
                                    },
                                    darkSurface = true,
                                )
                            }

                            PoomsaeSpeedSelectorRow(
                                selectedSpeed = playbackSpeed,
                                onSelectSpeed = { speed ->
                                    playbackSpeed = speed
                                    moveElapsedMs = 0L
                                },
                                darkSurface = true,
                            )

                            PoomsaeTransportBar(
                                isPlaying = isPlaying,
                                loopCurrentMove = loopCurrentMove,
                                canGoPrev = currentMoveIndex > 0,
                                canGoNext = true,
                                onRestart = {
                                    currentMoveIndex = 0
                                    moveElapsedMs = 0L
                                    manualPhaseT = null
                                    isPlaying = true
                                },
                                onPrev = {
                                    if (currentMoveIndex > 0) {
                                        currentMoveIndex -= 1
                                        moveElapsedMs = 0L
                                        manualPhaseT = null
                                    }
                                },
                                onPlayPause = {
                                    if (isPlaying) {
                                        isPlaying = false
                                    } else {
                                        manualPhaseT = null
                                        isPlaying = true
                                    }
                                },
                                onNext = {
                                    if (currentMoveIndex < pattern.moves.lastIndex) {
                                        currentMoveIndex += 1
                                        moveElapsedMs = 0L
                                        manualPhaseT = null
                                    } else {
                                        completed = true
                                        onCompletePattern(pattern.title, pattern.beltId, pattern.moves.size, elapsedSec.coerceAtLeast(30))
                                    }
                                },
                                onToggleLoopMove = {
                                    loopCurrentMove = !loopCurrentMove
                                    moveElapsedMs = 0L
                                },
                                darkSurface = true,
                            )
                        }
                    }

                    // Auto Flow toggle + Camera + Guides / Voice / Haptics
                    FilterChip(
                        selected = autoAdvance,
                        onClick = { autoAdvance = !autoAdvance },
                        label = { Text(if (autoAdvance) "Auto Flow ON" else "Auto Flow") },
                        modifier = Modifier.testTag("poomsae_autoflow_chip"),
                    )

                    PoomsaeCameraAndToggleRow(
                        cameraPreset = cameraPreset,
                        onSelectCamera = { cameraPreset = it },
                        showTargetGuides = showTargetGuides,
                        onToggleGuides = { showTargetGuides = !showTargetGuides },
                        voiceEnabled = localVoiceEnabled,
                        onToggleVoice = { localVoiceEnabled = !localVoiceEnabled },
                        hapticsEnabled = localHapticsEnabled,
                        onToggleHaptics = { localHapticsEnabled = !localHapticsEnabled },
                        sfxEnabled = localSfxEnabled,
                        onToggleSfx = { localSfxEnabled = !localSfxEnabled },
                        kiHapEnabled = kiHapEnabled,
                        onToggleKiHap = { kiHapEnabled = !kiHapEnabled },
                    )

                    // Move Coach Card
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = DojoNavy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    color = ChampionshipGold.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(999.dp),
                                ) {
                                    Text(
                                        text = "${move.stance.uppercase()} · ${move.directionLabel.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ChampionshipGold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                Text(
                                    text = move.koreanName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF94A3B8),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_practice_athlete),
                                    contentDescription = "Practice athlete character",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEAF2FA))
                                        .border(2.dp, ChampionshipGold, CircleShape),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${move.stepNumber}. ${move.name}",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                    Text(
                                        text = move.voiceInstruction,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFFE2E8F0),
                                    )
                                }
                            }
                            HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                            Text(
                                text = "TIP: ${move.formTip}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF93C5FD),
                            )
                            OutlinedButton(
                                onClick = {
                                    audioCoach.speakCue(
                                        text = move.voiceInstruction,
                                        enabled = true,
                                        speechRate = playbackSpeed.speechRate,
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier.testTag("poomsae_repeat_voice_button"),
                            ) {
                                Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Hear Voice Coach Again")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}
