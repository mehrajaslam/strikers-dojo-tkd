package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.ai.AthleteMatchup
import com.example.ui.ai.CounterAttackPlay
import com.example.ui.ai.OpponentStance
import com.example.ui.ai.SparringGameplan
import com.example.ui.ai.SparringStyle
import com.example.ui.ai.SparringTacticsViewModel
import com.example.ui.ai.TacticsUiState
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.DojoEmerald
import com.example.ui.theme.DojoNavy
import com.example.ui.theme.DojoSlate
import com.example.ui.theme.KineticCobalt
import com.example.ui.theme.MonoFontFamily
import com.example.ui.trainer.DojoAudioCoach

@Composable
fun SparringTacticsScreen(
    activeBeltName: String,
    voiceCoachEnabled: Boolean,
    onBack: () -> Unit,
    onOpenTargetMap: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    tacticsViewModel: SparringTacticsViewModel = viewModel(),
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val audioCoach = remember { DojoAudioCoach(context) }
    DisposableEffect(Unit) {
        onDispose { audioCoach.release() }
    }

    val uiState by tacticsViewModel.uiState.collectAsStateWithLifecycle()

    var selectedStance by remember { mutableStateOf(OpponentStance.ORTHODOX) }
    var selectedStyle by remember { mutableStateOf(SparringStyle.COUNTER_KICKER) }
    var selectedMatchup by remember { mutableStateOf(AthleteMatchup.MATCHING) }
    var matchNotes by remember { mutableStateOf("") }

    fun triggerGenerate() {
        tacticsViewModel.generateGameplan(
            opponentStance = selectedStance,
            sparringStyle = selectedStyle,
            matchup = selectedMatchup,
            athleteBeltName = activeBeltName,
            notes = matchNotes,
        )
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
                        IconButton(onClick = onBack, modifier = Modifier.testTag("ai_tactics_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                text = "AI Corner Tactics",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "Powered by Gemini · WT counter-attack coach",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = KineticCobalt.copy(alpha = 0.16f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = KineticCobalt, modifier = Modifier.size(14.dp))
                            Text(
                                text = "GEMINI",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp,
                                ),
                                color = KineticCobalt,
                            )
                        }
                    }
                }
            }

            // Hero Config Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = DojoNavy,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .background(Brush.linearGradient(listOf(DojoNavy, Color(0xFF172554), Color(0xFF311042))))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "MATCH SCOUTING PROFILE · ${activeBeltName.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp,
                            ),
                            color = ChampionshipGold,
                        )
                        Text(
                            text = "Pick your opponent’s stance and style to build a tailored counter-attack gameplan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                        )
                        if (onOpenTargetMap != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = onOpenTargetMap,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("tactics_open_target_map_button"),
                            ) {
                                Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = DojoEmerald, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "View 3D Body Target Map",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                }
            }

            // Opponent Stance Picker
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Opponent Stance",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    OpponentStance.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { stance ->
                                val selected = stance == selectedStance
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) KineticCobalt.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) KineticCobalt else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                            shape = RoundedCornerShape(14.dp),
                                        )
                                        .clickable { selectedStance = stance }
                                        .padding(12.dp)
                                        .testTag("tactics_stance_${stance.name.lowercase()}"),
                                ) {
                                    Column {
                                        Text(
                                            text = stance.label,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) KineticCobalt else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = stance.detail,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Opponent Sparring Style Picker
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Opponent Sparring Style",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    SparringStyle.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { style ->
                                val selected = style == selectedStyle
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) CrimsonStrike.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) CrimsonStrike else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                            shape = RoundedCornerShape(14.dp),
                                        )
                                        .clickable { selectedStyle = style }
                                        .padding(12.dp)
                                        .testTag("tactics_style_${style.name.lowercase()}"),
                                ) {
                                    Column {
                                        Text(
                                            text = style.label,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) CrimsonStrike else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = style.detail,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Matchup chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Stance & Reach Matchup",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AthleteMatchup.entries) { matchup ->
                            val selected = matchup == selectedMatchup
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) DojoSlate else MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .border(
                                        1.dp,
                                        if (selected) ChampionshipGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                        RoundedCornerShape(999.dp),
                                    )
                                    .clickable { selectedMatchup = matchup }
                                    .testTag("tactics_matchup_${matchup.name.lowercase()}"),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = matchup.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Optional match observation input
            item {
                OutlinedTextField(
                    value = matchNotes,
                    onValueChange = { if (it.length <= 240) matchNotes = it },
                    label = { Text("Optional Opponent Tell / Notes") },
                    placeholder = { Text("e.g., drops front hand after body kicks") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tactics_notes_input"),
                )
            }

            // Generate CTA
            item {
                val isLoading = uiState is TacticsUiState.Loading
                Button(
                    onClick = { triggerGenerate() },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonStrike),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("tactics_generate_button"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Scouting Counter Tactics…", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generate Counter Gameplan", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }

            // Live State Output
            item {
                AnimatedContent(targetState = uiState, label = "tactics_output") { state ->
                    when (state) {
                        is TacticsUiState.Idle -> {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = KineticCobalt)
                                    Text(
                                        text = "Tap Generate Counter Gameplan to receive custom WT counter-attacks, timing cues, scoring values, and ring footwork advice.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        is TacticsUiState.Loading -> {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = DojoNavy,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CircularProgressIndicator(color = KineticCobalt)
                                    Text(
                                        text = "Analyzing ${selectedStance.label} · ${selectedStyle.label}…",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "Building optimal WT counter timings & ring control plan",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF94A3B8),
                                    )
                                }
                            }
                        }

                        is TacticsUiState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                                        Text(
                                            text = "Could not generate tactics",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                    }
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                    OutlinedButton(
                                        onClick = { triggerGenerate() },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Retry")
                                    }
                                }
                            }
                        }

                        is TacticsUiState.Success -> {
                            GameplanResultView(
                                plan = state.plan,
                                onSpeakPlan = {
                                    val speech = buildString {
                                        append(state.plan.gameplanTitle).append(". ")
                                        append(state.plan.summary).append(" ")
                                        append("Watch out for: ").append(state.plan.keyDangerToAvoid).append(". ")
                                        state.plan.counters.forEachIndexed { idx, c ->
                                            append("Counter ${idx + 1}: ${c.name}. ${c.sequence} ")
                                        }
                                    }
                                    audioCoach.speakCue(speech, enabled = true, speechRate = 0.98f)
                                },
                                onSpeakPlay = { play ->
                                    audioCoach.speakCue(
                                        "${play.name}. When ${play.trigger}, ${play.sequence}",
                                        enabled = true,
                                        speechRate = 0.98f,
                                    )
                                },
                                onRegenerate = { triggerGenerate() },
                                autoSpeakEnabled = voiceCoachEnabled,
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun GameplanResultView(
    plan: SparringGameplan,
    onSpeakPlan: () -> Unit,
    onSpeakPlay: (CounterAttackPlay) -> Unit,
    onRegenerate: () -> Unit,
    autoSpeakEnabled: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Master Gameplan Hero Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = DojoNavy,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(listOf(KineticCobalt, ChampionshipGold)),
                    shape = RoundedCornerShape(24.dp),
                ),
        ) {
            Column(
                modifier = Modifier
                    .background(Brush.linearGradient(listOf(DojoNavy, DojoSlate)))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "CORNER GAMEPLAN",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.1.sp,
                        ),
                        color = ChampionshipGold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = onSpeakPlan, modifier = Modifier.testTag("tactics_speak_plan_button")) {
                            Icon(
                                Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = if (autoSpeakEnabled) "Read gameplan aloud" else "Speak gameplan",
                                tint = KineticCobalt,
                            )
                        }
                        IconButton(onClick = onRegenerate, modifier = Modifier.testTag("tactics_regenerate_button")) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate tactics", tint = Color.White)
                        }
                    }
                }
                Text(
                    text = plan.gameplanTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                )
                Text(
                    text = plan.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFE2E8F0),
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CrimsonStrike.copy(alpha = 0.18f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = Color(0xFFFDA4AF), modifier = Modifier.size(18.dp))
                        Column {
                            Text(
                                text = "Key Danger to Avoid",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFFECDD3),
                            )
                            Text(
                                text = plan.keyDangerToAvoid,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DojoEmerald.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = DojoEmerald, modifier = Modifier.size(18.dp))
                        Column {
                            Text(
                                text = "Ring Control & Footwork",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = DojoEmerald,
                            )
                            Text(
                                text = plan.ringControlTip,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        }

        // Individual Counter-Attack Play Cards
        Text(
            text = "Recommended Counter-Attacks (${plan.counters.size})",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        )

        plan.counters.forEachIndexed { idx, play ->
            CounterAttackCard(
                index = idx + 1,
                play = play,
                onSpeak = { onSpeakPlay(play) },
            )
        }
    }
}

@Composable
private fun CounterAttackCard(
    index: Int,
    play: CounterAttackPlay,
    onSpeak: () -> Unit,
) {
    val riskColor = when (play.riskLevel.lowercase()) {
        "low" -> DojoEmerald
        "high" -> CrimsonStrike
        else -> ChampionshipGold
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(20.dp)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = KineticCobalt.copy(alpha = 0.16f),
                        modifier = Modifier.size(32.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$index",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = KineticCobalt,
                            )
                        }
                    }
                    Column {
                        Text(
                            text = play.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        if (play.koreanName.isNotBlank()) {
                            Text(
                                text = play.koreanName,
                                style = MaterialTheme.typography.labelSmall,
                                color = KineticCobalt,
                            )
                        }
                    }
                }

                IconButton(onClick = onSpeak) {
                    Icon(
                        Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Hear counter instruction",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ChampionshipGold.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = play.scoringPoints,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = ChampionshipGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = riskColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = "${play.riskLevel} Risk",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = riskColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.FlashOn, contentDescription = null, tint = CrimsonStrike, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                Text(
                    text = "Trigger: ${play.trigger}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Text(
                text = play.sequence,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (play.timingTip.isNotBlank()) {
                FilledTonalButton(
                    onClick = onSpeak,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text(
                        text = "Tip: ${play.timingTip}",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                    )
                }
            }
        }
    }
}
