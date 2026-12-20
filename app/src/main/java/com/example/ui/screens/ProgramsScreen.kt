package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AdvancedDojoStats
import com.example.data.BeltExamCatalog
import com.example.data.BeltExamResultDoc
import com.example.data.BeltProgram
import com.example.data.BeltRoadmapBuilder
import com.example.data.DayProgressDoc
import com.example.data.DojoAnalyticsEngine
import com.example.data.PoomsaeCatalog
import com.example.data.PoomsaePattern
import com.example.data.TaekwondoCatalog
import com.example.data.UserProfile
import com.example.data.WorkoutLogDoc
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.DojoNavy
import com.example.ui.theme.DojoSlate
import com.example.ui.theme.KineticCobalt
import com.example.ui.theme.MonoFontFamily

@Composable
fun ProgramsScreen(
    profile: UserProfile?,
    progressMap: Map<String, DayProgressDoc>,
    examResults: Map<String, BeltExamResultDoc> = emptyMap(),
    workoutLogs: List<WorkoutLogDoc> = emptyList(),
    advancedStats: AdvancedDojoStats = AdvancedDojoStats(),
    onSelectBelt: (BeltProgram) -> Unit,
    onResumeBeltDay: (String, Int) -> Unit,
    onOpenPoomsae: (PoomsaePattern) -> Unit = {},
    onOpenExamHub: () -> Unit = {},
    onOpenRoadmap: () -> Unit = {},
    onOpenSparring: () -> Unit = {},
    onOpenReflex: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    onOpenTerminology: () -> Unit = {},
    onOpenAiTactics: () -> Unit = {},
    onOpenTargetMap: () -> Unit = {},
    onOpenStrikeMeter: () -> Unit = {},
    onOpenPremium: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeBelt = TaekwondoCatalog.beltById(profile?.activeBeltId ?: "white")
    val roadmapSummary = remember(activeBelt.id, progressMap, examResults, workoutLogs) {
        BeltRoadmapBuilder.build(
            activeBeltId = activeBelt.id,
            progressMap = progressMap,
            examResults = examResults,
            workoutLogs = workoutLogs,
        )
    }
    val unlockedBadgesCount = remember(profile, progressMap, workoutLogs, examResults, advancedStats) {
        DojoAnalyticsEngine.build(
            profile = profile,
            progressMap = progressMap,
            workoutLogs = workoutLogs,
            examResults = examResults,
            advancedStats = advancedStats,
        ).unlockedBadgesCount
    }
    val beltDocs = progressMap.values.filter { it.beltId == activeBelt.id }
    val completedDaysCount = beltDocs.count { it.progressPercent >= 100L }
    val overallProgress = if (activeBelt.totalDays > 0) {
        beltDocs.sumOf { it.progressPercent.toInt() }.toFloat() / (activeBelt.totalDays * 100f)
    } else 0f
    val resumeDayNumber = (1..activeBelt.totalDays).firstOrNull { dayNum ->
        val doc = beltDocs.firstOrNull { it.dayNumber.toInt() == dayNum }
        doc == null || doc.progressPercent < 100L
    } ?: 1

    val beginnerBelts = TaekwondoCatalog.belts.filter { !it.isAdvanced }
    val advancedBelts = TaekwondoCatalog.belts.filter { it.isAdvanced }
    var showPosterFullscreen by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // App header matching PRD 6.1 (App emblem + Title + Crown button)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TaegeukBadge(size = 30.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.brand_header),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    letterSpacing = 1.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "Welcome, ${profile?.displayName ?: "Athlete"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenPremium,
                        modifier = Modifier.testTag("crown_premium_button"),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = ChampionshipGold.copy(alpha = 0.16f),
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = "Strikers Dojo Pro",
                                    tint = ChampionshipGold,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Official Academy Poster showcased right on the main screen (uncropped 4:5 ratio)
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = DojoNavy,
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .border(
                            width = 1.5.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    ChampionshipGold.copy(alpha = 0.85f),
                                    KineticCobalt.copy(alpha = 0.65f),
                                    ChampionshipGold.copy(alpha = 0.85f),
                                )
                            ),
                            shape = RoundedCornerShape(24.dp),
                        )
                        .clickable { showPosterFullscreen = true }
                        .testTag("academy_poster_card"),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_strikers_academy_poster),
                            contentDescription = "Pak & World Strikers TKD Academy Alkhobar official banner",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1122f / 1402f),
                        )
                    }
                }
            }

            // Hero Progress Ring Card (PRD 6.1: Taegeuk ring, belt label, timer, days, exercises)
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = DojoNavy,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                Brush.linearGradient(
                                    listOf(DojoNavy, DojoSlate, Color(0xFF0E2A47))
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HeroProgressRing(
                                progress = overallProgress,
                                beltColor = Color(activeBelt.beltColorHex),
                                size = 110.dp,
                            )
                            Spacer(modifier = Modifier.width(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Surface(
                                    color = KineticCobalt.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(999.dp),
                                ) {
                                    Text(
                                        text = "ACTIVE PLAN",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.9.sp,
                                        ),
                                        color = KineticCobalt,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = activeBelt.name,
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = Color.White,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = Color(0xFF94A3B8),
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = activeBelt.totalDurationFormatted,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = MonoFontFamily,
                                        ),
                                        color = Color(0xFFE2E8F0),
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "$completedDaysCount/${activeBelt.totalDays} days · ${activeBelt.totalExercises} exercises",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF94A3B8),
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = { onResumeBeltDay(activeBelt.id, resumeDayNumber) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CrimsonStrike,
                                        contentColor = Color.White,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("hero_resume_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Resume Day $resumeDayNumber",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Timed Belt Promotion Examination Entry Card
            item {
                BeltExamPromoCard(
                    activeBeltId = activeBelt.id,
                    passedExamsCount = BeltExamCatalog.exams.count { examResults[it.beltId]?.passed == true },
                    activeExamResult = examResults[activeBelt.id],
                    onOpenExamHub = onOpenExamHub,
                )
            }

            // Compact Belt Progression Roadmap Sparkline Entry Card
            item {
                BeltRoadmapMiniCard(
                    summary = roadmapSummary,
                    onClick = onOpenRoadmap,
                )
            }

            // Pro Dojang Suite Bento Grid (Sparring Timer, Reflex Coach, Analytics Studio, Korean Studio)
            item {
                ProSuiteEntryGrid(
                    advancedStats = advancedStats,
                    unlockedBadgesCount = unlockedBadgesCount,
                    onOpenSparring = onOpenSparring,
                    onOpenReflex = onOpenReflex,
                    onOpenAnalytics = onOpenAnalytics,
                    onOpenTerminology = onOpenTerminology,
                    onOpenAiTactics = onOpenAiTactics,
                    onOpenTargetMap = onOpenTargetMap,
                    onOpenStrikeMeter = onOpenStrikeMeter,
                )
            }

            // Color Belts & Poomsae Quick-Access Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Color Belts & Poomsae",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Voice Coached",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CrimsonStrike,
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(PoomsaeCatalog.patterns, key = { it.id }) { pattern ->
                            val bCol = Color(pattern.beltColorHex)
                            val aCol = Color(pattern.accentColorHex)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp,
                                modifier = Modifier
                                    .width(156.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenPoomsae(pattern) }
                                    .testTag("home_poomsae_${pattern.beltId}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 24.dp, height = 8.dp)
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(bCol)
                                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(99.dp)),
                                        )
                                        Text(
                                            text = pattern.beltName.replace(" Belt", "").replace(" I", ""),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = aCol,
                                        )
                                    }
                                    Text(
                                        text = pattern.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = "${pattern.moves.size} moves · ${pattern.koreanName}",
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

            // No-equipment badge strip (FR7)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.beginner_programs),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FitnessCenter,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.no_equipment_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }

            // Beginner Belt Cards (White Belt features generated dobok artwork matching PRD 6.1)
            items(beginnerBelts, key = { it.id }) { belt ->
                val doneCount = progressMap.values.count { it.beltId == belt.id && it.progressPercent >= 100L }
                BeltProgramCard(
                    belt = belt,
                    completedDays = doneCount,
                    useHeroArt = belt.id == "white",
                    onClick = { onSelectBelt(belt) },
                )
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.advanced_programs),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            // Advanced Belt Cards (Black I Belt features generated high side-kick banner!)
            items(advancedBelts, key = { it.id }) { belt ->
                val doneCount = progressMap.values.count { it.beltId == belt.id && it.progressPercent >= 100L }
                BeltProgramCard(
                    belt = belt,
                    completedDays = doneCount,
                    useHeroArt = belt.id == "black",
                    onClick = { onSelectBelt(belt) },
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showPosterFullscreen) {
        Dialog(
            onDismissRequest = { showPosterFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xF0060C18))
                    .clickable { showPosterFullscreen = false }
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_strikers_academy_poster),
                    contentDescription = "Pak & World Strikers TKD Academy Alkhobar full screen",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp)),
                )
                IconButton(
                    onClick = { showPosterFullscreen = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 24.dp, end = 8.dp)
                        .testTag("close_poster_dialog_button"),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC0B1528),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close poster",
                                tint = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BeltProgramCard(
    belt: BeltProgram,
    completedDays: Int,
    useHeroArt: Boolean,
    onClick: () -> Unit,
) {
    val beltColor = Color(belt.beltColorHex)
    val accentColor = Color(belt.accentColorHex)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("belt_card_${belt.id}"),
    ) {
        if (useHeroArt) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                val resId = if (belt.id == "black") {
                    R.drawable.img_black_belt_banner
                } else {
                    R.drawable.img_white_belt_dobok
                }
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = "${belt.name} training program",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xEE0B1528),
                                    Color(0xAA0B1528),
                                    Color(0x220B1528),
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(width = 24.dp, height = 8.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(beltColor)
                                .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(99.dp))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = belt.rankLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            color = Color(0xFFE2E8F0),
                        )
                    }

                    Column {
                        Text(
                            text = belt.name.uppercase(),
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${belt.totalDays} days · ${belt.exercisesPerDay} exercises/day · ${belt.totalDurationFormatted}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "$completedDays/${belt.totalDays} completed",
                                style = MaterialTheme.typography.labelSmall,
                                color = KineticCobalt,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = accentColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(64.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(width = 36.dp, height = 11.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(beltColor)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = "D${belt.totalDays}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accentColor,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = belt.rankLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                        )
                        Surface(
                            color = accentColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = when {
                                    completedDays >= belt.totalDays -> "RANK EARNED"
                                    completedDays > 0 -> "IN PROGRESS"
                                    else -> "OPEN"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = belt.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${belt.totalDays} days · ${belt.exercisesPerDay} exercises/day · ${belt.dayDurationMinutes}m/day",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                DayPercentBadge(
                    percent = if (belt.totalDays > 0) (completedDays * 100) / belt.totalDays else 0,
                    size = 48.dp,
                )
            }
        }
    }
}
