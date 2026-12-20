package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BodyTargetCatalog
import com.example.data.BodyTargetZone
import com.example.data.ExerciseDefinition
import com.example.data.TaekwondoCatalog
import com.example.data.TargetZoneType
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.DojoEmerald
import com.example.ui.theme.DojoNavy
import com.example.ui.theme.DojoNavyDeep
import com.example.ui.theme.DojoSlate
import com.example.ui.theme.KineticCobalt
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay

@Composable
fun BodyTargetMapScreen(
    onBack: () -> Unit,
    onPracticeExercise: (ExerciseDefinition) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    var selectedFilter by remember { mutableStateOf<TargetZoneType?>(null) }
    val filteredZones = remember(selectedFilter) {
        BodyTargetCatalog.filterBy(selectedFilter)
    }

    var selectedZoneId by remember { mutableStateOf<String?>(BodyTargetCatalog.zones.firstOrNull { it.id == "solar_plexus" }?.id) }
    val selectedZone = remember(filteredZones, selectedZoneId) {
        filteredZones.firstOrNull { it.id == selectedZoneId } ?: filteredZones.firstOrNull()
    }

    LaunchedEffect(filteredZones) {
        if (filteredZones.none { it.id == selectedZoneId }) {
            selectedZoneId = filteredZones.firstOrNull()?.id
        }
    }

    // Orbit camera state
    var targetYaw by remember { mutableFloatStateOf(0f) }
    var targetPitch by remember { mutableFloatStateOf(6f) }
    var zoom by remember { mutableFloatStateOf(1.0f) }
    var autoRotate by remember { mutableStateOf(false) }
    var showHoguOverlay by remember { mutableStateOf(true) }
    var useRedHogu by remember { mutableStateOf(false) }

    // Smoothly interpolate when jumping to presets or zones
    val animatedYaw by animateFloatAsState(
        targetValue = targetYaw,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "yaw_anim",
    )
    val animatedPitch by animateFloatAsState(
        targetValue = targetPitch,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "pitch_anim",
    )

    // Slow showcase auto-rotation when enabled
    LaunchedEffect(autoRotate) {
        while (autoRotate) {
            targetYaw += 0.65f
            delay(16L)
        }
    }

    fun shortestAngleTo(from: Float, desiredDeg: Float): Float {
        val delta = ((desiredDeg - from + 540f) % 360f) - 180f
        return from + delta
    }

    fun focusZone(zone: BodyTargetZone) {
        autoRotate = false
        selectedZoneId = zone.id
        targetYaw = shortestAngleTo(targetYaw, zone.idealYawDeg)
        targetPitch = if (zone.y > 0.65f) 2f else if (zone.y < 0f) 16f else 6f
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
                .widthIn(max = 760.dp),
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
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("target_map_back_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                text = "3D Target Map",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "WT scoring zones & vulnerability points",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = { autoRotate = !autoRotate },
                            modifier = Modifier.testTag("target_map_autorotate_toggle"),
                        ) {
                            Icon(
                                Icons.Rounded.AutoMode,
                                contentDescription = if (autoRotate) "Pause auto-rotate" else "Auto-rotate 3D model",
                                tint = if (autoRotate) KineticCobalt else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = {
                                if (!showHoguOverlay) {
                                    showHoguOverlay = true
                                    useRedHogu = false
                                } else if (!useRedHogu) {
                                    useRedHogu = true
                                } else {
                                    showHoguOverlay = false
                                }
                            },
                            modifier = Modifier.testTag("target_map_hogu_toggle"),
                        ) {
                            Icon(
                                Icons.Rounded.Shield,
                                contentDescription = "Cycle Hogu armor overlay",
                                tint = when {
                                    !showHoguOverlay -> MaterialTheme.colorScheme.onSurfaceVariant
                                    useRedHogu -> CrimsonStrike
                                    else -> KineticCobalt
                                },
                            )
                        }
                    }
                }
            }

            // Legend + Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        ZoneFilterChip(
                            label = "All (${BodyTargetCatalog.zones.size})",
                            accent = KineticCobalt,
                            selected = selectedFilter == null,
                            tag = "target_filter_all",
                            onClick = { selectedFilter = null },
                        )
                    }
                    items(TargetZoneType.entries) { type ->
                        val count = BodyTargetCatalog.zones.count { it.type == type }
                        ZoneFilterChip(
                            label = "${type.label} ($count)",
                            accent = zoneAccentColor(type),
                            selected = selectedFilter == type,
                            tag = "target_filter_${type.name.lowercase()}",
                            onClick = { selectedFilter = type },
                        )
                    }
                }
            }

            // Interactive 3D Viewport Arena
            item {
                BodyTargetMap3DCanvas(
                    zones = filteredZones,
                    selectedZoneId = selectedZone?.id,
                    yawDeg = animatedYaw,
                    pitchDeg = animatedPitch,
                    zoom = zoom,
                    showHoguOverlay = showHoguOverlay,
                    useRedHogu = useRedHogu,
                    onDragStart = { autoRotate = false },
                    onOrbitDelta = { dx, dy ->
                        targetYaw += dx
                        targetPitch = (targetPitch + dy).coerceIn(-22f, 38f)
                    },
                    onSelectZone = { zone -> focusZone(zone) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(372.dp),
                )
            }

            // Camera Angle Presets + Zoom Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "Front" to 0f,
                            "Left" to -90f,
                            "Right" to 90f,
                            "Back" to 180f,
                        ).forEach { (label, yaw) ->
                            val norm = (((targetYaw % 360f) + 540f) % 360f - 180f)
                            val delta = kotlin.math.abs((((yaw - norm + 540f) % 360f) - 180f))
                            val isActive = delta < 22f
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isActive) KineticCobalt.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        1.dp,
                                        if (isActive) KineticCobalt else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                        RoundedCornerShape(12.dp),
                                    )
                                    .clickable {
                                        autoRotate = false
                                        targetYaw = shortestAngleTo(targetYaw, yaw)
                                        targetPitch = 6f
                                    }
                                    .testTag("camera_preset_${label.lowercase()}"),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isActive) KineticCobalt else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), CircleShape)
                                .clickable { zoom = (zoom - 0.14f).coerceIn(0.75f, 1.55f) }
                                .testTag("target_map_zoom_out"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Zoom out", modifier = Modifier.size(20.dp))
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), CircleShape)
                                .clickable { zoom = (zoom + 0.14f).coerceIn(0.75f, 1.55f) }
                                .testTag("target_map_zoom_in"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, contentDescription = "Zoom in", modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }

            // Quick-select Target Zone Pills
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filteredZones, key = { it.id }) { zone ->
                        val accent = zoneAccentColor(zone.type)
                        val isSelected = zone.id == selectedZone?.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable { focusZone(zone) }
                                .testTag("zone_pill_${zone.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(accent),
                                )
                                Text(
                                    text = zone.name.substringBefore(" ("),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Selected Zone Detailed Inspector Card
            item {
                selectedZone?.let { zone ->
                    AnimatedContent(targetState = zone, label = "zone_inspector") { current ->
                        TargetZoneInspectorCard(
                            zone = current,
                            onPracticeExercise = onPracticeExercise,
                        )
                    }
                }
            }

            // Compact Scoring Legend
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LegendDot(color = KineticCobalt, label = "WT Scoring")
                        LegendDot(color = ChampionshipGold, label = "Vulnerability")
                        LegendDot(color = CrimsonStrike, label = "Illegal (-1 GJ)")
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ZoneFilterChip(
    label: String,
    accent: Color,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(999.dp))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                shape = RoundedCornerShape(999.dp),
            )
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TargetZoneInspectorCard(
    zone: BodyTargetZone,
    onPracticeExercise: (ExerciseDefinition) -> Unit,
) {
    val accent = zoneAccentColor(zone.type)
    val recommendedExercises = remember(zone.id) {
        zone.recommendedExerciseIds.map { TaekwondoCatalog.exerciseById(it) }.distinctBy { it.id }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = DojoNavy,
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(listOf(accent.copy(alpha = 0.85f), DojoSlate)),
                shape = RoundedCornerShape(24.dp),
            )
            .testTag("zone_inspector_card"),
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(DojoNavy, DojoSlate)))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = accent.copy(alpha = 0.22f),
                        ) {
                            Text(
                                text = zone.type.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.7.sp,
                                    fontSize = 10.sp,
                                ),
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Text(
                            text = zone.angleHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8),
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = zone.name,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                    )
                    Text(
                        text = zone.koreanName,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.18f),
                ) {
                    Text(
                        text = zone.pointsBadge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            // Anatomical & biomechanical insight
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DojoNavyDeep.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (zone.type == TargetZoneType.CAUTION) Icons.Rounded.Warning else Icons.Rounded.GpsFixed,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp).padding(top = 2.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Biomechanical Window",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFCBD5E1),
                        )
                        Text(
                            text = zone.anatomicalNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                        )
                    }
                }
            }

            // Corner coaching cue
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (zone.type == TargetZoneType.CAUTION) CrimsonStrike.copy(alpha = 0.18f) else DojoEmerald.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = if (zone.type == TargetZoneType.CAUTION) "Rule Compliance Warning" else "Corner Tactics Cue",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (zone.type == TargetZoneType.CAUTION) Color(0xFFFDA4AF) else DojoEmerald,
                    )
                    Text(
                        text = zone.tacticalTip,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                    )
                }
            }

            // Recommended Kicks wired directly into the 3D Exercise Player
            if (recommendedExercises.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (zone.type == TargetZoneType.CAUTION) "Train Control & Safe Drills" else "Recommended Techniques",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(recommendedExercises, key = { it.id }) { exercise ->
                            Button(
                                onClick = { onPracticeExercise(exercise) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = if (accent == ChampionshipGold) DojoNavyDeep else Color.White,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("practice_zone_kick_${exercise.id}"),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = exercise.name,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
