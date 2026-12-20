package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import java.util.UUID

private val Context.dojoDataStore: DataStore<Preferences> by preferencesDataStore(name = "strikers_dojo_local")

class LocalDojoStore(private val context: Context) {

    val profileFlow: Flow<UserProfile> = context.dojoDataStore.data.map { prefs ->
        UserProfile(
            userId = LOCAL_USER_ID,
            displayName = prefs[KEY_DISPLAY_NAME] ?: DEFAULT_DISPLAY_NAME,
            activeBeltId = prefs[KEY_ACTIVE_BELT_ID] ?: DEFAULT_BELT_ID,
            dailyGoalMinutes = prefs[KEY_DAILY_GOAL_MINUTES]?.toLong() ?: 30L,
            streakDays = prefs[KEY_STREAK_DAYS] ?: 1L,
            totalMinutesTrained = prefs[KEY_TOTAL_MINUTES] ?: 0L,
            totalExercisesCompleted = prefs[KEY_TOTAL_EXERCISES] ?: 0L,
            voiceCoachEnabled = prefs[KEY_VOICE_COACH] ?: true,
            soundCuesEnabled = prefs[KEY_SOUND_CUES] ?: true,
            hapticsEnabled = prefs[KEY_HAPTICS_ENABLED] ?: true,
        )
    }

    val dayProgressFlow: Flow<Map<String, DayProgressDoc>> = context.dojoDataStore.data.map { prefs ->
        parseDayProgressMap(prefs[KEY_DAY_PROGRESS_JSON].orEmpty())
    }

    val workoutLogsFlow: Flow<List<WorkoutLogDoc>> = context.dojoDataStore.data.map { prefs ->
        parseWorkoutLogs(prefs[KEY_WORKOUT_LOGS_JSON].orEmpty())
    }

    val examResultsFlow: Flow<Map<String, BeltExamResultDoc>> = context.dojoDataStore.data.map { prefs ->
        parseExamResults(prefs[KEY_EXAM_RESULTS_JSON].orEmpty())
    }

    val customRoutinesFlow: Flow<List<CustomRoutine>> = context.dojoDataStore.data.map { prefs ->
        parseCustomRoutines(prefs[KEY_CUSTOM_ROUTINES_JSON].orEmpty())
    }

    val advancedStatsFlow: Flow<AdvancedDojoStats> = context.dojoDataStore.data.map { prefs ->
        AdvancedDojoStats(
            bestReactionMs = prefs[KEY_BEST_REACTION_MS] ?: 0,
            bestComboStreak = prefs[KEY_BEST_COMBO_STREAK] ?: 0,
            totalReactionDrills = prefs[KEY_TOTAL_REACTION_DRILLS] ?: 0,
            masteredTermIds = parseMasteredTermIds(prefs[KEY_MASTERED_TERMS_JSON].orEmpty()),
            bestPeakG = prefs[KEY_BEST_PEAK_G] ?: 0f,
            bestStrikeSpeedKmh = prefs[KEY_BEST_STRIKE_SPEED_KMH] ?: 0f,
            bestPowerScore = prefs[KEY_BEST_POWER_SCORE] ?: 0,
            totalBagStrikes = prefs[KEY_TOTAL_BAG_STRIKES] ?: 0,
        )
    }

    suspend fun updateActiveBelt(beltId: String) {
        require(TaekwondoCatalog.belts.any { it.id == beltId }) { "Unsupported belt ID." }
        context.dojoDataStore.edit { prefs ->
            prefs[KEY_ACTIVE_BELT_ID] = beltId
        }
    }

    suspend fun updatePreferences(
        displayName: String,
        dailyGoalMinutes: Int,
        voiceCoachEnabled: Boolean,
        soundCuesEnabled: Boolean,
        hapticsEnabled: Boolean = true,
    ) {
        val safeName = displayName.trim().ifBlank { DEFAULT_DISPLAY_NAME }.take(60)
        val safeGoal = dailyGoalMinutes.coerceIn(5, 180)
        context.dojoDataStore.edit { prefs ->
            prefs[KEY_DISPLAY_NAME] = safeName
            prefs[KEY_DAILY_GOAL_MINUTES] = safeGoal
            prefs[KEY_VOICE_COACH] = voiceCoachEnabled
            prefs[KEY_SOUND_CUES] = soundCuesEnabled
            prefs[KEY_HAPTICS_ENABLED] = hapticsEnabled
        }
    }

    suspend fun saveDayProgress(
        beltId: String,
        dayNumber: Int,
        completedCount: Int,
        totalExercises: Int,
        elapsedSeconds: Int,
        lastExerciseIndex: Int,
    ) {
        require(TaekwondoCatalog.belts.any { it.id == beltId }) { "Unsupported belt ID." }
        require(dayNumber in 1..30) { "Day number out of bounds." }

        val safeTotal = totalExercises.coerceIn(1, 60)
        val safeCompleted = completedCount.coerceIn(0, safeTotal)
        val safePercent = ((safeCompleted * 100) / safeTotal).coerceIn(0, 100)
        val safeElapsed = elapsedSeconds.coerceIn(0, 36000)
        val safeIndex = lastExerciseIndex.coerceIn(0, safeTotal)
        val docId = progressDocId(beltId, dayNumber)
        val nowMillis = System.currentTimeMillis()
        val nowTimestamp = Timestamp(Date(nowMillis))

        context.dojoDataStore.edit { prefs ->
            val map = parseDayProgressMap(prefs[KEY_DAY_PROGRESS_JSON].orEmpty()).toMutableMap()
            val existing = map[docId]
            map[docId] = DayProgressDoc(
                id = docId,
                beltId = beltId,
                dayNumber = dayNumber.toLong(),
                completedCount = safeCompleted.toLong(),
                totalExercises = safeTotal.toLong(),
                progressPercent = safePercent.toLong(),
                elapsedSeconds = safeElapsed.toLong(),
                lastExerciseIndex = safeIndex.toLong(),
                completedAt = if (safePercent == 100) nowTimestamp else existing?.completedAt,
                createdAt = existing?.createdAt ?: nowTimestamp,
                updatedAt = nowTimestamp,
            )
            prefs[KEY_DAY_PROGRESS_JSON] = serializeDayProgressMap(map)
        }
    }

    suspend fun logCompletedSession(
        beltId: String,
        dayNumber: Int,
        sessionTitle: String,
        durationSeconds: Int,
        exercisesCompleted: Int,
        repsCompleted: Int,
    ) {
        val safeDuration = durationSeconds.coerceIn(1, 36000)
        val safeExercises = exercisesCompleted.coerceIn(1, 100)
        val safeReps = repsCompleted.coerceIn(0, 5000)
        val safeTitle = sessionTitle.trim().ifBlank { "Training Session" }.take(80)
        val minsDelta = (safeDuration / 60).coerceAtLeast(1).toLong()
        val nowMillis = System.currentTimeMillis()
        val todayEpochDay = nowMillis / MILLIS_PER_DAY

        context.dojoDataStore.edit { prefs ->
            val currentLogs = parseWorkoutLogs(prefs[KEY_WORKOUT_LOGS_JSON].orEmpty()).toMutableList()
            currentLogs.add(
                0,
                WorkoutLogDoc(
                    id = UUID.randomUUID().toString(),
                    beltId = beltId,
                    dayNumber = dayNumber.coerceIn(0, 30).toLong(),
                    sessionTitle = safeTitle,
                    durationSeconds = safeDuration.toLong(),
                    exercisesCompleted = safeExercises.toLong(),
                    repsCompleted = safeReps.toLong(),
                    createdAt = Timestamp(Date(nowMillis)),
                ),
            )
            prefs[KEY_WORKOUT_LOGS_JSON] = serializeWorkoutLogs(currentLogs.take(MAX_LOGS))
            prefs[KEY_TOTAL_MINUTES] = (prefs[KEY_TOTAL_MINUTES] ?: 0L) + minsDelta
            prefs[KEY_TOTAL_EXERCISES] = (prefs[KEY_TOTAL_EXERCISES] ?: 0L) + safeExercises.toLong()

            val lastEpochDay = prefs[KEY_LAST_TRAINED_EPOCH_DAY] ?: -1L
            val currentStreak = prefs[KEY_STREAK_DAYS] ?: 1L
            prefs[KEY_STREAK_DAYS] = when {
                lastEpochDay == todayEpochDay -> currentStreak.coerceAtLeast(1L)
                lastEpochDay == todayEpochDay - 1L -> currentStreak + 1L
                else -> 1L
            }
            prefs[KEY_LAST_TRAINED_EPOCH_DAY] = todayEpochDay
        }
    }

    suspend fun resetDayProgress(beltId: String, dayNumber: Int) {
        val docId = progressDocId(beltId, dayNumber)
        context.dojoDataStore.edit { prefs ->
            val map = parseDayProgressMap(prefs[KEY_DAY_PROGRESS_JSON].orEmpty()).toMutableMap()
            map.remove(docId)
            prefs[KEY_DAY_PROGRESS_JSON] = serializeDayProgressMap(map)
        }
    }

    suspend fun saveExamResult(
        result: BeltExamResultDoc,
        promoteActiveBelt: Boolean,
    ) {
        context.dojoDataStore.edit { prefs ->
            val map = parseExamResults(prefs[KEY_EXAM_RESULTS_JSON].orEmpty()).toMutableMap()
            val prev = map[result.beltId]
            val bestCombined = maxOf(prev?.combinedScorePercent ?: 0, result.combinedScorePercent)
            val bestQuiz = if (result.combinedScorePercent >= (prev?.combinedScorePercent ?: 0)) result.quizScorePercent else (prev?.quizScorePercent ?: result.quizScorePercent)
            val bestTech = if (result.combinedScorePercent >= (prev?.combinedScorePercent ?: 0)) result.techniqueScorePercent else (prev?.techniqueScorePercent ?: result.techniqueScorePercent)
            map[result.beltId] = BeltExamResultDoc(
                beltId = result.beltId,
                targetBeltId = result.targetBeltId,
                quizScorePercent = bestQuiz,
                techniqueScorePercent = bestTech,
                combinedScorePercent = bestCombined,
                passed = (prev?.passed == true) || result.passed,
                elapsedSeconds = result.elapsedSeconds,
                completedAtMs = result.completedAtMs,
            )
            prefs[KEY_EXAM_RESULTS_JSON] = serializeExamResults(map)

            if (result.passed && promoteActiveBelt && TaekwondoCatalog.belts.any { it.id == result.targetBeltId }) {
                prefs[KEY_ACTIVE_BELT_ID] = result.targetBeltId
            }
        }
    }

    private fun parseExamResults(raw: String): Map<String, BeltExamResultDoc> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val array = JSONArray(raw)
            val result = mutableMapOf<String, BeltExamResultDoc>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val beltId = obj.optString("beltId")
                if (beltId.isBlank()) continue
                result[beltId] = BeltExamResultDoc(
                    beltId = beltId,
                    targetBeltId = obj.optString("targetBeltId", beltId),
                    quizScorePercent = obj.optInt("quizScorePercent", 0),
                    techniqueScorePercent = obj.optInt("techniqueScorePercent", 0),
                    combinedScorePercent = obj.optInt("combinedScorePercent", 0),
                    passed = obj.optBoolean("passed", false),
                    elapsedSeconds = obj.optInt("elapsedSeconds", 0),
                    completedAtMs = obj.optLong("completedAtMs", 0L),
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun serializeExamResults(map: Map<String, BeltExamResultDoc>): String {
        val array = JSONArray()
        map.values.forEach { doc ->
            array.put(
                JSONObject().apply {
                    put("beltId", doc.beltId)
                    put("targetBeltId", doc.targetBeltId)
                    put("quizScorePercent", doc.quizScorePercent)
                    put("techniqueScorePercent", doc.techniqueScorePercent)
                    put("combinedScorePercent", doc.combinedScorePercent)
                    put("passed", doc.passed)
                    put("elapsedSeconds", doc.elapsedSeconds)
                    put("completedAtMs", doc.completedAtMs)
                }
            )
        }
        return array.toString()
    }

    suspend fun saveCustomRoutine(routine: CustomRoutine) {
        val safeName = routine.name.trim().ifBlank { "My Custom Routine" }.take(60)
        val safeTag = routine.focusTag.trim().ifBlank { "Custom" }.take(30)
        val safeSteps = routine.steps.take(40).map { step ->
            val fallback = TaekwondoCatalog.exerciseById(step.exerciseId)
            RoutineStep(
                stepId = step.stepId.ifBlank { UUID.randomUUID().toString() },
                exerciseId = fallback.id,
                reps = step.reps.coerceIn(5, 200),
                durationSec = step.durationSec.coerceIn(15, 300),
            )
        }
        val clean = routine.copy(
            id = routine.id.ifBlank { UUID.randomUUID().toString() },
            name = safeName,
            focusTag = safeTag,
            steps = safeSteps,
            updatedAtMs = System.currentTimeMillis(),
        )
        context.dojoDataStore.edit { prefs ->
            val current = parseCustomRoutines(prefs[KEY_CUSTOM_ROUTINES_JSON].orEmpty()).toMutableList()
            val existingIdx = current.indexOfFirst { it.id == clean.id }
            if (existingIdx >= 0) {
                current[existingIdx] = clean
            } else {
                current.add(0, clean)
            }
            prefs[KEY_CUSTOM_ROUTINES_JSON] = serializeCustomRoutines(current.take(MAX_ROUTINES))
        }
    }

    suspend fun deleteCustomRoutine(routineId: String) {
        context.dojoDataStore.edit { prefs ->
            val current = parseCustomRoutines(prefs[KEY_CUSTOM_ROUTINES_JSON].orEmpty())
                .filterNot { it.id == routineId }
            prefs[KEY_CUSTOM_ROUTINES_JSON] = serializeCustomRoutines(current)
        }
    }

    suspend fun recordReactionSession(bestMs: Int, bestCombo: Int) {
        context.dojoDataStore.edit { prefs ->
            val prevBest = prefs[KEY_BEST_REACTION_MS] ?: 0
            if (bestMs > 0 && (prevBest == 0 || bestMs < prevBest)) {
                prefs[KEY_BEST_REACTION_MS] = bestMs
            }
            val prevCombo = prefs[KEY_BEST_COMBO_STREAK] ?: 0
            if (bestCombo > prevCombo) {
                prefs[KEY_BEST_COMBO_STREAK] = bestCombo
            }
            prefs[KEY_TOTAL_REACTION_DRILLS] = (prefs[KEY_TOTAL_REACTION_DRILLS] ?: 0) + 1
        }
    }

    suspend fun recordStrikePowerSession(
        peakG: Float,
        peakSpeedKmh: Float,
        peakPowerScore: Int,
        strikesCount: Int,
    ) {
        context.dojoDataStore.edit { prefs ->
            if (peakG > (prefs[KEY_BEST_PEAK_G] ?: 0f)) {
                prefs[KEY_BEST_PEAK_G] = peakG
            }
            if (peakSpeedKmh > (prefs[KEY_BEST_STRIKE_SPEED_KMH] ?: 0f)) {
                prefs[KEY_BEST_STRIKE_SPEED_KMH] = peakSpeedKmh
            }
            if (peakPowerScore > (prefs[KEY_BEST_POWER_SCORE] ?: 0)) {
                prefs[KEY_BEST_POWER_SCORE] = peakPowerScore
            }
            prefs[KEY_TOTAL_BAG_STRIKES] = (prefs[KEY_TOTAL_BAG_STRIKES] ?: 0) + strikesCount.coerceAtLeast(0)
        }
    }

    suspend fun toggleMasteredTerm(termId: String) {
        context.dojoDataStore.edit { prefs ->
            val current = parseMasteredTermIds(prefs[KEY_MASTERED_TERMS_JSON].orEmpty()).toMutableSet()
            if (!current.add(termId)) {
                current.remove(termId)
            }
            val arr = JSONArray()
            current.sorted().forEach { arr.put(it) }
            prefs[KEY_MASTERED_TERMS_JSON] = arr.toString()
        }
    }

    private fun parseMasteredTermIds(raw: String): Set<String> {
        if (raw.isBlank()) return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i)
                    if (id.isNotBlank()) add(id)
                }
            }
        }.getOrDefault(emptySet())
    }

    private fun parseCustomRoutines(raw: String): List<CustomRoutine> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            val result = mutableListOf<CustomRoutine>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val id = obj.optString("id")
                if (id.isBlank()) continue
                val stepsJson = obj.optJSONArray("steps") ?: JSONArray()
                val steps = mutableListOf<RoutineStep>()
                for (j in 0 until stepsJson.length()) {
                    val s = stepsJson.getJSONObject(j)
                    val exId = s.optString("exerciseId")
                    if (exId.isBlank()) continue
                    steps.add(
                        RoutineStep(
                            stepId = s.optString("stepId").ifBlank { UUID.randomUUID().toString() },
                            exerciseId = exId,
                            reps = s.optInt("reps", 25).coerceIn(5, 200),
                            durationSec = s.optInt("durationSec", 45).coerceIn(15, 300),
                        )
                    )
                }
                if (steps.isEmpty()) continue
                result.add(
                    CustomRoutine(
                        id = id,
                        name = obj.optString("name", "Custom Routine"),
                        focusTag = obj.optString("focusTag", "Custom"),
                        accentColorHex = obj.optLong("accentColorHex", 0xFF0EA5E9),
                        steps = steps,
                        updatedAtMs = obj.optLong("updatedAtMs", 0L),
                    )
                )
            }
            result.sortedByDescending { it.updatedAtMs }
        }.getOrDefault(emptyList())
    }

    private fun serializeCustomRoutines(routines: List<CustomRoutine>): String {
        val array = JSONArray()
        routines.forEach { routine ->
            val stepsArray = JSONArray()
            routine.steps.forEach { step ->
                stepsArray.put(
                    JSONObject().apply {
                        put("stepId", step.stepId)
                        put("exerciseId", step.exerciseId)
                        put("reps", step.reps)
                        put("durationSec", step.durationSec)
                    }
                )
            }
            array.put(
                JSONObject().apply {
                    put("id", routine.id)
                    put("name", routine.name)
                    put("focusTag", routine.focusTag)
                    put("accentColorHex", routine.accentColorHex)
                    put("updatedAtMs", routine.updatedAtMs)
                    put("steps", stepsArray)
                }
            )
        }
        return array.toString()
    }

    private fun parseDayProgressMap(raw: String): Map<String, DayProgressDoc> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val array = JSONArray(raw)
            val result = mutableMapOf<String, DayProgressDoc>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val beltId = obj.optString("beltId", "black")
                val dayNumber = obj.optLong("dayNumber", 1L)
                val id = obj.optString("id").ifBlank { progressDocId(beltId, dayNumber.toInt()) }
                val completedAtMs = obj.optLong("completedAtMs", 0L)
                val createdAtMs = obj.optLong("createdAtMs", 0L)
                val updatedAtMs = obj.optLong("updatedAtMs", 0L)
                result[id] = DayProgressDoc(
                    id = id,
                    beltId = beltId,
                    dayNumber = dayNumber,
                    completedCount = obj.optLong("completedCount", 0L),
                    totalExercises = obj.optLong("totalExercises", 1L),
                    progressPercent = obj.optLong("progressPercent", 0L),
                    elapsedSeconds = obj.optLong("elapsedSeconds", 0L),
                    lastExerciseIndex = obj.optLong("lastExerciseIndex", 0L),
                    completedAt = completedAtMs.takeIf { it > 0L }?.let { Timestamp(Date(it)) },
                    createdAt = createdAtMs.takeIf { it > 0L }?.let { Timestamp(Date(it)) },
                    updatedAt = updatedAtMs.takeIf { it > 0L }?.let { Timestamp(Date(it)) },
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun serializeDayProgressMap(map: Map<String, DayProgressDoc>): String {
        val array = JSONArray()
        map.values.forEach { doc ->
            array.put(
                JSONObject().apply {
                    put("id", doc.id)
                    put("beltId", doc.beltId)
                    put("dayNumber", doc.dayNumber)
                    put("completedCount", doc.completedCount)
                    put("totalExercises", doc.totalExercises)
                    put("progressPercent", doc.progressPercent)
                    put("elapsedSeconds", doc.elapsedSeconds)
                    put("lastExerciseIndex", doc.lastExerciseIndex)
                    put("completedAtMs", doc.completedAt?.toDate()?.time ?: 0L)
                    put("createdAtMs", doc.createdAt?.toDate()?.time ?: 0L)
                    put("updatedAtMs", doc.updatedAt?.toDate()?.time ?: 0L)
                }
            )
        }
        return array.toString()
    }

    private fun parseWorkoutLogs(raw: String): List<WorkoutLogDoc> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            val result = mutableListOf<WorkoutLogDoc>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val createdAtMs = obj.optLong("createdAtMs", 0L)
                result.add(
                    WorkoutLogDoc(
                        id = obj.optString("id"),
                        beltId = obj.optString("beltId", "black"),
                        dayNumber = obj.optLong("dayNumber", 0L),
                        sessionTitle = obj.optString("sessionTitle", "Training Session"),
                        durationSeconds = obj.optLong("durationSeconds", 1L),
                        exercisesCompleted = obj.optLong("exercisesCompleted", 1L),
                        repsCompleted = obj.optLong("repsCompleted", 0L),
                        createdAt = createdAtMs.takeIf { it > 0L }?.let { Timestamp(Date(it)) },
                    )
                )
            }
            result
        }.getOrDefault(emptyList())
    }

    private fun serializeWorkoutLogs(logs: List<WorkoutLogDoc>): String {
        val array = JSONArray()
        logs.forEach { log ->
            array.put(
                JSONObject().apply {
                    put("id", log.id)
                    put("beltId", log.beltId)
                    put("dayNumber", log.dayNumber)
                    put("sessionTitle", log.sessionTitle)
                    put("durationSeconds", log.durationSeconds)
                    put("exercisesCompleted", log.exercisesCompleted)
                    put("repsCompleted", log.repsCompleted)
                    put("createdAtMs", log.createdAt?.toDate()?.time ?: 0L)
                }
            )
        }
        return array.toString()
    }

    private companion object {
        const val LOCAL_USER_ID = "local_athlete"
        const val DEFAULT_DISPLAY_NAME = "Dojo Athlete"
        const val DEFAULT_BELT_ID = "black"
        const val MAX_LOGS = 40
        const val MAX_ROUTINES = 30
        const val MILLIS_PER_DAY = 86_400_000L

        val KEY_DISPLAY_NAME = stringPreferencesKey("display_name")
        val KEY_ACTIVE_BELT_ID = stringPreferencesKey("active_belt_id")
        val KEY_DAILY_GOAL_MINUTES = intPreferencesKey("daily_goal_minutes")
        val KEY_STREAK_DAYS = longPreferencesKey("streak_days")
        val KEY_TOTAL_MINUTES = longPreferencesKey("total_minutes_trained")
        val KEY_TOTAL_EXERCISES = longPreferencesKey("total_exercises_completed")
        val KEY_VOICE_COACH = booleanPreferencesKey("voice_coach_enabled")
        val KEY_SOUND_CUES = booleanPreferencesKey("sound_cues_enabled")
        val KEY_HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val KEY_LAST_TRAINED_EPOCH_DAY = longPreferencesKey("last_trained_epoch_day")
        val KEY_DAY_PROGRESS_JSON = stringPreferencesKey("day_progress_json")
        val KEY_WORKOUT_LOGS_JSON = stringPreferencesKey("workout_logs_json")
        val KEY_EXAM_RESULTS_JSON = stringPreferencesKey("exam_results_json")
        val KEY_CUSTOM_ROUTINES_JSON = stringPreferencesKey("custom_routines_json")
        val KEY_BEST_REACTION_MS = intPreferencesKey("best_reaction_ms")
        val KEY_BEST_COMBO_STREAK = intPreferencesKey("best_combo_streak")
        val KEY_TOTAL_REACTION_DRILLS = intPreferencesKey("total_reaction_drills")
        val KEY_MASTERED_TERMS_JSON = stringPreferencesKey("mastered_terms_json")
        val KEY_BEST_PEAK_G = floatPreferencesKey("best_peak_g")
        val KEY_BEST_STRIKE_SPEED_KMH = floatPreferencesKey("best_strike_speed_kmh")
        val KEY_BEST_POWER_SCORE = intPreferencesKey("best_power_score")
        val KEY_TOTAL_BAG_STRIKES = intPreferencesKey("total_bag_strikes")
    }
}
