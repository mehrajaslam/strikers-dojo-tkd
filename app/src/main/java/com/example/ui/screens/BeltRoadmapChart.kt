package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BeltRankStatus
import com.example.data.BeltRoadmapNode
import com.example.data.BeltRoadmapSummary
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.DojoEmerald
import com.example.ui.theme.DojoNavy
import com.example.ui.theme.DojoSlate
import com.example.ui.theme.KineticCobalt
import com.example.ui.theme.MonoFontFamily

enum class RoadmapChartMode {
    CURVE,
    BARS,
}

@Composable
fun BeltRoadmapChartCard(
    summary: BeltRoadmapSummary,
    selectedBeltId: String,
    onSelectBelt: (String) -> Unit,
    onOpenFullRoadmap: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var chartMode by remember { mutableStateOf(RoadmapChartMode.CURVE) }
    var animateTrigger by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateTrigger = true }

    val chartProgress by animateFloatAsState(
        targetValue = if (animateTrigger) 1f else 0f,
        animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing),
        label = "roadmapChartReveal",
    )

    val selectedIndex = summary.nodes.indexOfFirst { it.belt.id == selectedBeltId }
        .takeIf { it >= 0 } ?: summary.activeNodeIndex
    val selectedNode = summary.nodes.getOrNull(selectedIndex) ?: return

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = DojoNavy,
        tonalElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        KineticCobalt.copy(alpha = 0.55f),
                        ChampionshipGold.copy(alpha = 0.35f),
                        CrimsonStrike.copy(alpha = 0.5f),
                    )
                ),
                shape = RoundedCornerShape(24.dp),
            )
            .testTag("belt_roadmap_chart_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0A1426),
                            DojoSlate,
                            Color(0xFF0B172B),
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top Header: Overall Donut + Title + Chart Mode Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    JourneyMiniDonut(
                        percent = summary.overallJourneyPercent,
                        animatedFraction = chartProgress,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "BELT PROGRESSION GRAPH",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 0.9.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = KineticCobalt,
                        )
                        Text(
                            text = "${summary.masteredCount}/6 Ranks Mastered",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        Text(
                            text = "${summary.totalDaysCompleted}/${summary.totalDaysAllBelts} days · ${summary.examsPassedCount}/6 exams",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = Color(0xFF94A3B8),
                        )
                    }
                }

                // Segmented Chart Mode Switch (48.dp touch target height)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x66060C18))
                        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(14.dp)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChartModeButton(
                        selected = chartMode == RoadmapChartMode.CURVE,
                        icon = Icons.Rounded.ShowChart,
                        contentDescription = "Curve graph view",
                        testTag = "roadmap_mode_curve",
                        onClick = { chartMode = RoadmapChartMode.CURVE },
                    )
                    ChartModeButton(
                        selected = chartMode == RoadmapChartMode.BARS,
                        icon = Icons.Rounded.BarChart,
                        contentDescription = "Bar chart view",
                        testTag = "roadmap_mode_bars",
                        onClick = { chartMode = RoadmapChartMode.BARS },
                    )
                }
            }

            // Dynamic Selected Rank Callout Strip
            val accent = Color(selectedNode.belt.accentColorHex)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x55060C18))
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 22.dp, height = 9.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(Color(selectedNode.belt.beltColorHex))
                            .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(99.dp)),
                    )
                    Column {
                        Text(
                            text = "${selectedNode.belt.name} · ${selectedNode.belt.rankLabel}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                        )
                        Text(
                            text = "Days ${selectedNode.completedDays}/${selectedNode.totalDays} · Form ${if (selectedNode.poomsaePracticed) "Done" else "Pending"} · Exam ${selectedNode.examBestScore?.let { "$it%" } ?: "Open"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFCBD5E1),
                            maxLines = 1,
                        )
                    }
                }
                Text(
                    text = "${selectedNode.overallPercent}%",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (selectedNode.overallPercent >= 100) DojoEmerald else accent,
                )
            }

            // Interactive Canvas Chart Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(212.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x44060C18))
                    .padding(top = 8.dp, bottom = 6.dp, start = 4.dp, end = 8.dp),
            ) {
                if (chartMode == RoadmapChartMode.CURVE) {
                    BeltSplineAreaChart(
                        nodes = summary.nodes,
                        selectedIndex = selectedIndex,
                        reveal = chartProgress,
                        onSelectIndex = { idx ->
                            summary.nodes.getOrNull(idx)?.let { onSelectBelt(it.belt.id) }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    BeltVerticalBarChart(
                        nodes = summary.nodes,
                        selectedIndex = selectedIndex,
                        reveal = chartProgress,
                        onSelectIndex = { idx ->
                            summary.nodes.getOrNull(idx)?.let { onSelectBelt(it.belt.id) }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Interactive Belt Swatch Selector Chips (guaranteed 48.dp touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                summary.nodes.forEachIndexed { index, node ->
                    val isSelected = index == selectedIndex
                    val chipColor by animateColorAsState(
                        targetValue = if (isSelected) Color(node.belt.accentColorHex).copy(alpha = 0.24f) else Color(0x33FFFFFF).copy(alpha = 0.05f),
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "beltChipBg",
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (isSelected) Color(node.belt.accentColorHex) else Color(0x22FFFFFF),
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "beltChipBorder",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(chipColor)
                            .border(if (isSelected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
                            .clickable { onSelectBelt(node.belt.id) }
                            .testTag("roadmap_chip_${node.belt.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 18.dp, height = 6.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(Color(node.belt.beltColorHex))
                                    .border(
                                        width = 0.75.dp,
                                        color = if (node.status == BeltRankStatus.MASTERED) DojoEmerald else Color.White.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(99.dp),
                                    ),
                            )
                            Text(
                                text = node.shortCode,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 10.sp,
                                ),
                                color = if (isSelected) Color.White else Color(0xFF94A3B8),
                            )
                        }
                    }
                }
            }

            // Legend + optional "Full Roadmap" CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LegendDot(color = KineticCobalt, label = "60% Days")
                    LegendDot(color = ChampionshipGold, label = "25% Exam")
                    LegendDot(color = DojoEmerald, label = "15% Form")
                }

                if (onOpenFullRoadmap != null) {
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenFullRoadmap)
                            .padding(horizontal = 8.dp)
                            .testTag("open_full_roadmap_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Full Roadmap",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = KineticCobalt,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Open full belt progression roadmap",
                                tint = KineticCobalt,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartModeButton(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(if (selected) KineticCobalt.copy(alpha = 0.28f) else Color.Transparent)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) Color.White else Color(0xFF94A3B8),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun JourneyMiniDonut(
    percent: Int,
    animatedFraction: Float,
) {
    val sweepFraction = ((percent / 100f) * animatedFraction).coerceIn(0f, 1f)
    Box(
        modifier = Modifier.size(54.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 5.5.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = Color(0x28FFFFFF),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            if (sweepFraction > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(KineticCobalt, ChampionshipGold, CrimsonStrike, KineticCobalt)
                    ),
                    startAngle = -90f,
                    sweepAngle = (sweepFraction * 360f).coerceAtLeast(10f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        Text(
            text = "$percent%",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
            ),
            color = Color.White,
        )
    }
}

@Composable
private fun BeltSplineAreaChart(
    nodes: List<BeltRoadmapNode>,
    selectedIndex: Int,
    reveal: Float,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val axisStyle = remember {
        TextStyle(
            color = Color(0xFF64748B),
            fontSize = 10.sp,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Medium,
        )
    }
    val labelStyle = remember {
        TextStyle(
            color = Color(0xFFCBD5E1),
            fontSize = 10.sp,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
        )
    }
    val tooltipStyle = remember {
        TextStyle(
            color = Color.White,
            fontSize = 10.sp,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
        )
    }

    Canvas(
        modifier = modifier.pointerInput(nodes.size) {
            detectTapGestures { tapOffset ->
                if (nodes.isEmpty()) return@detectTapGestures
                val leftPad = 34.dp.toPx()
                val rightPad = 14.dp.toPx()
                val usableW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val relX = (tapOffset.x - leftPad).coerceIn(0f, usableW)
                val step = if (nodes.size > 1) usableW / (nodes.size - 1) else usableW
                val nearest = (relX / step).let { kotlin.math.round(it).toInt() }
                    .coerceIn(0, nodes.lastIndex)
                onSelectIndex(nearest)
            }
        }
    ) {
        if (nodes.isEmpty()) return@Canvas
        val leftPad = 34.dp.toPx()
        val rightPad = 16.dp.toPx()
        val topPad = 24.dp.toPx()
        val bottomPad = 26.dp.toPx()
        val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
        val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
        val baseY = topPad + plotH

        // Horizontal dashed gridlines & Y axis labels
        val gridDash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
        listOf(0, 25, 50, 75, 100).forEach { tick ->
            val y = baseY - (tick / 100f) * plotH
            drawLine(
                color = if (tick == 75) ChampionshipGold.copy(alpha = 0.35f) else Color(0x1DFFFFFF),
                start = Offset(leftPad, y),
                end = Offset(leftPad + plotW, y),
                strokeWidth = if (tick == 75) 1.4.dp.toPx() else 1.dp.toPx(),
                pathEffect = gridDash,
            )
            val measured = textMeasurer.measure("$tick%", axisStyle)
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(
                    x = (leftPad - measured.size.width - 6.dp.toPx()).coerceAtLeast(0f),
                    y = y - measured.size.height / 2f,
                ),
            )
        }

        // Subtle mastery benchmark diagonal ramp (where rank milestones build toward 100%)
        val targetPath = Path()
        nodes.forEachIndexed { idx, _ ->
            val x = if (nodes.size > 1) leftPad + (idx.toFloat() / (nodes.size - 1)) * plotW else leftPad + plotW / 2f
            val targetPct = 100f
            val y = baseY - (targetPct / 100f) * plotH
            if (idx == 0) targetPath.moveTo(x, y) else targetPath.lineTo(x, y)
        }
        drawPath(
            path = targetPath,
            color = Color(0x28FFFFFF),
            style = Stroke(width = 1.dp.toPx(), pathEffect = gridDash),
        )

        // Compute actual animated points
        val points = nodes.mapIndexed { idx, node ->
            val x = if (nodes.size > 1) leftPad + (idx.toFloat() / (nodes.size - 1)) * plotW else leftPad + plotW / 2f
            val yPct = (node.overallPercent * reveal).coerceIn(0f, 100f)
            val y = baseY - (yPct / 100f) * plotH
            Offset(x, y)
        }

        // Build smooth cubic bezier line & area fill
        val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val midX = (p0.x + p1.x) / 2f
                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, baseY)
            lineTo(points.first().x, baseY)
            close()
        }

        val beltGradient = Brush.horizontalGradient(
            nodes.map { Color(it.belt.accentColorHex) },
            startX = leftPad,
            endX = leftPad + plotW,
        )

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(
                    KineticCobalt.copy(alpha = 0.36f),
                    ChampionshipGold.copy(alpha = 0.14f),
                    Color.Transparent,
                ),
                startY = topPad,
                endY = baseY,
            ),
        )
        // Soft under-glow stroke
        drawPath(
            path = linePath,
            brush = beltGradient,
            alpha = 0.30f,
            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
        )
        // Crisp foreground curve
        drawPath(
            path = linePath,
            brush = beltGradient,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )

        // Vertical drop line on selected point
        val selPoint = points[selectedIndex]
        val selNode = nodes[selectedIndex]
        val selAccent = Color(selNode.belt.accentColorHex)
        drawLine(
            color = selAccent.copy(alpha = 0.55f),
            start = Offset(selPoint.x, selPoint.y),
            end = Offset(selPoint.x, baseY),
            strokeWidth = 1.4.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f),
        )

        // Nodes + X-axis short labels
        points.forEachIndexed { idx, pt ->
            val node = nodes[idx]
            val accent = Color(node.belt.accentColorHex)
            val beltColor = Color(node.belt.beltColorHex)
            val isSel = idx == selectedIndex

            if (isSel || node.isActiveBelt) {
                drawCircle(
                    color = accent.copy(alpha = if (isSel) 0.30f else 0.18f),
                    radius = if (isSel) 15.dp.toPx() else 11.dp.toPx(),
                    center = pt,
                )
            }
            drawCircle(
                color = beltColor,
                radius = if (isSel) 7.5.dp.toPx() else 5.5.dp.toPx(),
                center = pt,
            )
            drawCircle(
                color = if (node.status == BeltRankStatus.MASTERED) DojoEmerald else if (isSel) Color.White else accent,
                radius = if (isSel) 7.5.dp.toPx() else 5.5.dp.toPx(),
                center = pt,
                style = Stroke(width = if (isSel) 2.5.dp.toPx() else 2.dp.toPx()),
            )

            // X-axis rank short code
            val xLabel = textMeasurer.measure(
                text = node.shortCode,
                style = if (isSel) labelStyle.copy(color = Color.White) else labelStyle.copy(color = Color(0xFF94A3B8)),
            )
            drawText(
                textLayoutResult = xLabel,
                topLeft = Offset(
                    x = pt.x - xLabel.size.width / 2f,
                    y = baseY + 8.dp.toPx(),
                ),
            )
        }

        // Floating tooltip badge above selected point
        val tipText = textMeasurer.measure("${selNode.overallPercent}%", tooltipStyle)
        val padH = 7.dp.toPx()
        val padV = 3.dp.toPx()
        val tipW = tipText.size.width + padH * 2f
        val tipH = tipText.size.height + padV * 2f
        val tipX = (selPoint.x - tipW / 2f).coerceIn(leftPad, (leftPad + plotW - tipW).coerceAtLeast(leftPad))
        val tipY = (selPoint.y - tipH - 12.dp.toPx()).coerceAtLeast(2.dp.toPx())
        drawRoundRect(
            color = selAccent,
            topLeft = Offset(tipX, tipY),
            size = Size(tipW, tipH),
            cornerRadius = CornerRadius(99f, 99f),
        )
        drawText(
            textLayoutResult = tipText,
            topLeft = Offset(tipX + padH, tipY + padV),
        )
    }
}

@Composable
private fun BeltVerticalBarChart(
    nodes: List<BeltRoadmapNode>,
    selectedIndex: Int,
    reveal: Float,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val axisStyle = remember {
        TextStyle(
            color = Color(0xFF64748B),
            fontSize = 10.sp,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Medium,
        )
    }
    val pctStyle = remember {
        TextStyle(
            color = Color.White,
            fontSize = 10.sp,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
        )
    }

    Canvas(
        modifier = modifier.pointerInput(nodes.size) {
            detectTapGestures { tapOffset ->
                if (nodes.isEmpty()) return@detectTapGestures
                val leftPad = 34.dp.toPx()
                val rightPad = 12.dp.toPx()
                val usableW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val slotW = usableW / nodes.size
                val idx = ((tapOffset.x - leftPad) / slotW).toInt().coerceIn(0, nodes.lastIndex)
                onSelectIndex(idx)
            }
        }
    ) {
        if (nodes.isEmpty()) return@Canvas
        val leftPad = 34.dp.toPx()
        val rightPad = 12.dp.toPx()
        val topPad = 24.dp.toPx()
        val bottomPad = 26.dp.toPx()
        val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
        val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
        val baseY = topPad + plotH
        val gridDash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

        listOf(0, 25, 50, 75, 100).forEach { tick ->
            val y = baseY - (tick / 100f) * plotH
            drawLine(
                color = if (tick == 75) ChampionshipGold.copy(alpha = 0.4f) else Color(0x1DFFFFFF),
                start = Offset(leftPad, y),
                end = Offset(leftPad + plotW, y),
                strokeWidth = if (tick == 75) 1.4.dp.toPx() else 1.dp.toPx(),
                pathEffect = gridDash,
            )
            val measured = textMeasurer.measure("$tick%", axisStyle)
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(
                    x = (leftPad - measured.size.width - 6.dp.toPx()).coerceAtLeast(0f),
                    y = y - measured.size.height / 2f,
                ),
            )
        }

        val slotW = plotW / nodes.size
        val barW = (slotW * 0.56f).coerceIn(14.dp.toPx(), 38.dp.toPx())
        val radius = CornerRadius(10.dp.toPx(), 10.dp.toPx())

        nodes.forEachIndexed { idx, node ->
            val centerX = leftPad + slotW * idx + slotW / 2f
            val x = centerX - barW / 2f
            val isSel = idx == selectedIndex
            val accent = Color(node.belt.accentColorHex)

            // Background pill track
            drawRoundRect(
                color = if (isSel) Color(0x28FFFFFF) else Color(0x14FFFFFF),
                topLeft = Offset(x, topPad),
                size = Size(barW, plotH),
                cornerRadius = radius,
            )

            // Animated fill bar
            val pct = (node.overallPercent * reveal).coerceIn(0f, 100f)
            val fillH = ((pct / 100f) * plotH).coerceAtLeast(if (node.overallPercent > 0) 6.dp.toPx() else 0f)
            if (fillH > 0f) {
                val fillTop = baseY - fillH
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            accent,
                            accent.copy(alpha = 0.45f),
                        ),
                        startY = fillTop,
                        endY = baseY,
                    ),
                    topLeft = Offset(x, fillTop),
                    size = Size(barW, fillH),
                    cornerRadius = radius,
                )
            }

            if (isSel) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.9f),
                    topLeft = Offset(x, topPad),
                    size = Size(barW, plotH),
                    cornerRadius = radius,
                    style = Stroke(width = 1.6.dp.toPx()),
                )
            }

            // Percentage text above bar
            val pctLabel = textMeasurer.measure(
                text = "${node.overallPercent}%",
                style = if (isSel) pctStyle.copy(color = Color.White) else pctStyle.copy(color = Color(0xFFCBD5E1)),
            )
            val labelY = (baseY - fillH - pctLabel.size.height - 4.dp.toPx()).coerceAtLeast(2.dp.toPx())
            drawText(
                textLayoutResult = pctLabel,
                topLeft = Offset(centerX - pctLabel.size.width / 2f, labelY),
            )

            // X-axis short label
            val rankLabel = textMeasurer.measure(
                text = node.shortCode,
                style = axisStyle.copy(
                    color = if (isSel) Color.White else Color(0xFF94A3B8),
                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                ),
            )
            drawText(
                textLayoutResult = rankLabel,
                topLeft = Offset(centerX - rankLabel.size.width / 2f, baseY + 8.dp.toPx()),
            )
        }
    }
}

@Composable
private fun LegendDot(
    color: Color,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = Color(0xFF94A3B8),
        )
    }
}

/**
 * Compact sparkline entry banner for ProgramsScreen linking directly to the full Belt Roadmap.
 */
@Composable
fun BeltRoadmapMiniCard(
    summary: BeltRoadmapSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(
                width = 1.dp,
                color = KineticCobalt.copy(alpha = 0.35f),
                shape = RoundedCornerShape(20.dp),
            )
            .clickable(onClick = onClick)
            .testTag("home_belt_roadmap_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(KineticCobalt.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.TrendingUp,
                    contentDescription = "Belt progression roadmap",
                    tint = KineticCobalt,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Belt Progression Roadmap",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${summary.overallJourneyPercent}% to Black Belt · ${summary.masteredCount}/6 mastered",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // Mini 6-rank progress dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    summary.nodes.forEach { node ->
                        val accent = Color(node.belt.accentColorHex)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            val frac = (node.overallPercent / 100f).coerceIn(0f, 1f)
                            if (frac > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(frac)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(if (node.status == BeltRankStatus.MASTERED) DojoEmerald else accent),
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = KineticCobalt.copy(alpha = 0.14f),
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (summary.masteredCount >= 6) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Open belt roadmap",
                        tint = KineticCobalt,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
