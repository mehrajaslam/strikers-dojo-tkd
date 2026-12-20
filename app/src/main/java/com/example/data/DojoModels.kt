package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ExerciseCategory(val label: String) {
    KICKS("Kicks"),
    PUNCHES("Punches"),
    BLOCKS("Blocks"),
    STRIKES("Strikes"),
    STANCES("Stances"),
    STRETCH("Flexibility"),
}

enum class ExerciseSide(val label: String) {
    RIGHT("Right"),
    LEFT("Left"),
    BOTH("Both"),
}

enum class ExerciseLevel(val label: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard"),
}

enum class AnimationTechnique {
    BACK_KICK,
    SIDE_KICK,
    ROUNDHOUSE_KICK,
    FRONT_KICK,
    AXE_KICK,
    CRESCENT_KICK,
    STRAIGHT_PUNCH,
    HOOK_PUNCH,
    LOW_BLOCK,
    HIGH_BLOCK,
    MIDDLE_BLOCK,
    KNIFE_HAND_STRIKE,
    GUARD_BOUNCE,
    SPLIT_STRETCH,
}

data class BeltProgram(
    val id: String,
    val name: String,
    val rankLabel: String,
    val order: Int,
    val isAdvanced: Boolean,
    val totalDays: Int,
    val exercisesPerDay: Int,
    val dayDurationMinutes: Int,
    val totalDurationFormatted: String,
    val totalExercises: Int,
    val description: String,
    val accentColorHex: Long,
    val beltColorHex: Long,
    val hasDobokBanner: Boolean,
)

data class ExerciseDefinition(
    val id: String,
    val name: String,
    val koreanName: String,
    val side: ExerciseSide,
    val category: ExerciseCategory,
    val level: ExerciseLevel,
    val target: String,
    val reps: Int,
    val durationSec: Int,
    val animation: AnimationTechnique,
    val description: String,
    val steps: List<String>,
    val equipmentNeeded: Boolean = false,
)

data class DayPlan(
    val beltId: String,
    val dayNumber: Int,
    val title: String,
    val focusTag: String,
    val durationSec: Int,
    val exerciseCount: Int,
    val exercises: List<ExerciseDefinition>,
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "Dojo Athlete",
    val activeBeltId: String = "white",
    val dailyGoalMinutes: Long = 30L,
    val streakDays: Long = 0L,
    val totalMinutesTrained: Long = 0L,
    val totalExercisesCompleted: Long = 0L,
    val voiceCoachEnabled: Boolean = true,
    val soundCuesEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DayProgressDoc(
    @DocumentId val id: String = "",
    val beltId: String = "white",
    val dayNumber: Long = 1L,
    val completedCount: Long = 0L,
    val totalExercises: Long = 1L,
    val progressPercent: Long = 0L,
    val elapsedSeconds: Long = 0L,
    val lastExerciseIndex: Long = 0L,
    @ServerTimestamp val completedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WorkoutLogDoc(
    @DocumentId val id: String = "",
    val beltId: String = "white",
    val dayNumber: Long = 0L,
    val sessionTitle: String = "",
    val durationSeconds: Long = 1L,
    val exercisesCompleted: Long = 1L,
    val repsCompleted: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

fun formatDurationColon(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val h = safe / 3600
    val m = (safe % 3600) / 60
    val s = safe % 60
    return "%02d:%02d:%02d".format(h, m, s)
}

fun formatDurationCompact(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val m = safe / 60
    val s = safe % 60
    return "${m}m:${"%02d".format(s)}s"
}

fun progressDocId(beltId: String, dayNumber: Int): String = "${beltId}_day_${dayNumber}"
