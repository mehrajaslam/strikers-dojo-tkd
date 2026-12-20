package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class DojoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google before accessing cloud data.")
        }
        return uid
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeDayProgress(userId: String): Flow<List<DayProgressDoc>> = flow {
        val path = "users/$userId/dayProgress"
        emitAll(
            db.collection("users").document(userId).collection("dayProgress")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DayProgressDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeWorkoutLogs(userId: String): Flow<List<WorkoutLogDoc>> = flow {
        val path = "users/$userId/workoutLogs"
        emitAll(
            db.collection("users").document(userId).collection("workoutLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WorkoutLogDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileInitialized(
        userId: String,
        displayName: String,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in account changed; refusing cross-user write." }
            val docRef = db.collection("users").document(userId)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val safeName = displayName.trim().ifBlank { "Dojo Athlete" }.take(60)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "activeBeltId" to "black",
                    "dailyGoalMinutes" to 30L,
                    "streakDays" to 1L,
                    "totalMinutesTrained" to 0L,
                    "totalExercisesCompleted" to 0L,
                    "voiceCoachEnabled" to true,
                    "soundCuesEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateActiveBelt(userId: String, beltId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in account changed." }
            require(TaekwondoCatalog.belts.any { it.id == beltId }) { "Unsupported belt ID." }
            db.collection("users").document(userId).update(
                mapOf(
                    "activeBeltId" to beltId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        userId: String,
        displayName: String,
        dailyGoalMinutes: Int,
        voiceCoachEnabled: Boolean,
        soundCuesEnabled: Boolean,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in account changed." }
            val safeName = displayName.trim().ifBlank { "Dojo Athlete" }.take(60)
            val safeGoal = dailyGoalMinutes.coerceIn(5, 180).toLong()
            db.collection("users").document(userId).update(
                mapOf(
                    "displayName" to safeName,
                    "dailyGoalMinutes" to safeGoal,
                    "voiceCoachEnabled" to voiceCoachEnabled,
                    "soundCuesEnabled" to soundCuesEnabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDayProgress(
        userId: String,
        beltId: String,
        dayNumber: Int,
        completedCount: Int,
        totalExercises: Int,
        elapsedSeconds: Int,
        lastExerciseIndex: Int,
    ): Result<Unit> {
        val safeTotal = totalExercises.coerceIn(1, 60)
        val safeCompleted = completedCount.coerceIn(0, safeTotal)
        val safePercent = ((safeCompleted * 100) / safeTotal).coerceIn(0, 100)
        val safeElapsed = elapsedSeconds.coerceIn(0, 36000)
        val safeIndex = lastExerciseIndex.coerceIn(0, safeTotal)
        val docId = progressDocId(beltId, dayNumber)
        val path = "users/$userId/dayProgress/$docId"

        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in account changed." }
            require(TaekwondoCatalog.belts.any { it.id == beltId }) { "Unsupported belt ID." }
            require(dayNumber in 1..30) { "Day number out of bounds." }

            val docRef = db.collection("users").document(userId)
                .collection("dayProgress").document(docId)
            val existing = docRef.get().await()

            if (!existing.exists()) {
                val createPayload = mutableMapOf<String, Any>(
                    "beltId" to beltId,
                    "dayNumber" to dayNumber.toLong(),
                    "completedCount" to safeCompleted.toLong(),
                    "totalExercises" to safeTotal.toLong(),
                    "progressPercent" to safePercent.toLong(),
                    "elapsedSeconds" to safeElapsed.toLong(),
                    "lastExerciseIndex" to safeIndex.toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (safePercent == 100) {
                    createPayload["completedAt"] = FieldValue.serverTimestamp()
                }
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "completedCount" to safeCompleted.toLong(),
                    "totalExercises" to safeTotal.toLong(),
                    "progressPercent" to safePercent.toLong(),
                    "elapsedSeconds" to safeElapsed.toLong(),
                    "lastExerciseIndex" to safeIndex.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (safePercent == 100) {
                    updatePayload["completedAt"] = FieldValue.serverTimestamp()
                }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun logCompletedSession(
        userId: String,
        beltId: String,
        dayNumber: Int,
        sessionTitle: String,
        durationSeconds: Int,
        exercisesCompleted: Int,
        repsCompleted: Int,
    ): Result<Unit> {
        val path = "users/$userId/workoutLogs"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in account changed." }
            val safeDuration = durationSeconds.coerceIn(1, 36000)
            val safeExercises = exercisesCompleted.coerceIn(1, 100)
            val safeReps = repsCompleted.coerceIn(0, 5000)
            val safeTitle = sessionTitle.trim().ifBlank { "Training Session" }.take(80)
            val docRef = db.collection("users").document(userId)
                .collection("workoutLogs").document()

            val payload = mapOf(
                "beltId" to beltId,
                "dayNumber" to dayNumber.coerceIn(0, 30).toLong(),
                "sessionTitle" to safeTitle,
                "durationSeconds" to safeDuration.toLong(),
                "exercisesCompleted" to safeExercises.toLong(),
                "repsCompleted" to safeReps.toLong(),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()

            val minsDelta = (safeDuration / 60).coerceAtLeast(1).toLong()
            db.collection("users").document(userId).update(
                mapOf(
                    "totalMinutesTrained" to FieldValue.increment(minsDelta),
                    "totalExercisesCompleted" to FieldValue.increment(safeExercises.toLong()),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resetDayProgress(userId: String, beltId: String, dayNumber: Int): Result<Unit> {
        val docId = progressDocId(beltId, dayNumber)
        val path = "users/$userId/dayProgress/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in account changed." }
            db.collection("users").document(userId)
                .collection("dayProgress").document(docId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
