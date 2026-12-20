package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SportsMartialArts
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BeltExamResultDoc
import com.example.data.BeltMilestone
import com.example.data.BeltMilestoneType
import com.example.data.BeltProgram
import com.example.data.BeltRankStatus
import com.example.data.BeltRoadmapBuilder
import com.example.data.BeltRoadmapNode
import com.example.data.DayProgressDoc
import com.example.data.PoomsaePattern
import com.example.data.UserProfile
import com.example.data.WorkoutLogDoc
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.DojoEmerald
import com.example.ui.theme.KineticCobalt
import com.example.ui.theme.MonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeltRoadmapScreen(
    profile: UserProfile?,
    progressMap: Map<String, DayProgressDoc>,
    examResults: Map<String, BeltExamResultDoc>,
    workoutLogs: List<WorkoutLogDoc>,
    onBack: () -> Unit,
    onOpenBeltPlan: (BeltProgram) -> Unit,
    onOpenPoomsae: (PoomsaePattern) -> Unit,
    onOpenBeltExam: (String) -> Unit,
    onExportPdf: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val activeBeltId = profile?.activeBeltId ?: "white"
    val summary = remember(activeBeltId, progressMap, examResults, workoutLogs) {
        BeltRoadmapBuilder.build(
            activeBeltId = activeBeltId,
            progressMap = progressMap,
            examResults = examResults,
            workoutLogs = workoutLogs,
        )
    }

    var selectedBeltId by remember(activeBeltId) { mutableStateOf(activeBeltId) }
    val selectedNode = summary.nodes.firstOrNull { it.belt.id == selectedBeltId } ?: summary.nodes.first()

    Column(modifier = modifier.fillMaxSize()) {
        CenterAlignedTopAppBar(
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Belt Roadmap",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "White → Black I Dan Milestones",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("roadmap_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                if (onExportPdf != null) {
                    IconButton(
                        onClick = onExportPdf,
                        modifier = Modifier.testTag("roadmap_export_pdf_icon"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = "Export belt roadmap PDF",
                            tint = CrimsonStrike,
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
        )

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Interactive modern curve/bar graph card
                item {
                    BeltRoadmapChartCard(
                        summary = summary,
                        selectedBeltId = selectedBeltId,
                        onSelectBelt = { selectedBeltId = it },
                    )
                }

                // Selected Rank Deep-Dive Inspector Card
                item {
                    SelectedBeltInspectorCard(
                        node = selectedNode,
                        onOpenBeltPlan = onOpenBeltPlan,
                        onOpenPoomsae = onOpenPoomsae,
                        onOpenBeltExam = onOpenBeltExam,
                    )
                }

                // Timeline Summary KPI Strip
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RoadmapKpiPill(
                            label = "Days Done",
                            value = "${summary.totalDaysCompleted}/${summary.totalDaysAllBelts}",
                            accent = KineticCobalt,
                            modifier = Modifier.weight(1f),
                        )
                        RoadmapKpiPill(
                            label = "Forms Done",
                            value = "${summary.poomsaePracticedCount}/6",
                            accent = DojoEmerald,
                            modifier = Modifier.weight(1f),
                        )
                        RoadmapKpiPill(
                            label = "Exams Passed",
                            value = "${summary.examsPassedCount}/6",
                            accent = ChampionshipGold,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if (onExportPdf != null) {
                    item {
                        Button(
                            onClick = onExportPdf,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonStrike,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("roadmap_export_pdf_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Export PDF Report (Summary + Roadmap)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Rank-by-Rank Milestone Path",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                // Connected Vertical Belt Timeline
                itemsIndexed(summary.nodes, key = { _, node -> node.belt.id }) { index, node ->
                    val isExpanded = node.belt.id == selectedBeltId
                    val isFirst = index == 0
                    val isLast = index == summary.nodes.lastIndex
                    val prevCompleted = index > 0 && summary.nodes[index - 1].overallPercent >= 100
                    BeltTimelineRow(
                        node = node,
                        isFirst = isFirst,
                        isLast = isLast,
                        isExpanded = isExpanded,
                        incomingComplete = prevCompleted,
                        onToggleExpand = { selectedBeltId = node.belt.id },
                        onOpenBeltPlan = onOpenBeltPlan,
                        onOpenPoomsae = onOpenPoomsae,
                        onOpenBeltExam = onOpenBeltExam,
                    )
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
fun SelectedBeltInspectorCard(
    node: BeltRoadmapNode,
    onOpenBeltPlan: (BeltProgram) -> Unit,
    onOpenPoomsae: (PoomsaePattern) -> Unit,
    onOpenBeltExam: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = Color(node.belt.accentColorHex)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.2.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
            .testTag("selected_belt_inspector_${node.belt.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RankStatusBadge(status = node.status, accent = accent)
                        Text(
                            text = node.estimatedWeeks,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = node.belt.name,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${node.belt.rankLabel} · ${node.poomsae.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                RankRingGauge(
                    percent = node.overallPercent,
                    accent = if (node.status == BeltRankStatus.MASTERED) DojoEmerald else accent,
                    size = 66.dp,
                )
            }

            // Segmented weighted completion bar (60% Days · 25% Exam · 15% Form)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Weighted Progress Breakdown",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${node.overallPercent} / 100 pts",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                WeightedSegmentedBar(
                    daysPoints = node.daysPoints,
                    examPoints = node.examPoints,
                    poomsaePoints = node.poomsaePoints,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Days ${node.daysPoints.toInt()}/60",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontSize = 10.sp),
                        color = KineticCobalt,
                    )
                    Text(
                        text = "Exam ${node.examPoints.toInt()}/25",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontSize = 10.sp),
                        color = ChampionshipGold,
                    )
                    Text(
                        text = "Form ${node.poomsaePoints.toInt()}/15",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontSize = 10.sp),
                        color = DojoEmerald,
                    )
                }
            }

            // 4 Milestone Requirement Rows
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                node.milestones.forEach { milestone ->
                    MilestoneRequirementRow(
                        milestone = milestone,
                        accent = accent,
                        onAction = {
                            when (milestone.type) {
                                BeltMilestoneType.TRAINING_DAYS -> onOpenBeltPlan(node.belt)
                                BeltMilestoneType.POOMSAE_FORM -> onOpenPoomsae(node.poomsae)
                                BeltMilestoneType.PROMOTION_EXAM -> onOpenBeltExam(node.belt.id)
                                BeltMilestoneType.TECHNIQUE_FOCUS -> Unit
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun BeltTimelineRow(
    node: BeltRoadmapNode,
    isFirst: Boolean,
    isLast: Boolean,
    isExpanded: Boolean,
    incomingComplete: Boolean,
    onToggleExpand: () -> Unit,
    onOpenBeltPlan: (BeltProgram) -> Unit,
    onOpenPoomsae: (PoomsaePattern) -> Unit,
    onOpenBeltExam: (String) -> Unit,
) {
    val accent = Color(node.belt.accentColorHex)
    val spineColor = if (node.overallPercent >= 100) DojoEmerald else accent.copy(alpha = 0.55f)
    val mutedSpine = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
    ) {
        // Left vertical spine + node dot
        Box(
            modifier = Modifier
                .width(34.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val nodeCenterY = 28.dp.toPx()
                if (!isFirst) {
                    drawLine(
                        color = if (incomingComplete) DojoEmerald else mutedSpine,
                        start = Offset(cx, 0f),
                        end = Offset(cx, nodeCenterY),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                if (!isLast) {
                    drawLine(
                        color = if (node.overallPercent >= 100) DojoEmerald else mutedSpine,
                        start = Offset(cx, nodeCenterY),
                        end = Offset(cx, size.height),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                // Halo if active or selected
                if (isExpanded || node.isActiveBelt) {
                    drawCircle(
                        color = accent.copy(alpha = 0.22f),
                        radius = 15.dp.toPx(),
                        center = Offset(cx, nodeCenterY),
                    )
                }
                // Node outer ring
                drawCircle(
                    color = Color(node.belt.beltColorHex),
                    radius = 9.dp.toPx(),
                    center = Offset(cx, nodeCenterY),
                )
                drawCircle(
                    color = spineColor,
                    radius = 9.dp.toPx(),
                    center = Offset(cx, nodeCenterY),
                    style = Stroke(width = if (isExpanded) 3.dp.toPx() else 2.2.dp.toPx()),
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Right Card Content
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = if (isExpanded) 3.dp else 1.dp,
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 10.dp)
                .clip(RoundedCornerShape(18.dp))
                .then(
                    if (isExpanded) {
                        Modifier.border(1.5.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                    } else {
                        Modifier
                    }
                )
                .clickable(onClick = onToggleExpand)
                .testTag("timeline_node_${node.belt.id}"),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = node.belt.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            RankStatusBadge(status = node.status, accent = accent)
                        }
                        Text(
                            text = "${node.completedDays}/${node.totalDays} days · ${node.poomsae.title}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "${node.overallPercent}%",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (node.status == BeltRankStatus.MASTERED) DojoEmerald else accent,
                        )
                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse milestones" else "Expand milestones",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (node.overallPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = if (node.status == BeltRankStatus.MASTERED) DojoEmerald else accent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )

                AnimatedVisibility(
                    visible = isExpanded,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        node.milestones.forEach { milestone ->
                            MilestoneRequirementRow(
                                milestone = milestone,
                                accent = accent,
                                onAction = {
                                    when (milestone.type) {
                                        BeltMilestoneType.TRAINING_DAYS -> onOpenBeltPlan(node.belt)
                                        BeltMilestoneType.POOMSAE_FORM -> onOpenPoomsae(node.poomsae)
                                        BeltMilestoneType.PROMOTION_EXAM -> onOpenBeltExam(node.belt.id)
                                        BeltMilestoneType.TECHNIQUE_FOCUS -> Unit
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MilestoneRequirementRow(
    milestone: BeltMilestone,
    accent: Color,
    onAction: () -> Unit,
) {
    val icon: ImageVector = when (milestone.type) {
        BeltMilestoneType.TRAINING_DAYS -> Icons.Rounded.FitnessCenter
        BeltMilestoneType.POOMSAE_FORM -> Icons.Rounded.AutoAwesome
        BeltMilestoneType.TECHNIQUE_FOCUS -> Icons.Rounded.SportsMartialArts
        BeltMilestoneType.PROMOTION_EXAM -> Icons.Rounded.EmojiEvents
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (milestone.isCompleted) DojoEmerald.copy(alpha = 0.08f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = if (milestone.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = if (milestone.isCompleted) "Completed" else "Pending",
            tint = if (milestone.isCompleted) DojoEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (milestone.isCompleted) DojoEmerald else accent,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = milestone.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
            Text(
                text = milestone.detail,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
            if (!milestone.isCompleted && milestone.progressFraction > 0f) {
                Spacer(modifier = Modifier.height(3.dp))
                LinearProgressIndicator(
                    progress = { milestone.progressFraction.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                )
            }
        }

        val label = milestone.actionLabel
        if (label != null) {
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 2.dp)
                    .testTag("milestone_action_${milestone.id}"),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (milestone.isCompleted) DojoEmerald.copy(alpha = 0.16f) else accent.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (milestone.isCompleted) DojoEmerald else accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        } else {
            Text(
                text = milestone.progressLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = if (milestone.isCompleted) DojoEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WeightedSegmentedBar(
    daysPoints: Float,
    examPoints: Float,
    poomsaePoints: Float,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(trackColor),
    ) {
        val totalW = size.width
        var cursorX = 0f
        val dW = (daysPoints / 100f).coerceIn(0f, 1f) * totalW
        if (dW > 0f) {
            drawRect(color = KineticCobalt, topLeft = Offset(cursorX, 0f), size = Size(dW, size.height))
            cursorX += dW
        }
        val eW = (examPoints / 100f).coerceIn(0f, 1f) * totalW
        if (eW > 0f) {
            drawRect(color = ChampionshipGold, topLeft = Offset(cursorX, 0f), size = Size(eW, size.height))
            cursorX += eW
        }
        val pW = (poomsaePoints / 100f).coerceIn(0f, 1f) * totalW
        if (pW > 0f) {
            drawRect(color = DojoEmerald, topLeft = Offset(cursorX, 0f), size = Size(pW, size.height))
        }
    }
}

@Composable
private fun RankRingGauge(
    percent: Int,
    accent: Color,
    size: androidx.compose.ui.unit.Dp,
) {
    val fraction = (percent / 100f).coerceIn(0f, 1f)
    val track = MaterialTheme.colorScheme.surfaceVariant
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 6.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            if (fraction > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(accent, CrimsonStrike, accent)),
                    startAngle = -90f,
                    sweepAngle = (fraction * 360f).coerceAtLeast(10f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        Text(
            text = "$percent%",
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun RankStatusBadge(
    status: BeltRankStatus,
    accent: Color,
) {
    val bgColor = when (status) {
        BeltRankStatus.MASTERED -> DojoEmerald.copy(alpha = 0.16f)
        BeltRankStatus.ACTIVE -> CrimsonStrike.copy(alpha = 0.14f)
        BeltRankStatus.IN_PROGRESS -> accent.copy(alpha = 0.14f)
        BeltRankStatus.UPCOMING -> MaterialTheme.colorScheme.surfaceVariant
    }
    val textColor = when (status) {
        BeltRankStatus.MASTERED -> DojoEmerald
        BeltRankStatus.ACTIVE -> CrimsonStrike
        BeltRankStatus.IN_PROGRESS -> accent
        BeltRankStatus.UPCOMING -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
            ),
            color = textColor,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun RoadmapKpiPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(16.dp)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = accent,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
