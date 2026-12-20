package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BeltExamCatalog
import com.example.data.BeltExamResultDoc
import com.example.data.BeltPromotionExam
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.DojoEmerald
import com.example.ui.theme.DojoNavy
import com.example.ui.theme.DojoSlate
import com.example.ui.theme.KineticCobalt
import com.example.ui.theme.MonoFontFamily

@Composable
fun BeltExamPromoCard(
    activeBeltId: String,
    passedExamsCount: Int,
    activeExamResult: BeltExamResultDoc?,
    onOpenExamHub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeExam = BeltExamCatalog.examForBelt(activeBeltId)
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = DojoNavy,
        tonalElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .border(
                width = 1.2.dp,
                brush = Brush.horizontalGradient(
                    listOf(ChampionshipGold.copy(alpha = 0.85f), CrimsonStrike.copy(alpha = 0.7f))
                ),
                shape = RoundedCornerShape(22.dp),
            )
            .clickable(onClick = onOpenExamHub)
            .testTag("home_belt_exam_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(DojoNavy, DojoSlate)))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(ChampionshipGold.copy(alpha = 0.16f))
                    .border(1.5.dp, ChampionshipGold, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = "Belt promotion exam",
                    tint = ChampionshipGold,
                    modifier = Modifier.size(26.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = if (activeExamResult?.passed == true) {
                        "PASSED · BEST ${activeExamResult.combinedScorePercent}%"
                    } else {
                        "RANK PROMOTION EXAM · $passedExamsCount/${BeltExamCatalog.exams.size} PASSED"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.7.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = MonoFontFamily,
                    ),
                    color = if (activeExamResult?.passed == true) DojoEmerald else ChampionshipGold,
                )
                Text(
                    text = "${activeExam.beltName} Grading Test",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
                Text(
                    text = "Timed quiz + technique checklist to earn ${activeExam.targetBeltName}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCBD5E1),
                    maxLines = 2,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Open promotion exams",
                tint = ChampionshipGold,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeltExamHubScreen(
    activeBeltId: String,
    examResults: Map<String, BeltExamResultDoc>,
    onBack: () -> Unit,
    onStartExam: (BeltPromotionExam) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }
    val passedCount = BeltExamCatalog.exams.count { examResults[it.beltId]?.passed == true }

    Column(modifier = modifier.fillMaxSize()) {
        CenterAlignedTopAppBar(
            title = {
                Text(
                    text = "Belt Promotion Exams",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("exam_hub_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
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
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = DojoNavy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_practice_athlete),
                                contentDescription = "Strikers Dojo exam simulator athlete",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEAF2FA))
                                    .border(2.dp, ChampionshipGold, CircleShape),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "GRADING SIMULATOR",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 0.9.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = ChampionshipGold,
                                )
                                Text(
                                    text = "$passedCount of ${BeltExamCatalog.exams.size} Belt Ranks Passed",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                                Text(
                                    text = "Complete the timed theory quiz (50%) and technique checklist (50%). Score 75%+ (80% for Black Belt) to promote!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCBD5E1),
                                )
                            }
                        }
                    }
                }

                items(BeltExamCatalog.exams, key = { it.beltId }) { exam ->
                    val result = examResults[exam.beltId]
                    val isCurrent = exam.beltId == activeBeltId
                    ExamRankCard(
                        exam = exam,
                        result = result,
                        isCurrentBelt = isCurrent,
                        onClick = { onStartExam(exam) },
                    )
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun ExamRankCard(
    exam: BeltPromotionExam,
    result: BeltExamResultDoc?,
    isCurrentBelt: Boolean,
    onClick: () -> Unit,
) {
    val accentColor = Color(exam.accentColorHex)
    val passed = result?.passed == true

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (isCurrentBelt) 4.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .then(
                when {
                    passed -> Modifier.border(1.5.dp, DojoEmerald, RoundedCornerShape(20.dp))
                    isCurrentBelt -> Modifier.border(2.dp, accentColor, RoundedCornerShape(20.dp))
                    else -> Modifier
                }
            )
            .clickable(onClick = onClick)
            .testTag("exam_card_${exam.beltId}"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BeltPill(colorHex = exam.beltColorHex)
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    BeltPill(colorHex = exam.targetBeltColorHex)
                }

                Surface(
                    color = when {
                        passed -> DojoEmerald.copy(alpha = 0.16f)
                        isCurrentBelt -> CrimsonStrike.copy(alpha = 0.15f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (passed) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = DojoEmerald, modifier = Modifier.size(14.dp))
                        }
                        Text(
                            text = when {
                                passed -> "PASSED · ${result?.combinedScorePercent ?: 0}%"
                                isCurrentBelt -> "CURRENT RANK"
                                result != null -> "BEST ${result.combinedScorePercent}%"
                                else -> "READY"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = when {
                                passed -> DojoEmerald
                                isCurrentBelt -> CrimsonStrike
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = exam.rankLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.7.sp),
                    color = accentColor,
                )
                Text(
                    text = "${exam.beltName} → ${exam.targetBeltName}",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Required Poomsae: ${exam.poomsaeTitle}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ExamMetaTag(icon = Icons.Rounded.Timer, text = formatMinuteSecond(exam.timeLimitSeconds))
                    ExamMetaTag(icon = Icons.Rounded.Quiz, text = "${exam.questions.size} Qs")
                    ExamMetaTag(icon = Icons.Rounded.FactCheck, text = "${exam.techniques.size} Skills")
                }
                Text(
                    text = "Start Exam",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = KineticCobalt,
                )
            }
        }
    }
}

@Composable
private fun BeltPill(colorHex: Long) {
    Box(
        modifier = Modifier
            .size(width = 28.dp, height = 10.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(colorHex))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp)),
    )
}

@Composable
private fun ExamMetaTag(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
