package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CalorieEstimator
import com.example.data.CustomRoutine
import com.example.data.CustomRoutineTemplates
import com.example.data.ExerciseCategory
import com.example.data.ExerciseDefinition
import com.example.data.ExerciseSide
import com.example.data.RoutineStep
import com.example.data.TaekwondoCatalog
import com.example.data.formatDurationCompact
import com.example.ui.theme.BeltBlack
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.DojoEmerald
import com.example.ui.theme.KineticCobalt
import com.example.ui.theme.MonoFontFamily
import com.example.ui.trainer.TechniqueThumbnailCanvas
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomRoutineBuilderScreen(
    initialRoutine: CustomRoutine?,
    onBack: () -> Unit,
    onSaveRoutine: (CustomRoutine) -> Unit,
    onSaveAndStart: (CustomRoutine) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val isEditing = initialRoutine != null
    var routineName by remember(initialRoutine?.id) {
        mutableStateOf(initialRoutine?.name ?: "")
    }
    var focusTag by remember(initialRoutine?.id) {
        mutableStateOf(initialRoutine?.focusTag ?: CustomRoutineTemplates.focusOptions.first())
    }
    var accentHex by remember(initialRoutine?.id) {
        mutableLongStateOf(initialRoutine?.accentColorHex ?: CustomRoutineTemplates.accentPalette.first())
    }
    val steps = remember(initialRoutine?.id) {
        mutableStateListOf<RoutineStep>().apply {
            if (initialRoutine != null) {
                addAll(initialRoutine.steps)
            } else {
                // Start fresh with a thoughtful warm-up anchor so new users see how sequencing works
                val warmup = TaekwondoCatalog.exerciseById("guard_bounce_hiit")
                add(RoutineStep(exerciseId = warmup.id, reps = warmup.reps, durationSec = 45))
            }
        }
    }

    var validationError by remember { mutableStateOf<String?>(null) }
    var showPickerSheet by remember { mutableStateOf(false) }

    val totalDurationSec by remember {
        derivedStateOf { steps.sumOf { it.durationSec } }
    }
    val totalReps by remember {
        derivedStateOf { steps.sumOf { it.reps } }
    }
    val estimatedTotalKcal by remember {
        derivedStateOf {
            val defs = steps.map { st ->
                TaekwondoCatalog.exerciseById(st.exerciseId).copy(reps = st.reps, durationSec = st.durationSec)
            }
            kotlin.math.round(CalorieEstimator.estimateTotalSessionKcal(defs)).toInt()
        }
    }
    val selectedCounts by remember {
        derivedStateOf {
            steps.groupingBy { it.exerciseId }.eachCount()
        }
    }

    val accentColor = Color(accentHex)

    fun buildRoutine(): CustomRoutine? {
        val trimmedName = routineName.trim()
        if (trimmedName.isBlank()) {
            validationError = "Please enter a name for your routine."
            return null
        }
        if (steps.isEmpty()) {
            validationError = "Add at least one Taekwondo technique to your sequence."
            return null
        }
        validationError = null
        return CustomRoutine(
            id = initialRoutine?.id ?: UUID.randomUUID().toString(),
            name = trimmedName,
            focusTag = focusTag,
            accentColorHex = accentHex,
            steps = steps.toList(),
            updatedAtMs = System.currentTimeMillis(),
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = if (isEditing) "Edit Routine" else "New Routine",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("builder_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = { buildRoutine()?.let(onSaveRoutine) },
                        modifier = Modifier.testTag("builder_save_button"),
                    ) {
                        Text(
                            text = "Save",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = KineticCobalt,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { showPickerSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("builder_add_technique_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Add Move")
                    }

                    Button(
                        onClick = { buildRoutine()?.let(onSaveAndStart) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("builder_save_and_start_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save & Start")
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Routine Name, Focus & Color Card
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = routineName,
                                onValueChange = {
                                    routineName = it.take(60)
                                    if (validationError != null) validationError = null
                                },
                                label = { Text("Routine Name") },
                                placeholder = { Text("e.g., Morning High Kicks") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("builder_name_input"),
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Focus Tag",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(CustomRoutineTemplates.focusOptions) { option ->
                                        FilterChip(
                                            selected = focusTag == option,
                                            onClick = { focusTag = option },
                                            label = { Text(option) },
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Accent Color",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CustomRoutineTemplates.accentPalette.forEach { hex ->
                                        val selected = hex == accentHex
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable { accentHex = hex }
                                                .testTag("builder_color_$hex"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(hex))
                                                    .then(
                                                        if (selected) {
                                                            Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                                        } else Modifier
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "Selected color",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp),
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

                // Validation Error Banner
                validationError?.let { error ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CrimsonStrike.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = CrimsonStrike,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }
                }

                // Live Summary Strip
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BuilderSummaryStat("Moves", "${steps.size}", accentColor, Modifier.weight(1f))
                        BuilderSummaryStat("Time", formatDurationCompact(totalDurationSec), KineticCobalt, Modifier.weight(1f))
                        BuilderSummaryStat("Reps", "$totalReps", DojoEmerald, Modifier.weight(1f))
                        BuilderSummaryStat("Est. kcal", "~$estimatedTotalKcal", ChampionshipGold, Modifier.weight(1f))
                    }
                }

                // Sequence Section Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Technique Sequence",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "Use arrows to reorder · tune reps & time per move",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (steps.isEmpty()) {
                    item {
                        DojoEmptyState(
                            title = "Your sequence is empty",
                            body = "Tap Add Move below to choose kicks, punches, blocks, strikes, or stretches.",
                        )
                    }
                } else {
                    itemsIndexed(steps, key = { _, step -> step.stepId }) { index, step ->
                        val exercise = TaekwondoCatalog.exerciseById(step.exerciseId)
                        SequenceStepCard(
                            orderNumber = index + 1,
                            exercise = exercise,
                            step = step,
                            accentColor = accentColor,
                            canMoveUp = index > 0,
                            canMoveDown = index < steps.lastIndex,
                            onMoveUp = {
                                if (index > 0) {
                                    val moved = steps.removeAt(index)
                                    steps.add(index - 1, moved)
                                }
                            },
                            onMoveDown = {
                                if (index < steps.lastIndex) {
                                    val moved = steps.removeAt(index)
                                    steps.add(index + 1, moved)
                                }
                            },
                            onRepsDelta = { delta ->
                                val nextReps = (step.reps + delta).coerceIn(5, 200)
                                steps[index] = step.copy(reps = nextReps)
                            },
                            onDurationDelta = { delta ->
                                val nextSec = (step.durationSec + delta).coerceIn(15, 300)
                                steps[index] = step.copy(durationSec = nextSec)
                            },
                            onDuplicate = {
                                steps.add(
                                    index + 1,
                                    step.copy(stepId = UUID.randomUUID().toString()),
                                )
                            },
                            onRemove = {
                                steps.removeAt(index)
                            },
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (showPickerSheet) {
        TechniquePickerSheet(
            addedCounts = selectedCounts,
            accentColor = accentColor,
            onDismiss = { showPickerSheet = false },
            onPickExercise = { exercise ->
                steps.add(
                    RoutineStep(
                        stepId = UUID.randomUUID().toString(),
                        exerciseId = exercise.id,
                        reps = exercise.reps.coerceIn(10, 60),
                        durationSec = exercise.durationSec.coerceIn(30, 90),
                    )
                )
                if (validationError != null) validationError = null
            },
        )
    }
}

@Composable
private fun SequenceStepCard(
    orderNumber: Int,
    exercise: ExerciseDefinition,
    step: RoutineStep,
    accentColor: Color,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRepsDelta: (Int) -> Unit,
    onDurationDelta: (Int) -> Unit,
    onDuplicate: () -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
            .testTag("sequence_step_${step.stepId}"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "%02d".format(orderNumber),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = accentColor,
                    )
                }

                TechniqueThumbnailCanvas(
                    technique = exercise.animation,
                    side = exercise.side,
                    beltColor = BeltBlack,
                    modifier = Modifier
                        .size(width = 64.dp, height = 48.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )

                Column(modifier = Modifier.weight(1f)) {
                    val stepKcal = remember(exercise.id, step.durationSec) {
                        CalorieEstimator.formatWholeKcal(
                            CalorieEstimator.estimateExerciseKcal(exercise, step.durationSec)
                        )
                    }
                    val stepIntensity = remember(exercise.id) {
                        CalorieEstimator.intensityFor(CalorieEstimator.effectiveMet(exercise))
                    }
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        text = "${exercise.koreanName} · ${exercise.side.label} · ~$stepKcal kcal (${stepIntensity.label.lowercase().replaceFirstChar { it.uppercase() }})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            // Stepper Controls Row (Reps & Duration)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StepValueControl(
                    label = "Reps",
                    valueText = "${step.reps}",
                    onMinus = { onRepsDelta(-5) },
                    onPlus = { onRepsDelta(5) },
                    modifier = Modifier.weight(1f),
                )
                StepValueControl(
                    label = "Time",
                    valueText = "${step.durationSec}s",
                    onMinus = { onDurationDelta(-10) },
                    onPlus = { onDurationDelta(10) },
                    modifier = Modifier.weight(1f),
                )
            }

            // Reorder, Duplicate & Remove Action Row (48.dp touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = canMoveUp,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = "Move up",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = canMoveDown,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = "Move down",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Row {
                    IconButton(onClick = onDuplicate) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Duplicate move",
                            tint = KineticCobalt,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(onClick = onRemove) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove move",
                            tint = CrimsonStrike,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepValueControl(
    label: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(onClick = onMinus) {
            Icon(
                imageVector = Icons.Rounded.Remove,
                contentDescription = "Decrease $label",
                modifier = Modifier.size(18.dp),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onPlus) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Increase $label",
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun BuilderSummaryStat(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(14.dp)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TechniquePickerSheet(
    addedCounts: Map<String, Int>,
    accentColor: Color,
    onDismiss: () -> Unit,
    onPickExercise: (ExerciseDefinition) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ExerciseCategory?>(null) }
    var selectedSide by remember { mutableStateOf<ExerciseSide?>(null) }

    val filtered by remember {
        derivedStateOf {
            TaekwondoCatalog.exercises.filter { ex ->
                val matchesQ = query.isBlank() ||
                    ex.name.contains(query, ignoreCase = true) ||
                    ex.koreanName.contains(query, ignoreCase = true) ||
                    ex.category.label.contains(query, ignoreCase = true)
                val matchesCat = selectedCategory == null || ex.category == selectedCategory
                val matchesSide = selectedSide == null || ex.side == selectedSide || ex.side == ExerciseSide.BOTH
                matchesQ && matchesCat && matchesSide
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Add Techniques",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "Tap any move to append it to your sequence.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text("Done", fontWeight = FontWeight.Bold, color = KineticCobalt)
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search kicks, punches, Korean name...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("picker_search_input"),
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All") },
                    )
                }
                items(ExerciseCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.label) },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedSide == null,
                    onClick = { selectedSide = null },
                    label = { Text("Both") },
                )
                FilterChip(
                    selected = selectedSide == ExerciseSide.RIGHT,
                    onClick = { selectedSide = ExerciseSide.RIGHT },
                    label = { Text("Right") },
                )
                FilterChip(
                    selected = selectedSide == ExerciseSide.LEFT,
                    onClick = { selectedSide = ExerciseSide.LEFT },
                    label = { Text("Left") },
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(filtered, key = { it.id }) { ex ->
                    val count = addedCounts[ex.id] ?: 0
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onPickExercise(ex) }
                            .testTag("picker_item_${ex.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            TechniqueThumbnailCanvas(
                                technique = ex.animation,
                                side = ex.side,
                                beltColor = BeltBlack,
                                modifier = Modifier
                                    .size(width = 64.dp, height = 48.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ex.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                )
                                Text(
                                    text = "${ex.koreanName} · ${ex.reps} reps · ${ex.durationSec}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (count > 0) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = DojoEmerald.copy(alpha = 0.16f),
                                ) {
                                    Text(
                                        text = "x$count",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = DojoEmerald,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = accentColor,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add ${ex.name}",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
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
