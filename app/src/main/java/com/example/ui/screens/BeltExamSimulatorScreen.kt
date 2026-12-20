package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.BeltExamResultDoc
import com.example.data.BeltPromotionExam
import com.example.data.ExamTechniqueCheck
import com.example.ui.theme.BeltBlack
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.DojoEmerald
import com.example.ui.theme.DojoNavy
import com.example.ui.theme.DojoSlate
import com.example.ui.theme.KineticCobalt
import com.example.ui.theme.MonoFontFamily
import com.example.ui.trainer.CameraPreset3D
import com.example.ui.trainer.DojoSfxEngine
import com.example.ui.trainer.Taekwondo3DTrainerView
import com.example.ui.trainer.TechniqueThumbnailCanvas
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private enum class ExamStage { QUIZ, CHECKLIST, RESULT }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeltExamSimulatorScreen(
    exam: BeltPromotionExam,
    athleteName: String,
    soundCuesEnabled: Boolean = true,
    onBack: () -> Unit,
    onSubmitResult: (BeltExamResultDoc) -> Unit,
    onOpenTargetBelt: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val dojoSfx = remember(context) { DojoSfxEngine(context) }
    DisposableEffect(Unit) {
        onDispose { dojoSfx.release() }
    }

    var stage by remember(exam.beltId) { mutableStateOf(ExamStage.QUIZ) }
    var secondsLeft by remember(exam.beltId) { mutableIntStateOf(exam.timeLimitSeconds) }
    var elapsedSec by remember(exam.beltId) { mutableIntStateOf(0) }
    var currentQIndex by remember(exam.beltId) { mutableIntStateOf(0) }
    val selectedAnswers = remember(exam.beltId) { mutableStateMapOf<String, Int>() }
    val techniqueScores = remember(exam.beltId) { mutableStateMapOf<String, Int>() } // 1=Needs Work, 2=Good, 3=Mastered
    val techniquePerformed = remember(exam.beltId) { mutableStateMapOf<String, Boolean>() }
    var inspectingTechnique by remember { mutableStateOf<ExamTechniqueCheck?>(null) }
    var finalResult by remember(exam.beltId) { mutableStateOf<BeltExamResultDoc?>(null) }
    var timedOut by remember(exam.beltId) { mutableStateOf(false) }

    // Countdown timer during Quiz & Technique Checklist
    LaunchedEffect(stage, exam.beltId) {
        if (stage == ExamStage.RESULT) return@LaunchedEffect
        while (stage != ExamStage.RESULT && secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
            elapsedSec += 1
        }
        if (secondsLeft == 0 && stage != ExamStage.RESULT) {
            timedOut = true
            if (stage == ExamStage.QUIZ) {
                stage = ExamStage.CHECKLIST
            }
        }
    }

    val quizCorrectCount = exam.questions.count { q -> selectedAnswers[q.id] == q.correctIndex }
    val quizPercent = if (exam.questions.isNotEmpty()) {
        ((quizCorrectCount * 100f) / exam.questions.size).roundToInt()
    } else 0

    val maxTechPoints = exam.techniques.size * 3
    val currentTechPoints = exam.techniques.sumOf { t -> techniqueScores[t.id] ?: 0 }
    val techPercent = if (maxTechPoints > 0) {
        ((currentTechPoints * 100f) / maxTechPoints).roundToInt()
    } else 0

    val allTechniquesRated = exam.techniques.all { (techniqueScores[it.id] ?: 0) > 0 }

    fun finishExam() {
        val combined = ((quizPercent * 0.5f) + (techPercent * 0.5f)).roundToInt()
        val passed = combined >= exam.passingScorePercent
        val doc = BeltExamResultDoc(
            beltId = exam.beltId,
            targetBeltId = exam.targetBeltId,
            quizScorePercent = quizPercent,
            techniqueScorePercent = techPercent,
            combinedScorePercent = combined,
            passed = passed,
            elapsedSeconds = elapsedSec.coerceAtLeast(10),
            completedAtMs = System.currentTimeMillis(),
        )
        finalResult = doc
        stage = ExamStage.RESULT
        onSubmitResult(doc)
    }

    fun restartExam() {
        selectedAnswers.clear()
        techniqueScores.clear()
        techniquePerformed.clear()
        currentQIndex = 0
        secondsLeft = exam.timeLimitSeconds
        elapsedSec = 0
        timedOut = false
        finalResult = null
        stage = ExamStage.QUIZ
    }

    Column(modifier = modifier.fillMaxSize()) {
        CenterAlignedTopAppBar(
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${exam.beltName} Exam",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                    Text(
                        text = when (stage) {
                            ExamStage.QUIZ -> "Part 1: Theory Quiz (${currentQIndex + 1}/${exam.questions.size})"
                            ExamStage.CHECKLIST -> "Part 2: Technique Checklist"
                            ExamStage.RESULT -> "Exam Evaluation Complete"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("exam_sim_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit exam")
                }
            },
            actions = {
                if (stage != ExamStage.RESULT) {
                    val timerColor = when {
                        secondsLeft <= 10 -> CrimsonStrike
                        secondsLeft <= 30 -> ChampionshipGold
                        else -> KineticCobalt
                    }
                    Surface(
                        color = timerColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.padding(end = 10.dp).testTag("exam_timer_pill"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = timerColor, modifier = Modifier.size(15.dp))
                            Text(
                                text = formatMinuteSecond(secondsLeft),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = timerColor,
                            )
                        }
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
        )

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            when (stage) {
                ExamStage.QUIZ -> {
                    val q = exam.questions[currentQIndex]
                    val chosenIdx = selectedAnswers[q.id]
                    val isAnswered = chosenIdx != null

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        LinearProgressIndicator(
                            progress = { (currentQIndex + 1).toFloat() / exam.questions.size },
                            color = CrimsonStrike,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(99.dp)),
                        )

                        // Question Card
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = DojoNavy,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_practice_athlete),
                                        contentDescription = "Exam coach avatar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFEAF2FA))
                                            .border(1.5.dp, ChampionshipGold, CircleShape),
                                    )
                                    Column {
                                        Text(
                                            text = "QUESTION ${currentQIndex + 1} OF ${exam.questions.size}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                letterSpacing = 0.8.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = MonoFontFamily,
                                            ),
                                            color = ChampionshipGold,
                                        )
                                        Text(
                                            text = "${exam.rankLabel} · ${exam.poomsaeTitle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF94A3B8),
                                        )
                                    }
                                }
                                Text(
                                    text = q.prompt,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                            }
                        }

                        // Multiple-Choice Options
                        val optionLabels = listOf("A", "B", "C", "D")
                        q.options.forEachIndexed { idx, optText ->
                            val isSelected = chosenIdx == idx
                            val isCorrect = idx == q.correctIndex
                            val bgColor = when {
                                !isAnswered -> MaterialTheme.colorScheme.surface
                                isCorrect -> DojoEmerald.copy(alpha = 0.16f)
                                isSelected && !isCorrect -> CrimsonStrike.copy(alpha = 0.14f)
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            }
                            val borderColor = when {
                                !isAnswered -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                isCorrect -> DojoEmerald
                                isSelected && !isCorrect -> CrimsonStrike
                                else -> Color.Transparent
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = bgColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.5.dp, borderColor, RoundedCornerShape(16.dp))
                                    .clickable(enabled = !isAnswered) {
                                        selectedAnswers[q.id] = idx
                                    }
                                    .testTag("exam_option_${currentQIndex}_$idx"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isAnswered && isCorrect -> DojoEmerald
                                                    isAnswered && isSelected -> CrimsonStrike
                                                    else -> KineticCobalt.copy(alpha = 0.16f)
                                                }
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = optionLabels.getOrElse(idx) { "?" },
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = MonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = if (isAnswered && (isCorrect || isSelected)) Color.White else KineticCobalt,
                                        )
                                    }
                                    Text(
                                        text = optText,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        if (isAnswered) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (chosenIdx == q.correctIndex) DojoEmerald.copy(alpha = 0.12f) else CrimsonStrike.copy(alpha = 0.10f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = if (chosenIdx == q.correctIndex) "Correct!" else "Not quite — Review this cue:",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (chosenIdx == q.correctIndex) DojoEmerald else CrimsonStrike,
                                    )
                                    Text(
                                        text = q.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    if (currentQIndex < exam.questions.lastIndex) {
                                        currentQIndex += 1
                                    } else {
                                        stage = ExamStage.CHECKLIST
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonStrike, contentColor = Color.White),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("exam_next_question_button"),
                            ) {
                                Text(
                                    text = if (currentQIndex < exam.questions.lastIndex) "Next Question" else "Continue to Technique Checklist",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                ExamStage.CHECKLIST -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (timedOut) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ChampionshipGold.copy(alpha = 0.2f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Quiz time ended — finish rating your required techniques below to receive your official score.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        // Score Status Banner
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
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.FactCheck, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(20.dp))
                                        Text(
                                            text = "TECHNIQUE PERFORMANCE CHECKLIST",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp),
                                            color = ChampionshipGold,
                                        )
                                    }
                                    Text(
                                        text = "QUIZ: $quizPercent%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                        color = Color(0xFF93C5FD),
                                    )
                                }
                                Text(
                                    text = "Perform each required move and score your form honestly (1–3 pts each).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCBD5E1),
                                )
                                LinearProgressIndicator(
                                    progress = { techPercent / 100f },
                                    color = DojoEmerald,
                                    trackColor = Color.White.copy(alpha = 0.16f),
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)),
                                )
                                Text(
                                    text = "Technique Score: $techPercent% ($currentTechPoints/$maxTechPoints pts)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = Color.White,
                                )
                            }
                        }

                        exam.techniques.forEach { tech ->
                            val rating = techniqueScores[tech.id] ?: 0
                            val performed = techniquePerformed[tech.id] == true
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (rating > 0) Modifier.border(1.2.dp, DojoEmerald.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                                        else Modifier
                                    )
                                    .testTag("exam_tech_card_${tech.id}"),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        TechniqueThumbnailCanvas(
                                            technique = tech.animation,
                                            side = tech.side,
                                            beltColor = if (exam.beltId == "black") BeltBlack else Color(exam.beltColorHex),
                                            modifier = Modifier
                                                .size(width = 78.dp, height = 58.dp)
                                                .clip(RoundedCornerShape(12.dp)),
                                        )
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "${tech.name} (${tech.side.label})",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            )
                                            Text(
                                                text = tech.koreanName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = KineticCobalt,
                                            )
                                            Text(
                                                text = tech.criteria,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        TextButton(
                                            onClick = { inspectingTechnique = tech },
                                            modifier = Modifier.testTag("exam_inspect_3d_${tech.id}"),
                                        ) {
                                            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Inspect 3D")
                                        }
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable { techniquePerformed[tech.id] = !performed }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (performed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                contentDescription = null,
                                                tint = if (performed) DojoEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Text(
                                                text = if (performed) "Performed" else "Mark Rep Done",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (performed) DojoEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }

                                    // 3-Level Performance Rubric Rating Buttons
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        listOf(1 to "Needs Work", 2 to "Good", 3 to "Mastered").forEach { (pts, label) ->
                                            val selected = rating == pts
                                            val selColor = when (pts) {
                                                1 -> ChampionshipGold
                                                2 -> KineticCobalt
                                                else -> DojoEmerald
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        if (selected) selColor else MaterialTheme.colorScheme.surfaceVariant
                                                    )
                                                    .clickable {
                                                        techniqueScores[tech.id] = pts
                                                        techniquePerformed[tech.id] = true
                                                    }
                                                    .testTag("exam_rate_${tech.id}_$pts"),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = "$label\n(${pts}pt)",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        lineHeight = 13.sp,
                                                    ),
                                                    color = if (selected) {
                                                        if (pts == 1) Color(0xFF0F172A) else Color.White
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { finishExam() },
                            enabled = allTechniquesRated,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonStrike, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("exam_submit_button"),
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (allTechniquesRated) "Submit Promotion Exam" else "Rate All ${exam.techniques.size} Skills to Submit",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                ExamStage.RESULT -> {
                    val res = finalResult ?: return@Box
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 580.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp)
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Official Belt Promotion Certificate Card
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = DojoNavy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 2.dp,
                                    brush = Brush.linearGradient(
                                        if (res.passed) listOf(ChampionshipGold, DojoEmerald, ChampionshipGold)
                                        else listOf(CrimsonStrike, ChampionshipGold)
                                    ),
                                    shape = RoundedCornerShape(26.dp),
                                )
                                .testTag("exam_result_certificate"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .background(Brush.verticalGradient(listOf(DojoNavy, DojoSlate)))
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_practice_athlete),
                                    contentDescription = "Exam athlete avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEAF2FA))
                                        .border(2.5.dp, if (res.passed) ChampionshipGold else CrimsonStrike, CircleShape),
                                )

                                Surface(
                                    color = (if (res.passed) DojoEmerald else CrimsonStrike).copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(999.dp),
                                ) {
                                    Text(
                                        text = if (res.passed) "PASSED · RANK PROMOTED!" else "KEEP TRAINING · RETRY TO PASS",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            letterSpacing = 0.9.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = if (res.passed) DojoEmerald else Color(0xFFFDA4AF),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    )
                                }

                                Text(
                                    text = athleteName,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                                Text(
                                    text = if (res.passed) {
                                        "Promoted from ${exam.beltName} to ${exam.targetBeltName}"
                                    } else {
                                        "${exam.beltName} → ${exam.targetBeltName} (${exam.passingScorePercent}% needed)"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFCBD5E1),
                                )

                                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                ) {
                                    ResultStat("QUIZ", "${res.quizScorePercent}%", KineticCobalt)
                                    ResultStat("SKILLS", "${res.techniqueScorePercent}%", DojoEmerald)
                                    ResultStat("TOTAL", "${res.combinedScorePercent}%", ChampionshipGold)
                                    ResultStat("TIME", formatMinuteSecond(res.elapsedSeconds), Color.White)
                                }
                            }
                        }

                        Button(
                            onClick = { shareExamCertificate(context, exam, res, athleteName) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonStrike, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("exam_share_button"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Share Promotion Result")
                        }

                        if (res.passed && exam.targetBeltId != exam.beltId) {
                            OutlinedButton(
                                onClick = { onOpenTargetBelt(exam.targetBeltId) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("exam_open_new_belt_button"),
                            ) {
                                Text("Train ${exam.targetBeltName} Plan")
                            }
                        }

                        OutlinedButton(
                            onClick = { restartExam() },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("exam_retake_button"),
                        ) {
                            Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Retake Exam")
                        }

                        TextButton(onClick = onBack) {
                            Text("Back to Exam Hub")
                        }
                    }
                }
            }
        }
    }

    // Live 3D Technique Reference Modal for Checklist Self-Evaluation
    inspectingTechnique?.let { tech ->
        Dialog(
            onDismissRequest = { inspectingTechnique = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = DojoNavy,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .widthIn(max = 520.dp),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tech.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Text(
                                text = "${tech.koreanName} · ${tech.side.label} Side",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampionshipGold,
                            )
                        }
                        IconButton(onClick = { inspectingTechnique = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close 3D preview", tint = Color.White)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.1f)
                            .clip(RoundedCornerShape(16.dp)),
                    ) {
                        Taekwondo3DTrainerView(
                            technique = tech.animation,
                            side = tech.side,
                            beltColor = if (exam.beltId == "black") BeltBlack else Color(exam.beltColorHex),
                            isPlaying = true,
                            cycleDurationMs = 2400,
                            showTargetGuides = true,
                            cameraPreset = CameraPreset3D.THREE_QUARTER,
                            onTargetImpact = {
                                dojoSfx.triggerTargetImpact(
                                    technique = tech.animation,
                                    sfxEnabled = soundCuesEnabled,
                                    kiHapEnabled = soundCuesEnabled,
                                )
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Text(
                        text = tech.criteria,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE2E8F0),
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.ExtraBold,
            ),
            color = color,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.7.sp),
            color = Color(0xFF94A3B8),
        )
    }
}

private fun shareExamCertificate(
    context: Context,
    exam: BeltPromotionExam,
    result: BeltExamResultDoc,
    athleteName: String,
) {
    val status = if (result.passed) "PASSED & PROMOTED!" else "Exam Attempt Completed"
    val text = buildString {
        appendLine("Strikers Dojo Tkd — Belt Promotion Exam")
        appendLine("$athleteName · ${exam.beltName} → ${exam.targetBeltName}")
        appendLine("Status: $status")
        appendLine("Quiz: ${result.quizScorePercent}% | Technique: ${result.techniqueScorePercent}% | Total: ${result.combinedScorePercent}%")
        append("Time: ${formatMinuteSecond(result.elapsedSeconds)}")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, "Share Exam Result")) }
}
