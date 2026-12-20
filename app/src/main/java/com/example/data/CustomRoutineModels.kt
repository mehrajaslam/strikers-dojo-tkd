package com.example.data

import java.util.UUID

data class RoutineStep(
    val stepId: String = UUID.randomUUID().toString(),
    val exerciseId: String,
    val reps: Int,
    val durationSec: Int,
)

data class CustomRoutine(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val focusTag: String,
    val accentColorHex: Long,
    val steps: List<RoutineStep>,
    val updatedAtMs: Long = System.currentTimeMillis(),
) {
    val totalDurationSec: Int
        get() = steps.sumOf { it.durationSec.coerceAtLeast(10) }

    val totalReps: Int
        get() = steps.sumOf { it.reps.coerceAtLeast(0) }

    val estimatedCalories: Int
        get() = kotlin.math.round(CalorieEstimator.estimateTotalSessionKcal(toExerciseDefinitions())).toInt()

    fun toExerciseDefinitions(): List<ExerciseDefinition> =
        steps.map { step ->
            val base = TaekwondoCatalog.exerciseById(step.exerciseId)
            base.copy(
                reps = step.reps.coerceIn(5, 200),
                durationSec = step.durationSec.coerceIn(15, 300),
            )
        }

    fun categorySummary(): List<ExerciseCategory> =
        steps.map { TaekwondoCatalog.exerciseById(it.exerciseId).category }.distinct()
}

object CustomRoutineTemplates {

    val focusOptions: List<String> = listOf(
        "Power Kicks",
        "Speed & HIIT",
        "Blocks & Counter",
        "Balance & Form",
        "Mobility Reset",
        "Sparring Combo",
    )

    val accentPalette: List<Long> = listOf(
        0xFF0EA5E9, // Kinetic Cobalt
        0xFFE11D48, // Crimson Strike
        0xFF10B981, // Dojo Emerald
        0xFFF59E0B, // Championship Gold
        0xFF2563EB, // Deep Blue
    )

    val presets: List<CustomRoutine> = listOf(
        CustomRoutine(
            id = "preset_power_kicks",
            name = "Power Kicks Flow",
            focusTag = "Power Kicks",
            accentColorHex = 0xFFE11D48,
            steps = listOf(
                stepFor("guard_bounce_hiit", reps = 40, duration = 45),
                stepFor("front_kick_r", reps = 30, duration = 50),
                stepFor("front_kick_l", reps = 30, duration = 50),
                stepFor("roundhouse_r", reps = 35, duration = 55),
                stepFor("roundhouse_l", reps = 35, duration = 55),
                stepFor("side_kick_r", reps = 25, duration = 60),
                stepFor("side_kick_l", reps = 25, duration = 60),
                stepFor("back_kick_r", reps = 20, duration = 60),
                stepFor("split_stretch_cooldown", reps = 15, duration = 60),
            ),
        ),
        CustomRoutine(
            id = "preset_speed_hiit",
            name = "Speed & Reflex HIIT",
            focusTag = "Speed & HIIT",
            accentColorHex = 0xFF0EA5E9,
            steps = listOf(
                stepFor("guard_bounce_hiit", reps = 60, duration = 45),
                stepFor("straight_punch_r", reps = 40, duration = 45),
                stepFor("straight_punch_l", reps = 40, duration = 45),
                stepFor("roundhouse_r", reps = 30, duration = 45),
                stepFor("roundhouse_l", reps = 30, duration = 45),
                stepFor("hook_punch_r", reps = 30, duration = 45),
                stepFor("crescent_kick_r", reps = 25, duration = 50),
            ),
        ),
        CustomRoutine(
            id = "preset_blocks_counter",
            name = "Blocks & Counter Drills",
            focusTag = "Blocks & Counter",
            accentColorHex = 0xFF10B981,
            steps = listOf(
                stepFor("low_block_l", reps = 25, duration = 45),
                stepFor("low_block_r", reps = 25, duration = 45),
                stepFor("middle_block_l", reps = 25, duration = 45),
                stepFor("high_block_r", reps = 25, duration = 45),
                stepFor("knife_hand_r", reps = 30, duration = 50),
                stepFor("straight_punch_r", reps = 35, duration = 50),
            ),
        ),
    )

    private fun stepFor(exerciseId: String, reps: Int, duration: Int): RoutineStep =
        RoutineStep(
            stepId = "tpl_${exerciseId}_${reps}_$duration",
            exerciseId = exerciseId,
            reps = reps,
            durationSec = duration,
        )

    fun cloneAsCustom(template: CustomRoutine): CustomRoutine =
        template.copy(
            id = UUID.randomUUID().toString(),
            name = "${template.name} Copy",
            steps = template.steps.map { it.copy(stepId = UUID.randomUUID().toString()) },
            updatedAtMs = System.currentTimeMillis(),
        )
}
