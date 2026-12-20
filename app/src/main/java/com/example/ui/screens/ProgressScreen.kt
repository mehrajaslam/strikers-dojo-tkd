package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdvancedDojoStats
import com.example.data.BeltExamResultDoc
import com.example.data.BeltProgram
import com.example.data.BeltRoadmapBuilder
import com.example.data.DayProgressDoc
import com.example.data.DojoAnalyticsEngine
import com.example.data.PoomsaePattern
import com.example.data.TaekwondoCatalog
import com.example.data.UserProfile
import com.example.data.WorkoutLogDoc
import com.example.data.formatDurationCompact
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.DojoEmerald
import com.example.ui.theme.KineticCobalt
import com.example.ui.theme.MonoFontFamily

@Composable
fun ProgressScreen(
    profile: UserProfile?,
    progressMap: Map<String, DayProgressDoc>,
    workoutLogs: List<WorkoutLogDoc>,
    onResumeActive: (beltId: String, dayNumber: Int) -> Unit,
    examResults: Map<String, BeltExamResultDoc> = emptyMap(),
    advancedStats: AdvancedDojoStats = AdvancedDojoStats(),
    onOpenRoadmap: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    onOpenBeltPlan: (BeltProgram) -> Unit = {},
    onOpenPoomsae: (PoomsaePattern) -> Unit = {},
    onOpenBeltExam: (String) -> Unit = {},
    onExportPdf: ((ShareableWorkoutSummary?) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val activeBelt = TaekwondoCatalog.beltById(profile?.activeBeltId ?: "black")
    val beltDocs = progressMap.values.filter { it.beltId == activeBelt.id }
    val completedDaysTotal = progressMap.values.count { it.progressPercent >= 100L }
    val resumeDay = (1..activeBelt.totalDays).firstOrNull { d ->
        val doc = beltDocs.firstOrNull { it.dayNumber.toInt() == d }
        doc == null || doc.progressPercent < 100L
    } ?: 1

    val roadmapSummary = remember(activeBelt.id, progressMap, examResults, workoutLogs) {
        BeltRoadmapBuilder.build(
            activeBeltId = activeBelt.id,
            progressMap = progressMap,
            examResults = examResults,
            workoutLogs = workoutLogs,
        )
    }
    val analyticsPreview = remember(profile, progressMap, workoutLogs, examResults, advancedStats) {
        DojoAnalyticsEngine.build(
            profile = profile,
            progressMap = progressMap,
            workoutLogs = workoutLogs,
            examResults = examResults,
            advancedStats = advancedStats,
        )
    }
    var selectedRoadmapBeltId by remember(activeBelt.id) { mutableStateOf(activeBelt.id) }
    val selectedNode = roadmapSummary.nodes.firstOrNull { it.belt.id == selectedRoadmapBeltId }
        ?: roadmapSummary.nodes.first()

    var selectedSummary by remember { mutableStateOf<ShareableWorkoutSummary?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Your Progress",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Saved on device · Tap Share to post your summary card",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onExportPdf != null) {
                            IconButton(
                                onClick = { onExportPdf(null) },
                                modifier = Modifier.testTag("progress_export_pdf_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PictureAsPdf,
                                    contentDescription = "Export PDF progress report",
                                    tint = KineticCobalt,
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                selectedSummary = ShareableWorkoutSummary(
                                    title = "Training Milestone",
                                    beltName = activeBelt.name,
                                    beltColorHex = activeBelt.beltColorHex,
                                    athleteName = profile?.displayName ?: "Dojo Athlete",
                                    durationSeconds = ((profile?.totalMinutesTrained ?: 0L) * 60L).toInt(),
                                    exercisesCompleted = (profile?.totalExercisesCompleted ?: 0L).toInt(),
                                    repsCompleted = workoutLogs.sumOf { it.repsCompleted.toInt() },
                                    streakDays = (profile?.streakDays ?: 0L).toInt(),
                                    subtitle = "$completedDaysTotal day(s) completed across all belts",
                                )
                            },
                            modifier = Modifier.testTag("progress_share_card_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share progress summary card",
                                tint = CrimsonStrike,
                            )
                        }
                    }
                }
            }

            // Summary KPI tiles
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ProgressMetricCard(
                        icon = Icons.Rounded.LocalFireDepartment,
                        tint = CrimsonStrike,
                        value = "${profile?.streakDays ?: 0}",
                        label = "Day Streak",
                        modifier = Modifier.weight(1f),
                    )
                    ProgressMetricCard(
                        icon = Icons.Rounded.Schedule,
                        tint = KineticCobalt,
                        value = "${profile?.totalMinutesTrained ?: 0}m",
                        label = "Trained",
                        modifier = Modifier.weight(1f),
                    )
                    ProgressMetricCard(
                        icon = Icons.Rounded.Bolt,
                        tint = ChampionshipGold,
                        value = "${profile?.totalExercisesCompleted ?: 0}",
                        label = "Exercises",
                        modifier = Modifier.weight(1f),
                    )
                    ProgressMetricCard(
                        icon = Icons.Rounded.CheckCircle,
                        tint = DojoEmerald,
                        value = "$completedDaysTotal",
                        label = "Days Done",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Resume Incomplete Day card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Next Unlocked Day",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "${activeBelt.name} · Day $resumeDay",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Button(
                            onClick = { onResumeActive(activeBelt.id, resumeDay) },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonStrike),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("progress_resume_button"),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Resume")
                        }
                    }
                }
            }

            // Dojo Analytics Studio Entry Card (Heatmap, Radar & Trophies)
            item {
                AnalyticsStudioBannerCard(
                    unlockedBadgesCount = analyticsPreview.unlockedBadgesCount,
                    totalCalories = analyticsPreview.totalCaloriesBurned,
                    onClick = onOpenAnalytics,
                )
            }

            // Interactive Belt Progression Roadmap Graph
            item {
                BeltRoadmapChartCard(
                    summary = roadmapSummary,
                    selectedBeltId = selectedRoadmapBeltId,
                    onSelectBelt = { selectedRoadmapBeltId = it },
                    onOpenFullRoadmap = onOpenRoadmap,
                )
            }

            // Live Selected Belt Milestone Inspector
            item {
                SelectedBeltInspectorCard(
                    node = selectedNode,
                    onOpenBeltPlan = onOpenBeltPlan,
                    onOpenPoomsae = onOpenPoomsae,
                    onOpenBeltExam = onOpenBeltExam,
                )
            }

            // Recent Cloud-Synced Sessions (tap any session to preview & share its card!)
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Recent Sessions (Tap to Share)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            if (workoutLogs.isEmpty()) {
                item {
                    DojoEmptyState(
                        title = stringResource(R.string.empty_logs_title),
                        body = stringResource(R.string.empty_logs_body),
                    )
                }
            } else {
                items(workoutLogs, key = { it.id.ifBlank { "${it.sessionTitle}_${it.createdAt}" } }) { log ->
                    val logBelt = TaekwondoCatalog.beltById(log.beltId)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                selectedSummary = ShareableWorkoutSummary(
                                    title = log.sessionTitle,
                                    beltName = logBelt.name,
                                    beltColorHex = logBelt.beltColorHex,
                                    athleteName = profile?.displayName ?: "Dojo Athlete",
                                    durationSeconds = log.durationSeconds.toInt(),
                                    exercisesCompleted = log.exercisesCompleted.toInt(),
                                    repsCompleted = log.repsCompleted.toInt(),
                                    streakDays = (profile?.streakDays ?: 0L).toInt(),
                                    subtitle = if (log.dayNumber == 0L) "Single Technique Drill" else "Day ${log.dayNumber} Completed",
                                )
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = log.sessionTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = "${log.exercisesCompleted} exercises · ${log.repsCompleted} reps",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formatDurationCompact(log.durationSeconds.toInt()),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Share session summary",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    selectedSummary?.let { summary ->
        ShareSummarySheet(
            summary = summary,
            onDismiss = { selectedSummary = null },
            onExportPdf = onExportPdf?.let { exporter -> { exporter(summary) } },
        )
    }
}

@Composable
private fun ProgressMetricCard(
    icon: ImageVector,
    tint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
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
