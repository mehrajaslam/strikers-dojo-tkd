package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.KoreanTerm
import com.example.data.KoreanTermCatalog
import com.example.data.KoreanTermCategory
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.DojoEmerald
import com.example.ui.theme.DojoNavy
import com.example.ui.theme.DojoSlate
import com.example.ui.theme.KineticCobalt
import com.example.ui.theme.MonoFontFamily
import com.example.ui.trainer.DojoAudioCoach

@Composable
fun TerminologyDeckScreen(
    masteredTermIds: Set<String>,
    voiceCoachEnabled: Boolean,
    onToggleMastered: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val audioCoach = remember { DojoAudioCoach(context) }
    DisposableEffect(Unit) {
        onDispose { audioCoach.release() }
    }

    var selectedCategory by remember { mutableStateOf<KoreanTermCategory?>(null) }
    var quizMode by remember { mutableStateOf(false) }
    var cardIndex by remember { mutableIntStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }

    // Quiz state
    var quizRound by remember { mutableIntStateOf(0) }
    var quizScore by remember { mutableIntStateOf(0) }
    var selectedAnswerId by remember { mutableStateOf<String?>(null) }

    val deck = remember(selectedCategory) {
        KoreanTermCatalog.byCategory(selectedCategory)
    }
    val safeIndex = cardIndex.coerceIn(0, (deck.size - 1).coerceAtLeast(0))
    val currentCard = deck[safeIndex]

    val quizTarget = remember(deck, quizRound) { deck[quizRound % deck.size] }
    val quizOptions = remember(quizTarget) {
        val distractors = KoreanTermCatalog.terms
            .filter { it.id != quizTarget.id }
            .shuffled()
            .take(3)
        (distractors + quizTarget).shuffled()
    }

    val masteredFraction = (masteredTermIds.size.toFloat() / KoreanTermCatalog.terms.size).coerceIn(0f, 1f)

    fun speakTerm(term: KoreanTerm) {
        audioCoach.speakCue("${term.romanized}. ${term.pronunciationTip}", enabled = true, speechRate = 0.92f)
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
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("terms_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                text = "Korean Command Studio",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "${masteredTermIds.size}/${KoreanTermCatalog.terms.size} terms mastered",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Mode toggle chip (Flashcards vs Quiz)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (quizMode) CrimsonStrike else KineticCobalt,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                quizMode = !quizMode
                                isFlipped = false
                                selectedAnswerId = null
                            }
                            .testTag("terms_mode_toggle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (quizMode) Icons.Rounded.Style else Icons.Rounded.Quiz,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (quizMode) "Deck" else "Quiz",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            // Mastery Progress Bar
            item {
                LinearProgressIndicator(
                    progress = { masteredFraction },
                    color = DojoEmerald,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                )
            }

            // Category Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        CategoryChip(
                            label = "All (${KoreanTermCatalog.terms.size})",
                            selected = selectedCategory == null,
                            onClick = {
                                selectedCategory = null
                                cardIndex = 0
                                isFlipped = false
                                selectedAnswerId = null
                            },
                        )
                    }
                    items(KoreanTermCategory.entries) { cat ->
                        CategoryChip(
                            label = cat.label,
                            selected = selectedCategory == cat,
                            onClick = {
                                selectedCategory = cat
                                cardIndex = 0
                                isFlipped = false
                                selectedAnswerId = null
                            },
                        )
                    }
                }
            }

            if (!quizMode) {
                // Interactive 3D Flip Flashcard
                item {
                    val isMastered = currentCard.id in masteredTermIds
                    FlipFlashcard(
                        term = currentCard,
                        isFlipped = isFlipped,
                        isMastered = isMastered,
                        onFlip = { isFlipped = !isFlipped },
                        onSpeak = { speakTerm(currentCard) },
                    )
                }

                // Controls row
                item {
                    val isMastered = currentCard.id in masteredTermIds
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = {
                                cardIndex = if (safeIndex == 0) deck.lastIndex else safeIndex - 1
                                isFlipped = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp).testTag("terms_prev_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous")
                        }
                        Button(
                            onClick = { onToggleMastered(currentCard.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isMastered) DojoEmerald else KineticCobalt,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("terms_mastered_button"),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isMastered) "Mastered!" else "Mark Mastered")
                        }
                        OutlinedButton(
                            onClick = {
                                cardIndex = (safeIndex + 1) % deck.size
                                isFlipped = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp).testTag("terms_next_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next")
                        }
                    }
                }

                // Counter + quick list preview
                item {
                    Text(
                        text = "Card ${safeIndex + 1} of ${deck.size} · Tap card to flip",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                items(deck, key = { it.id }) { item ->
                    val active = item.id == currentCard.id
                    val mastered = item.id in masteredTermIds
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) KineticCobalt.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (active) 1.5.dp else 0.dp,
                                color = if (active) KineticCobalt else Color.Transparent,
                                shape = RoundedCornerShape(14.dp),
                            )
                            .clickable {
                                cardIndex = deck.indexOf(item).coerceAtLeast(0)
                                isFlipped = false
                                if (voiceCoachEnabled) speakTerm(item)
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = item.romanized,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = item.hangul,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KineticCobalt,
                                    )
                                }
                                Text(
                                    text = item.english,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (mastered) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Mastered", tint = DojoEmerald, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            } else {
                // Interactive Audio Speed Quiz Mode
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = DojoNavy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .background(Brush.linearGradient(listOf(DojoNavy, DojoSlate)))
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "SPEED QUIZ · Q${quizRound + 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                    ),
                                    color = ChampionshipGold,
                                )
                                Text(
                                    text = "Score: $quizScore",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = DojoEmerald,
                                )
                            }
                            Text(
                                text = quizTarget.hangul,
                                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Text(
                                text = quizTarget.romanized,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = KineticCobalt,
                            )
                            FilledTonalButton(
                                onClick = { speakTerm(quizTarget) },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pronounce")
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        quizOptions.forEach { opt ->
                            val answered = selectedAnswerId != null
                            val isSelected = selectedAnswerId == opt.id
                            val isCorrect = opt.id == quizTarget.id
                            val bgColor = when {
                                answered && isCorrect -> DojoEmerald.copy(alpha = 0.2f)
                                answered && isSelected && !isCorrect -> CrimsonStrike.copy(alpha = 0.2f)
                                else -> MaterialTheme.colorScheme.surface
                            }
                            val borderColor = when {
                                answered && isCorrect -> DojoEmerald
                                answered && isSelected && !isCorrect -> CrimsonStrike
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = bgColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.5.dp, borderColor, RoundedCornerShape(16.dp))
                                    .clickable(enabled = !answered) {
                                        selectedAnswerId = opt.id
                                        if (isCorrect) {
                                            quizScore++
                                            if (opt.id !in masteredTermIds) onToggleMastered(opt.id)
                                        }
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = opt.english,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    if (answered && isCorrect) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = DojoEmerald)
                                    }
                                }
                            }
                        }
                    }
                }

                if (selectedAnswerId != null) {
                    item {
                        Button(
                            onClick = {
                                selectedAnswerId = null
                                quizRound++
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonStrike),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            Text("Next Question")
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun FlipFlashcard(
    term: KoreanTerm,
    isFlipped: Boolean,
    isMastered: Boolean,
    onFlip: () -> Unit,
    onSpeak: () -> Unit,
) {
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "card_flip",
    )
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = DojoNavy,
        tonalElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            }
            .clip(RoundedCornerShape(28.dp))
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    listOf(
                        if (isMastered) DojoEmerald else KineticCobalt,
                        ChampionshipGold.copy(alpha = 0.7f),
                    )
                ),
                shape = RoundedCornerShape(28.dp),
            )
            .clickable(onClick = onFlip)
            .testTag("terms_flashcard"),
    ) {
        if (rotation <= 90f) {
            // FRONT: Korean Hangul + Romanized + Listen
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(DojoNavy, DojoSlate, Color(0xFF0E2A47))))
                    .padding(24.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = KineticCobalt.copy(alpha = 0.22f),
                    modifier = Modifier.align(Alignment.TopStart),
                ) {
                    Text(
                        text = term.category.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp),
                        color = KineticCobalt,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }

                IconButton(
                    onClick = onSpeak,
                    modifier = Modifier.align(Alignment.TopEnd).testTag("terms_speak_button"),
                ) {
                    Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.14f), modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Pronounce term", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = term.hangul,
                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = term.romanized,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = ChampionshipGold,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "/ ${term.pronunciationTip} /",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                        color = Color(0xFFCBD5E1),
                    )
                }

                Row(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(16.dp))
                    Text(
                        text = "Tap to reveal English meaning",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A3B8),
                    )
                }
            }
        } else {
            // BACK: English Meaning + Dojo Coaching Tip (counter-rotated for readable text)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f }
                    .background(Brush.linearGradient(listOf(Color(0xFF0C3B5E), DojoNavy)))
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "MEANING",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp),
                        color = DojoEmerald,
                    )
                    Text(
                        text = term.english,
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = term.usageNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFE2E8F0),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${term.romanized} · ${term.hangul}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = ChampionshipGold,
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) KineticCobalt else MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(999.dp))
            .border(
                width = 1.dp,
                color = if (selected) KineticCobalt else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(999.dp),
            )
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
