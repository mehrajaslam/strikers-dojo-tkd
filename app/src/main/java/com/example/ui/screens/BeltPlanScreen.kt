package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BeltExamResultDoc
import com.example.data.BeltProgram
import com.example.data.DayPlan
import com.example.data.DayProgressDoc
import com.example.data.ExerciseSide
import com.example.data.TaekwondoCatalog
import com.example.data.formatDurationCompact
import com.example.data.progressDocId
import com.example.ui.theme.BeltBlack
import com.example.ui.theme.KineticCobalt
import com.example.ui.trainer.TechniqueThumbnailCanvas
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeltPlanScreen(
    belt: BeltProgram,
    progressMap: Map<String, DayProgressDoc>,
    examResult: BeltExamResultDoc? = null,
    onBack: () -> Unit,
    onSelectDay: (DayPlan) -> Unit,
    onOpenBeltExam: () -> Unit = {},
    onLockedDayTapped: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val days = remember(belt.id) { TaekwondoCatalog.buildAllDaysForBelt(belt.id) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val beltColor = Color(belt.beltColorHex)

    val completedDaysCount = days.count { d ->
        (progressMap[progressDocId(d.beltId, d.dayNumber)]?.progressPercent ?: 0L) >= 100L
    }

    Column(modifier = modifier.fillMaxSize()) {
        CenterAlignedTopAppBar(
            title = {
                Text(
                    text = belt.name,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("belt_plan_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Programs",
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Hero Belt Plan Banner
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(156.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                painter = painterResource(
                                    id = if (belt.id == "black") R.drawable.img_black_belt_banner
                                    else R.drawable.img_white_belt_dobok
                                ),
                                contentDescription = "${belt.name} plan banner",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xF00B1528), Color(0xA60B1528), Color(0x280B1528))
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${belt.name} · ${belt.totalDays}-Day Plan".uppercase(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                )
                                Column {
                                    Text(
                                        text = "Complete each day to 100% to unlock the next training day.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFE2E8F0),
                                        maxLines = 2,
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text(
                                            text = "$completedDaysCount/${belt.totalDays} days unlocked & done",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KineticCobalt,
                                        )
                                        Text(
                                            text = "${belt.exercisesPerDay} exercises/day",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Direct Promotion Exam CTA for this belt rank
                item {
                    BeltExamPromoCard(
                        activeBeltId = belt.id,
                        passedExamsCount = if (examResult?.passed == true) 1 else 0,
                        activeExamResult = examResult,
                        onOpenExamHub = onOpenBeltExam,
                    )
                }

                // Quick jump chips
                if (belt.totalDays >= 18) {
                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AssistChip(
                                onClick = { scope.launch { listState.animateScrollToItem(2) } },
                                label = { Text("Day 1") },
                            )
                            AssistChip(
                                onClick = { scope.launch { listState.animateScrollToItem(19) } },
                                label = { Text("Day 18–22") },
                            )
                            AssistChip(
                                onClick = { scope.launch { listState.animateScrollToItem(days.size) } },
                                label = { Text("Day ${belt.totalDays}") },
                            )
                        }
                    }
                }

                // Sequential Day Unlocking Rows (Day 1 open; Day N requires Day N-1 at 100% or existing progress)
                items(days, key = { "${it.beltId}_${it.dayNumber}" }) { day ->
                    val progress = progressMap[progressDocId(day.beltId, day.dayNumber)]
                    val percent = progress?.progressPercent?.toInt() ?: 0
                    val prevPercent = if (day.dayNumber <= 1) 100 else {
                        progressMap[progressDocId(day.beltId, day.dayNumber - 1)]?.progressPercent?.toInt() ?: 0
                    }
                    val isUnlocked = day.dayNumber == 1 || prevPercent >= 100 || percent > 0
                    val previewExercise = day.exercises.getOrNull(if (day.exercises.size > 7) 7 else 0)
                        ?: day.exercises.first()

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isUnlocked) {
                            MaterialTheme.colorScheme.surface
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        },
                        tonalElevation = if (isUnlocked) 1.dp else 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                if (isUnlocked) onSelectDay(day)
                                else onLockedDayTapped(day.dayNumber)
                            }
                            .testTag("day_row_${day.beltId}_${day.dayNumber}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (isUnlocked) 1f else 0.72f)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TechniqueThumbnailCanvas(
                                technique = previewExercise.animation,
                                side = if (day.dayNumber % 2 == 0) ExerciseSide.RIGHT else ExerciseSide.LEFT,
                                beltColor = if (belt.id == "black") BeltBlack else beltColor,
                                modifier = Modifier
                                    .size(width = 88.dp, height = 64.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = day.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (!isUnlocked) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "LOCKED",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = formatDurationCompact(day.durationSec),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.FitnessCenter,
                                        contentDescription = null,
                                        tint = if (isUnlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isUnlocked) {
                                            "${day.exerciseCount} exercises · ${day.focusTag}"
                                        } else {
                                            "Finish Day ${day.dayNumber - 1} to unlock"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            if (isUnlocked) {
                                DayPercentBadge(percent = percent, size = 54.dp)
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                                    modifier = Modifier.size(50.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Locked day",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}
