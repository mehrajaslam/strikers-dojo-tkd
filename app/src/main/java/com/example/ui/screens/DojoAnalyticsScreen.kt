package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdvancedDojoStats
import com.example.data.BeltExamResultDoc
import com.example.data.CategoryMasteryPoint
import com.example.data.DayProgressDoc
import com.example.data.DojoAnalyticsEngine
import com.example.data.DojoBadge
import com.example.data.HeatmapDayCell
import com.example.data.UserProfile
import com.example.data.WeeklyVolumePoint
import com.example.data.WorkoutLogDoc
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.DojoEmerald
import com.example.ui.theme.DojoNavy
import com.example.ui.theme.DojoSlate
import com.example.ui.theme.KineticCobalt
import com.example.ui.theme.MonoFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DojoAnalyticsScreen(
    profile: UserProfile?,
    progressMap: Map<String, DayProgressDoc>,
    workoutLogs: List<WorkoutLogDoc>,
    examResults: Map<String, BeltExamResultDoc>,
    advancedStats: AdvancedDojoStats,
    onBack: () -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val snapshot = remember(profile, progressMap, workoutLogs, examResults, advancedStats) {
        DojoAnalyticsEngine.build(
            profile = profile,
            progressMap = progressMap,
            workoutLogs = workoutLogs,
            examResults = examResults,
            advancedStats = advancedStats,
        )
    }

    var selectedCell by remember { mutableStateOf<HeatmapDayCell?>(snapshot.heatmapCells.lastOrNull()) }
    val dailyGoalMinutes = (profile?.dailyGoalMinutes ?: 30L).toInt().coerceAtLeast(5)
    val goalFraction = (snapshot.todayMinutes.toFloat() / dailyGoalMinutes).coerceIn(0f, 1f)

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("analytics_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                text = "Dojo Analytics Studio",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "Consistency heatmap, skill radar & trophies",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(onClick = onExportPdf, modifier = Modifier.testTag("analytics_export_pdf_button")) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Export PDF report", tint = KineticCobalt)
                    }
                }
            }

            // Hero Daily Goal Ring + Performance Telemetry
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = DojoNavy,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .background(Brush.linearGradient(listOf(DojoNavy, DojoSlate, Color(0xFF0A2A48))))
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(104.dp)) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sw = 10.dp.toPx()
                                drawArc(
                                    color = Color.White.copy(alpha = 0.14f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(sw, cap = StrokeCap.Round),
                                )
                                drawArc(
                                    color = if (goalFraction >= 1f) DojoEmerald else KineticCobalt,
                                    startAngle = -90f,
                                    sweepAngle = 360f * goalFraction,
                                    useCenter = false,
                                    style = Stroke(sw, cap = StrokeCap.Round),
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${(goalFraction * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                    ),
                                    color = Color.White,
                                )
                                Text(
                                    text = "TODAY",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = Color(0xFF94A3B8),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(18.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${snapshot.todayMinutes} / ${dailyGoalMinutes}m Daily Goal",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                MiniTelemetryStat("TOTAL KCAL", "${snapshot.totalCaloriesBurned}", ChampionshipGold)
                                MiniTelemetryStat("30D ACTIVE", "${snapshot.activeDaysLast30}d", DojoEmerald)
                                MiniTelemetryStat("TROPHIES", "${snapshot.unlockedBadgesCount}/${snapshot.badges.size}", KineticCobalt)
                            }
                            Text(
                                text = "${snapshot.totalSessions} logged sessions · ${snapshot.totalReps} total reps · avg ${snapshot.averageSessionMinutes}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFCBD5E1),
                            )
                        }
                    }
                }
            }

            // 12-Week GitHub-Style Consistency Heatmap
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = DojoEmerald, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "12-Week Consistency Heatmap",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                            Text(
                                text = "Tap day",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        // 12 columns × 7 rows
                        val columns = snapshot.heatmapCells.chunked(7)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            columns.forEach { week ->
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    week.forEach { cell ->
                                        val isSelected = selectedCell?.epochDay == cell.epochDay
                                        val cellColor = when (cell.intensityLevel) {
                                            0 -> MaterialTheme.colorScheme.surfaceVariant
                                            1 -> DojoEmerald.copy(alpha = 0.28f)
                                            2 -> DojoEmerald.copy(alpha = 0.52f)
                                            3 -> DojoEmerald.copy(alpha = 0.78f)
                                            else -> DojoEmerald
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(16.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(cellColor)
                                                .then(
                                                    if (isSelected) Modifier.border(1.5.dp, KineticCobalt, RoundedCornerShape(4.dp))
                                                    else Modifier
                                                )
                                                .clickable { selectedCell = cell },
                                        )
                                    }
                                }
                            }
                        }

                        // Selected cell readout + legend
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val cell = selectedCell
                            Text(
                                text = if (cell != null && cell.sessions > 0) {
                                    "${cell.label}: ${cell.sessions} session(s) · ${cell.minutes}m · ${cell.calories} kcal"
                                } else {
                                    "${cell?.label ?: "Today"}: Rest day"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Less", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                listOf(0.1f, 0.3f, 0.55f, 0.8f, 1f).forEachIndexed { idx, a ->
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(if (idx == 0) MaterialTheme.colorScheme.surfaceVariant else DojoEmerald.copy(alpha = a)),
                                    )
                                }
                                Text("More", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // 7-Day Volume & Calorie Burn Chart
            item {
                WeeklyVolumeChartCard(
                    points = snapshot.weeklyVolume,
                    goalMinutes = dailyGoalMinutes,
                )
            }

            // Hexagonal Technique Mastery Radar Chart
            item {
                MasteryRadarCard(points = snapshot.masteryPoints)
            }

            // Trophy Case Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = ChampionshipGold)
                        Text(
                            text = "Dojo Trophy Case",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        text = "${snapshot.unlockedBadgesCount} of ${snapshot.badges.size} unlocked",
                        style = MaterialTheme.typography.labelMedium,
                        color = ChampionshipGold,
                    )
                }
            }

            // 2-Column Achievement Badge Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    snapshot.badges.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { badge ->
                                BadgeCard(badge = badge, modifier = Modifier.weight(1f))
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun MiniTelemetryStat(label: String, value: String, color: Color) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.ExtraBold,
            ),
            color = color,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = Color(0xFF94A3B8),
        )
    }
}

@Composable
private fun WeeklyVolumeChartCard(
    points: List<WeeklyVolumePoint>,
    goalMinutes: Int,
) {
    val maxVal = maxOf(goalMinutes, points.maxOfOrNull { it.minutes } ?: 0, 10)
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AutoGraph, contentDescription = null, tint = KineticCobalt, modifier = Modifier.size(20.dp))
                    Text(
                        text = "7-Day Minutes & Burn",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = CrimsonStrike, modifier = Modifier.size(14.dp))
                    Text(
                        text = "${points.sumOf { it.calories }} kcal / wk",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                        color = CrimsonStrike,
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
            ) {
                val barSlot = size.width / points.size.coerceAtLeast(1)
                val barWidth = barSlot * 0.56f
                val bottomPad = 6.dp.toPx()
                val usableH = size.height - bottomPad * 2

                // Goal dashed reference line
                val goalY = size.height - bottomPad - usableH * (goalMinutes.toFloat() / maxVal)
                drawLine(
                    color = ChampionshipGold.copy(alpha = 0.7f),
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                )

                points.forEachIndexed { idx, pt ->
                    val frac = (pt.minutes.toFloat() / maxVal).coerceIn(0f, 1f)
                    val h = (usableH * frac).coerceAtLeast(if (pt.minutes > 0) 8.dp.toPx() else 3.dp.toPx())
                    val left = idx * barSlot + (barSlot - barWidth) / 2f
                    val top = size.height - bottomPad - h
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            if (pt.isToday) listOf(CrimsonStrike, ChampionshipGold)
                            else if (pt.minutes > 0) listOf(KineticCobalt, Color(0xFF0284C7))
                            else listOf(Color(0xFF475569).copy(alpha = 0.25f), Color(0xFF475569).copy(alpha = 0.25f))
                        ),
                        topLeft = Offset(left, top),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEach { pt ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = if (pt.minutes > 0) "${pt.minutes}m" else "·",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Normal,
                            ),
                            color = if (pt.isToday) CrimsonStrike else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = pt.dayShort,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Normal,
                            ),
                            color = if (pt.isToday) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MasteryRadarCard(points: List<CategoryMasteryPoint>) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Radar, contentDescription = null, tint = CrimsonStrike, modifier = Modifier.size(20.dp))
                Text(
                    text = "Technique Mastery Radar",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
                contentAlignment = Alignment.Center,
            ) {
                val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                Canvas(modifier = Modifier.size(190.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val radius = size.minDimension * 0.44f
                    val sides = points.size.coerceAtLeast(3)

                    // Concentric hexagonal rings
                    listOf(0.33f, 0.66f, 1f).forEach { scale ->
                        val ringPath = Path()
                        for (i in 0 until sides) {
                            val angle = (-90.0 + (360.0 / sides) * i) * (PI / 180.0)
                            val x = cx + cos(angle).toFloat() * radius * scale
                            val y = cy + sin(angle).toFloat() * radius * scale
                            if (i == 0) ringPath.moveTo(x, y) else ringPath.lineTo(x, y)
                        }
                        ringPath.close()
                        drawPath(ringPath, color = gridColor, style = Stroke(1.dp.toPx()))
                    }

                    // Axes spokes
                    for (i in 0 until sides) {
                        val angle = (-90.0 + (360.0 / sides) * i) * (PI / 180.0)
                        drawLine(
                            color = gridColor,
                            start = Offset(cx, cy),
                            end = Offset(cx + cos(angle).toFloat() * radius, cy + sin(angle).toFloat() * radius),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }

                    // Filled skill polygon
                    val dataPath = Path()
                    val dots = mutableListOf<Offset>()
                    points.forEachIndexed { i, pt ->
                        val angle = (-90.0 + (360.0 / sides) * i) * (PI / 180.0)
                        val r = radius * pt.scoreFraction.coerceIn(0.1f, 1f)
                        val pos = Offset(cx + cos(angle).toFloat() * r, cy + sin(angle).toFloat() * r)
                        dots.add(pos)
                        if (i == 0) dataPath.moveTo(pos.x, pos.y) else dataPath.lineTo(pos.x, pos.y)
                    }
                    dataPath.close()
                    drawPath(
                        dataPath,
                        brush = Brush.radialGradient(listOf(CrimsonStrike.copy(alpha = 0.45f), KineticCobalt.copy(alpha = 0.25f))),
                    )
                    drawPath(dataPath, color = KineticCobalt, style = Stroke(2.5.dp.toPx()))
                    dots.forEach { pt ->
                        drawCircle(color = CrimsonStrike, radius = 4.5.dp.toPx(), center = pt)
                    }
                }
            }

            // Compact 3×2 Legend Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                points.chunked(3).forEach { rowItems ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowItems.forEach { pt ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier.weight(1f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = pt.category.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = pt.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = KineticCobalt,
                                    )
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
private fun BadgeCard(badge: DojoBadge, modifier: Modifier = Modifier) {
    val accent = Color(badge.accentHex)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (badge.unlocked) 2.dp else 0.dp,
        modifier = modifier.border(
            width = if (badge.unlocked) 1.5.dp else 1.dp,
            color = if (badge.unlocked) accent.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            shape = RoundedCornerShape(18.dp),
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (badge.unlocked) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (badge.unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (badge.unlocked) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Text(
                    text = badge.progressLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (badge.unlocked) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = badge.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = badge.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                textAlign = TextAlign.Start,
            )
            LinearProgressIndicator(
                progress = { badge.progressFraction },
                color = if (badge.unlocked) accent else KineticCobalt,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
            )
        }
    }
}
