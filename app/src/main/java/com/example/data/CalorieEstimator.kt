package com.example.data

import kotlin.math.roundToInt

enum class BurnIntensity(val label: String) {
    RECOVERY("RECOVERY"),
    MODERATE("MODERATE"),
    VIGOROUS("VIGOROUS"),
    PEAK("PEAK BURN"),
}

/**
 * Estimates Taekwondo energy expenditure using standard MET-based sports formulas:
 *   kcal/min = MET * bodyWeightKg * 3.5 / 200.0
 */
object CalorieEstimator {

    const val DEFAULT_WEIGHT_KG = 70.0
    private const val REST_MET = 1.8

    fun baseMetFor(technique: AnimationTechnique): Double = when (technique) {
        AnimationTechnique.AXE_KICK -> 11.5
        AnimationTechnique.BACK_KICK -> 11.2
        AnimationTechnique.SIDE_KICK -> 10.5
        AnimationTechnique.ROUNDHOUSE_KICK -> 10.2
        AnimationTechnique.CRESCENT_KICK -> 9.4
        AnimationTechnique.FRONT_KICK -> 9.2
        AnimationTechnique.GUARD_BOUNCE -> 8.8
        AnimationTechnique.HOOK_PUNCH -> 8.4
        AnimationTechnique.STRAIGHT_PUNCH -> 7.8
        AnimationTechnique.KNIFE_HAND_STRIKE -> 7.4
        AnimationTechnique.HIGH_BLOCK -> 6.4
        AnimationTechnique.MIDDLE_BLOCK -> 6.2
        AnimationTechnique.LOW_BLOCK -> 6.0
        AnimationTechnique.SPLIT_STRETCH -> 3.5
    }

    fun levelMultiplier(level: ExerciseLevel): Double = when (level) {
        ExerciseLevel.EASY -> 0.95
        ExerciseLevel.MEDIUM -> 1.00
        ExerciseLevel.HARD -> 1.12
    }

    fun tempoMultiplier(tempoMs: Int?): Double = when {
        tempoMs == null -> 1.0
        tempoMs >= 2400 -> 0.88
        tempoMs < 1500 -> 1.15
        else -> 1.0
    }

    fun effectiveMet(
        exercise: ExerciseDefinition,
        tempoMs: Int? = null,
    ): Double {
        val raw = baseMetFor(exercise.animation) * levelMultiplier(exercise.level) * tempoMultiplier(tempoMs)
        return raw.coerceIn(2.5, 15.0)
    }

    fun intensityFor(met: Double): BurnIntensity = when {
        met >= 10.0 -> BurnIntensity.PEAK
        met >= 8.0 -> BurnIntensity.VIGOROUS
        met >= 5.0 -> BurnIntensity.MODERATE
        else -> BurnIntensity.RECOVERY
    }

    fun kcalPerMinute(
        met: Double,
        weightKg: Double = DEFAULT_WEIGHT_KG,
    ): Double = (met * weightKg * 3.5) / 200.0

    fun kcalPerMinute(
        exercise: ExerciseDefinition,
        tempoMs: Int? = null,
        weightKg: Double = DEFAULT_WEIGHT_KG,
    ): Double = kcalPerMinute(effectiveMet(exercise, tempoMs), weightKg)

    fun kcalPerSecond(
        exercise: ExerciseDefinition,
        tempoMs: Int? = null,
        weightKg: Double = DEFAULT_WEIGHT_KG,
    ): Double = kcalPerMinute(exercise, tempoMs, weightKg) / 60.0

    fun restKcalPerSecond(weightKg: Double = DEFAULT_WEIGHT_KG): Double =
        kcalPerMinute(REST_MET, weightKg) / 60.0

    fun estimateExerciseKcal(
        exercise: ExerciseDefinition,
        durationSec: Int = exercise.durationSec,
        tempoMs: Int? = null,
        weightKg: Double = DEFAULT_WEIGHT_KG,
    ): Double {
        val safeSec = durationSec.coerceAtLeast(0)
        return kcalPerSecond(exercise, tempoMs, weightKg) * safeSec
    }

    fun estimateTotalSessionKcal(
        exercises: List<ExerciseDefinition>,
        includeRestSecondsPerGap: Int = 15,
        weightKg: Double = DEFAULT_WEIGHT_KG,
    ): Double {
        if (exercises.isEmpty()) return 0.0
        val activeSum = exercises.sumOf { estimateExerciseKcal(it, it.durationSec, null, weightKg) }
        val restSum = ((exercises.size - 1).coerceAtLeast(0) * includeRestSecondsPerGap) * restKcalPerSecond(weightKg)
        return activeSum + restSum
    }

    fun formatLiveKcal(kcal: Double): String = "%.1f".format(kcal.coerceAtLeast(0.0))

    fun formatWholeKcal(kcal: Double): String = "${kcal.coerceAtLeast(0.0).roundToInt()}"
}
