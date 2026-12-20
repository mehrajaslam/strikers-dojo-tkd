package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.KineticCobalt
import com.example.ui.theme.MonoFontFamily
import com.example.ui.trainer.CameraPreset3D
import kotlin.math.roundToInt

enum class PoomsaePlaybackSpeed(
    val multiplier: Float,
    val label: String,
    val tagSuffix: String,
    val badgeText: String,
) {
    QUARTER(0.25f, "0.25x", "025x", "ULTRA SLOW"),
    HALF(0.5f, "0.5x", "05x", "SLOW-MO"),
    THREE_QUARTER(0.75f, "0.75x", "075x", "CONTROLLED"),
    NORMAL(1.0f, "1.0x", "10x", "NORMAL"),
    FAST(1.25f, "1.25x", "125x", "BRISK"),
    ;

    val cycleDurationMs: Int
        get() = (BASE_CYCLE_MS / multiplier).roundToInt().coerceIn(600, 8000)

    val moveDurationMs: Long
        get() = (BASE_MOVE_HOLD_MS / multiplier).toLong()

    val speechRate: Float
        get() = (0.96f * (0.85f + 0.15f * multiplier)).coerceIn(0.8f, 1.15f)

    val isSlowMotion: Boolean
        get() = multiplier < 1.0f

    companion object {
        const val BASE_CYCLE_MS = 1800f
        const val BASE_MOVE_HOLD_MS = 4200f
    }
}

fun formatMinuteSecond(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val m = safe / 60
    val s = safe % 60
    return "%02d:%02d".format(m, s)
}

@Composable
fun PoomsaeSpeedSelectorRow(
    selectedSpeed: PoomsaePlaybackSpeed,
    onSelectSpeed: (PoomsaePlaybackSpeed) -> Unit,
    darkSurface: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val labelColor = if (darkSurface) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant
    val unselectedBg = if (darkSurface) Color.White.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant
    val unselectedText = if (darkSurface) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onSurface
    val unselectedBorder = if (darkSurface) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.SlowMotionVideo,
                    contentDescription = null,
                    tint = if (selectedSpeed.isSlowMotion) ChampionshipGold else KineticCobalt,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "PLAYBACK SPEED",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = labelColor,
                )
            }
            Text(
                text = "${selectedSpeed.badgeText} · ${selectedSpeed.label}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = if (selectedSpeed.isSlowMotion) ChampionshipGold else KineticCobalt,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PoomsaePlaybackSpeed.entries.forEach { speed ->
                val isSelected = speed == selectedSpeed
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectSpeed(speed) }
                        .testTag("poomsae_speed_${speed.tagSuffix}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) {
                                    if (speed.isSlowMotion) ChampionshipGold else CrimsonStrike
                                } else {
                                    unselectedBg
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) Color.Transparent else unselectedBorder,
                                shape = RoundedCornerShape(10.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = speed.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            ),
                            color = if (isSelected) {
                                if (speed.isSlowMotion) Color(0xFF0F172A) else Color.White
                            } else {
                                unselectedText
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PoomsaeTimelineScrubber(
    currentMoveIndex: Int,
    moveCount: Int,
    moveProgressFraction: Float,
    playbackSpeed: PoomsaePlaybackSpeed,
    loopCurrentMove: Boolean,
    onSeekMove: (Int) -> Unit,
    darkSurface: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val safeCount = moveCount.coerceAtLeast(1)
    val clampedIndex = currentMoveIndex.coerceIn(0, safeCount - 1)
    val perMoveSec = playbackSpeed.moveDurationMs / 1000f
    val elapsedSec = ((clampedIndex + moveProgressFraction.coerceIn(0f, 1f)) * perMoveSec).roundToInt()
    val totalSec = (safeCount * perMoveSec).roundToInt()

    val primaryText = if (darkSurface) Color.White else MaterialTheme.colorScheme.onSurface
    val mutedText = if (darkSurface) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${formatMinuteSecond(elapsedSec)} / ${formatMinuteSecond(totalSec)}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = primaryText,
            )
            Surface(
                color = if (loopCurrentMove) ChampionshipGold.copy(alpha = 0.2f) else CrimsonStrike.copy(alpha = 0.2f),
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(
                    text = if (loopCurrentMove) {
                        "LOOPING MOVE ${clampedIndex + 1}"
                    } else {
                        "MOVE ${clampedIndex + 1} OF $safeCount"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp,
                    ),
                    color = if (loopCurrentMove) ChampionshipGold else Color(0xFFFDA4AF),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }

        Slider(
            value = clampedIndex.toFloat(),
            onValueChange = { raw -> onSeekMove(raw.roundToInt().coerceIn(0, safeCount - 1)) },
            valueRange = 0f..(safeCount - 1).coerceAtLeast(1).toFloat(),
            steps = (safeCount - 2).coerceAtLeast(0),
            colors = SliderDefaults.colors(
                thumbColor = CrimsonStrike,
                activeTrackColor = CrimsonStrike,
                inactiveTrackColor = if (darkSurface) Color.White.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                activeTickColor = Color.White.copy(alpha = 0.7f),
                inactiveTickColor = if (darkSurface) Color.White.copy(alpha = 0.35f) else mutedText.copy(alpha = 0.4f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("poomsae_timeline_scrubber"),
        )

        // Move index markers under the track
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            for (idx in 0 until safeCount) {
                val isCurrent = idx == clampedIndex
                val isPast = idx < clampedIndex
                Box(
                    modifier = Modifier
                        .size(if (isCurrent) 8.dp else 5.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isCurrent -> ChampionshipGold
                                isPast -> CrimsonStrike
                                darkSurface -> Color.White.copy(alpha = 0.25f)
                                else -> mutedText.copy(alpha = 0.35f)
                            }
                        ),
                )
            }
        }
    }
}

@Composable
fun PoomsaeFrameScrubber(
    phaseT: Float,
    onScrubPhase: (Float) -> Unit,
    onResumePlay: () -> Unit,
    darkSurface: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val label = when {
        phaseT < 0.18f -> "Guard"
        phaseT < 0.34f -> "Pivot"
        phaseT < 0.50f -> "Chamber"
        phaseT < 0.68f -> "Impact"
        phaseT < 0.86f -> "Retract"
        else -> "Return"
    }
    val textColor = if (darkSurface) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (darkSurface) Color.White.copy(alpha = 0.06f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "FRAME INSPECT · ${label.uppercase()} (${(phaseT * 100).roundToInt()}%)",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = ChampionshipGold,
            )
            Text(
                text = "Tap Play to resume",
                style = MaterialTheme.typography.labelSmall,
                color = textColor,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onResumePlay)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }
        Slider(
            value = phaseT.coerceIn(0f, 1f),
            onValueChange = onScrubPhase,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = ChampionshipGold,
                activeTrackColor = ChampionshipGold,
                inactiveTrackColor = if (darkSurface) Color.White.copy(alpha = 0.18f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("poomsae_frame_scrubber"),
        )
    }
}

@Composable
fun PoomsaeTransportBar(
    isPlaying: Boolean,
    loopCurrentMove: Boolean,
    canGoPrev: Boolean,
    canGoNext: Boolean,
    onRestart: () -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onToggleLoopMove: () -> Unit,
    darkSurface: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val iconColor = if (darkSurface) Color.White else MaterialTheme.colorScheme.onSurface
    val disabledColor = if (darkSurface) Color.White.copy(alpha = 0.3f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onRestart,
            modifier = Modifier.testTag("poomsae_restart"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Replay,
                contentDescription = "Restart pattern",
                tint = iconColor,
                modifier = Modifier.size(24.dp),
            )
        }

        IconButton(
            onClick = onPrev,
            enabled = canGoPrev,
            modifier = Modifier.testTag("poomsae_prev_move"),
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "Previous move",
                tint = if (canGoPrev) iconColor else disabledColor,
                modifier = Modifier.size(32.dp),
            )
        }

        Button(
            onClick = onPlayPause,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = CrimsonStrike,
                contentColor = Color.White,
            ),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
            modifier = Modifier
                .size(58.dp)
                .testTag("poomsae_play_pause"),
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause demonstration" else "Play demonstration",
                modifier = Modifier.size(30.dp),
            )
        }

        IconButton(
            onClick = onNext,
            enabled = canGoNext,
            modifier = Modifier.testTag("poomsae_next_move"),
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Next move",
                tint = if (canGoNext) iconColor else disabledColor,
                modifier = Modifier.size(32.dp),
            )
        }

        IconButton(
            onClick = onToggleLoopMove,
            modifier = Modifier.testTag("poomsae_loop_toggle"),
        ) {
            Icon(
                imageVector = if (loopCurrentMove) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                contentDescription = if (loopCurrentMove) "Looping single move" else "Looping full pattern",
                tint = if (loopCurrentMove) ChampionshipGold else iconColor.copy(alpha = 0.78f),
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
fun PoomsaeCameraAndToggleRow(
    cameraPreset: CameraPreset3D,
    onSelectCamera: (CameraPreset3D) -> Unit,
    showTargetGuides: Boolean,
    onToggleGuides: () -> Unit,
    voiceEnabled: Boolean,
    onToggleVoice: () -> Unit,
    hapticsEnabled: Boolean,
    onToggleHaptics: () -> Unit,
    sfxEnabled: Boolean = true,
    onToggleSfx: () -> Unit = {},
    kiHapEnabled: Boolean = true,
    onToggleKiHap: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Videocam,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            CameraPreset3D.entries.forEach { preset ->
                FilterChip(
                    selected = cameraPreset == preset,
                    onClick = { onSelectCamera(preset) },
                    label = { Text(preset.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = KineticCobalt.copy(alpha = 0.18f),
                    ),
                    modifier = Modifier.testTag("poomsae_cam_${preset.jsKey.lowercase()}"),
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = sfxEnabled,
                onClick = onToggleSfx,
                leadingIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("SFX") },
                modifier = Modifier.testTag("poomsae_sfx_chip"),
            )
            FilterChip(
                selected = kiHapEnabled,
                onClick = onToggleKiHap,
                leadingIcon = { Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Ki-Hap") },
                modifier = Modifier.testTag("poomsae_kihap_chip"),
            )
            FilterChip(
                selected = showTargetGuides,
                onClick = onToggleGuides,
                leadingIcon = { Icon(Icons.Rounded.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Guides") },
                modifier = Modifier.testTag("poomsae_guides_chip"),
            )
            FilterChip(
                selected = voiceEnabled,
                onClick = onToggleVoice,
                leadingIcon = { Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Voice") },
                modifier = Modifier.testTag("poomsae_voice_chip"),
            )
            FilterChip(
                selected = hapticsEnabled,
                onClick = onToggleHaptics,
                leadingIcon = { Icon(Icons.Rounded.Vibration, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Haptics") },
                modifier = Modifier.testTag("poomsae_haptics_chip"),
            )
        }
    }
}
