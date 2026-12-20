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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ExerciseCategory
import com.example.data.ExerciseDefinition
import com.example.data.ExerciseSide
import com.example.data.TaekwondoCatalog
import com.example.ui.theme.BeltBlack
import com.example.ui.theme.CrimsonStrike
import com.example.ui.trainer.TechniqueThumbnailCanvas

@Composable
fun ExercisesLibraryScreen(
    onOpenExercise: (ExerciseDefinition) -> Unit,
    savedRoutinesCount: Int = 0,
    onOpenRoutinesHub: () -> Unit = {},
    onCreateRoutine: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ExerciseCategory?>(null) }
    var selectedSide by remember { mutableStateOf<ExerciseSide?>(null) }

    val filteredExercises by remember {
        derivedStateOf {
            TaekwondoCatalog.exercises.filter { ex ->
                val matchesQuery = searchQuery.isBlank() ||
                    ex.name.contains(searchQuery, ignoreCase = true) ||
                    ex.koreanName.contains(searchQuery, ignoreCase = true) ||
                    ex.category.label.contains(searchQuery, ignoreCase = true)
                val matchesCategory = selectedCategory == null || ex.category == selectedCategory
                val matchesSide = selectedSide == null || ex.side == selectedSide || ex.side == ExerciseSide.BOTH
                matchesQuery && matchesCategory && matchesSide
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Column {
                    Text(
                        text = "Exercises Library",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${TaekwondoCatalog.exercises.size} animated techniques · Left & Right drills · No equipment",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    CustomRoutinesEntryCard(
                        savedCount = savedRoutinesCount,
                        onOpenHub = onOpenRoutinesHub,
                        onCreateNew = onCreateRoutine,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.search_exercises_hint)) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("exercises_search_input"),
                    )
                }
            }

            // Category Filter Chips
            item {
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
            }

            // Side Filter Chips (Left / Right per PRD FR4)
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedSide == null,
                        onClick = { selectedSide = null },
                        label = { Text("Both Sides") },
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
            }

            if (filteredExercises.isEmpty()) {
                item {
                    DojoEmptyState(
                        title = stringResource(R.string.empty_exercises_title),
                        body = stringResource(R.string.empty_exercises_body),
                    )
                }
            } else {
                items(filteredExercises, key = { it.id }) { exercise ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onOpenExercise(exercise) }
                            .testTag("library_exercise_${exercise.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TechniqueThumbnailCanvas(
                                technique = exercise.animation,
                                side = exercise.side,
                                beltColor = BeltBlack,
                                modifier = Modifier
                                    .size(width = 82.dp, height = 60.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = exercise.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${exercise.koreanName} · ${exercise.level.label} · ${exercise.target}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "${exercise.reps} reps · ${exercise.durationSec}s · No equipment",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.PlayCircle,
                                contentDescription = "Practice ${exercise.name}",
                                tint = CrimsonStrike,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
