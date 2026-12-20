package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdvancedDojoStats
import com.example.data.BeltExamResultDoc
import com.example.data.BeltProgram
import com.example.data.CustomRoutine
import com.example.data.DayProgressDoc
import com.example.data.LocalDojoStore
import com.example.data.TaekwondoCatalog
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WorkoutLogDoc
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DojoViewModel(
    private val localStore: LocalDojoStore,
) : ViewModel() {

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> = localStore.profileFlow
        .map<UserProfile, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error loading local profile", error)
            emit(UiState.Error(error.message ?: "Unable to load profile."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Success(UserProfile(activeBeltId = "black")),
        )

    val dayProgressMapState: StateFlow<UiState<Map<String, DayProgressDoc>>> =
        localStore.dayProgressFlow
            .map<Map<String, DayProgressDoc>, UiState<Map<String, DayProgressDoc>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error loading local progress", error)
                emit(UiState.Error(error.message ?: "Unable to load workout progress."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Success(emptyMap()),
            )

    val workoutLogsState: StateFlow<UiState<List<WorkoutLogDoc>>> =
        localStore.workoutLogsFlow
            .map<List<WorkoutLogDoc>, UiState<List<WorkoutLogDoc>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error loading local logs", error)
                emit(UiState.Error(error.message ?: "Unable to load workout logs."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Success(emptyList()),
            )

    val examResultsState: StateFlow<Map<String, BeltExamResultDoc>> =
        localStore.examResultsFlow
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error loading exam results", error)
                emit(emptyMap())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyMap(),
            )

    val customRoutinesState: StateFlow<List<CustomRoutine>> =
        localStore.customRoutinesFlow
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error loading custom routines", error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList(),
            )

    val advancedStatsState: StateFlow<AdvancedDojoStats> =
        localStore.advancedStatsFlow
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error loading advanced stats", error)
                emit(AdvancedDojoStats())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = AdvancedDojoStats(),
            )

    fun selectActiveBelt(belt: BeltProgram) {
        viewModelScope.launch {
            runCatching { localStore.updateActiveBelt(belt.id) }
                .onFailure { _statusBanner.value = "Could not update selected belt." }
        }
    }

    fun updatePreferences(
        displayName: String,
        dailyGoalMinutes: Int,
        voiceCoachEnabled: Boolean,
        soundCuesEnabled: Boolean,
        hapticsEnabled: Boolean = true,
    ) {
        viewModelScope.launch {
            runCatching {
                localStore.updatePreferences(
                    displayName = displayName,
                    dailyGoalMinutes = dailyGoalMinutes,
                    voiceCoachEnabled = voiceCoachEnabled,
                    soundCuesEnabled = soundCuesEnabled,
                    hapticsEnabled = hapticsEnabled,
                )
            }.onSuccess {
                _statusBanner.value = "Preferences saved on device."
            }.onFailure {
                _statusBanner.value = "Failed to save preferences."
            }
        }
    }

    fun saveExerciseProgress(
        beltId: String,
        dayNumber: Int,
        completedCount: Int,
        totalExercises: Int,
        elapsedSeconds: Int,
        lastExerciseIndex: Int,
    ) {
        viewModelScope.launch {
            runCatching {
                localStore.saveDayProgress(
                    beltId = beltId,
                    dayNumber = dayNumber,
                    completedCount = completedCount,
                    totalExercises = totalExercises,
                    elapsedSeconds = elapsedSeconds,
                    lastExerciseIndex = lastExerciseIndex,
                )
            }.onFailure {
                _statusBanner.value = "Could not save progress right now."
            }
        }
    }

    fun completeDaySession(
        beltId: String,
        dayNumber: Int,
        totalExercises: Int,
        elapsedSeconds: Int,
        repsCompleted: Int,
    ) {
        viewModelScope.launch {
            val belt = TaekwondoCatalog.beltById(beltId)
            val result = runCatching {
                localStore.saveDayProgress(
                    beltId = beltId,
                    dayNumber = dayNumber,
                    completedCount = totalExercises,
                    totalExercises = totalExercises,
                    elapsedSeconds = elapsedSeconds,
                    lastExerciseIndex = totalExercises,
                )
                localStore.logCompletedSession(
                    beltId = beltId,
                    dayNumber = dayNumber,
                    sessionTitle = "Day $dayNumber · ${belt.name}",
                    durationSeconds = elapsedSeconds.coerceAtLeast(30),
                    exercisesCompleted = totalExercises.coerceAtLeast(1),
                    repsCompleted = repsCompleted,
                )
            }
            if (result.isSuccess) {
                _statusBanner.value = "Day $dayNumber completed! Next day unlocked."
            } else {
                _statusBanner.value = "Could not save session completion."
            }
        }
    }

    fun logSingleTechnique(
        beltId: String,
        exerciseName: String,
        durationSeconds: Int,
        repsCompleted: Int,
    ) {
        viewModelScope.launch {
            runCatching {
                localStore.logCompletedSession(
                    beltId = beltId,
                    dayNumber = 0,
                    sessionTitle = exerciseName.take(80),
                    durationSeconds = durationSeconds.coerceAtLeast(10),
                    exercisesCompleted = 1,
                    repsCompleted = repsCompleted,
                )
            }.onSuccess {
                _statusBanner.value = "Logged $exerciseName to your training history."
            }.onFailure {
                _statusBanner.value = "Could not log session right now."
            }
        }
    }

    fun resetDay(beltId: String, dayNumber: Int) {
        viewModelScope.launch {
            runCatching { localStore.resetDayProgress(beltId, dayNumber) }
                .onSuccess { _statusBanner.value = "Day $dayNumber reset." }
                .onFailure { _statusBanner.value = "Unable to reset Day $dayNumber." }
        }
    }

    fun submitPromotionExam(
        result: BeltExamResultDoc,
        beltName: String,
        targetBeltName: String,
        techniqueCount: Int,
        promoteActiveBelt: Boolean,
    ) {
        viewModelScope.launch {
            runCatching {
                localStore.saveExamResult(result = result, promoteActiveBelt = promoteActiveBelt)
                localStore.logCompletedSession(
                    beltId = result.beltId,
                    dayNumber = 0,
                    sessionTitle = if (result.passed) {
                        "Passed $beltName Exam (${result.combinedScorePercent}%)"
                    } else {
                        "$beltName Exam Attempt (${result.combinedScorePercent}%)"
                    },
                    durationSeconds = result.elapsedSeconds.coerceAtLeast(30),
                    exercisesCompleted = techniqueCount.coerceAtLeast(1),
                    repsCompleted = techniqueCount.coerceAtLeast(1),
                )
            }.onSuccess {
                _statusBanner.value = if (result.passed && result.targetBeltId != result.beltId) {
                    "Congratulations! Promoted to $targetBeltName."
                } else if (result.passed) {
                    "Passed $beltName Assessment (${result.combinedScorePercent}%)!"
                } else {
                    "Exam saved (${result.combinedScorePercent}%). Score 75%+ to pass!"
                }
            }.onFailure {
                _statusBanner.value = "Could not save exam result."
            }
        }
    }

    fun saveCustomRoutine(routine: CustomRoutine) {
        viewModelScope.launch {
            runCatching { localStore.saveCustomRoutine(routine) }
                .onSuccess {
                    _statusBanner.value = "Saved \"${routine.name.trim().ifBlank { "Custom Routine" }}\" (${routine.steps.size} moves)."
                }
                .onFailure {
                    _statusBanner.value = "Could not save custom routine."
                }
        }
    }

    fun deleteCustomRoutine(routine: CustomRoutine) {
        viewModelScope.launch {
            runCatching { localStore.deleteCustomRoutine(routine.id) }
                .onSuccess { _statusBanner.value = "Deleted \"${routine.name}\"." }
                .onFailure { _statusBanner.value = "Could not delete routine." }
        }
    }

    fun recordReactionDrill(
        beltId: String,
        modeLabel: String,
        durationSeconds: Int,
        hitsCompleted: Int,
        bestReactionMs: Int,
        bestCombo: Int,
    ) {
        viewModelScope.launch {
            runCatching {
                localStore.recordReactionSession(bestMs = bestReactionMs, bestCombo = bestCombo)
                localStore.logCompletedSession(
                    beltId = beltId,
                    dayNumber = 0,
                    sessionTitle = "Reflex Drill · $modeLabel",
                    durationSeconds = durationSeconds.coerceAtLeast(15),
                    exercisesCompleted = hitsCompleted.coerceAtLeast(1),
                    repsCompleted = hitsCompleted.coerceAtLeast(1),
                )
            }.onSuccess {
                val msText = if (bestReactionMs > 0) " (Best ${bestReactionMs}ms)" else ""
                _statusBanner.value = "Reflex drill saved$msText!"
            }.onFailure {
                _statusBanner.value = "Could not save reflex drill."
            }
        }
    }

    fun logSparringSession(
        beltId: String,
        summaryTitle: String,
        durationSeconds: Int,
        roundsCompleted: Int,
        totalPointsScored: Int,
    ) {
        viewModelScope.launch {
            runCatching {
                localStore.logCompletedSession(
                    beltId = beltId,
                    dayNumber = 0,
                    sessionTitle = summaryTitle.take(80),
                    durationSeconds = durationSeconds.coerceAtLeast(30),
                    exercisesCompleted = roundsCompleted.coerceAtLeast(1),
                    repsCompleted = totalPointsScored.coerceAtLeast(0),
                )
            }.onSuccess {
                _statusBanner.value = "Sparring match saved to your history."
            }.onFailure {
                _statusBanner.value = "Could not save sparring session."
            }
        }
    }

    fun toggleMasteredTerm(termId: String) {
        viewModelScope.launch {
            runCatching { localStore.toggleMasteredTerm(termId) }
                .onFailure { _statusBanner.value = "Could not update term mastery." }
        }
    }

    fun recordStrikePowerDrill(
        beltId: String,
        mountLabel: String,
        durationSeconds: Int,
        totalStrikes: Int,
        peakG: Float,
        peakSpeedKmh: Float,
        peakPowerScore: Int,
    ) {
        viewModelScope.launch {
            runCatching {
                localStore.recordStrikePowerSession(
                    peakG = peakG,
                    peakSpeedKmh = peakSpeedKmh,
                    peakPowerScore = peakPowerScore,
                    strikesCount = totalStrikes,
                )
                localStore.logCompletedSession(
                    beltId = beltId,
                    dayNumber = 0,
                    sessionTitle = "Power Bag · $mountLabel (${"%.1f".format(peakG)}G)",
                    durationSeconds = durationSeconds.coerceAtLeast(15),
                    exercisesCompleted = totalStrikes.coerceAtLeast(1),
                    repsCompleted = totalStrikes.coerceAtLeast(1),
                )
            }.onSuccess {
                _statusBanner.value = "Power drill saved! Peak ${"%.1f".format(peakG)}G · ${"%.0f".format(peakSpeedKmh)} km/h"
            }.onFailure {
                _statusBanner.value = "Could not save power drill."
            }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    private companion object {
        const val TAG = "DojoViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
