package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.AthleteProfilePrefs
import com.example.data.local.ComboDao
import com.example.data.local.CustomComboEntity
import com.example.data.local.GameplanDao
import com.example.data.local.GameplanEntity
import com.example.data.local.MoveDao
import com.example.data.local.SyncQueueDao
import com.example.data.local.SyncQueueEntity
import com.example.data.local.TrainingLogDao
import com.example.data.local.TrainingLogEntity
import com.example.data.local.UserGoalEntity
import com.example.data.local.UserPreferencesDataStore
import com.example.data.local.GoalDao
import com.example.data.model.GoalStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

private const val SYNC_TAG = "FirestoreSync"

/**
 * Low-overhead offline-first Firestore sync engine.
 * Always resolves R.string.firestore_database_id (never default DB) and strictly gates
 * every read/write behind an authenticated Google user UID.
 */
class FirestoreSyncEngine(
    private val db: FirebaseFirestore,
    private val moveDao: MoveDao,
    private val goalDao: GoalDao,
    private val comboDao: ComboDao,
    private val gameplanDao: GameplanDao,
    private val logDao: TrainingLogDao,
    private val syncQueueDao: SyncQueueDao,
    private val prefs: UserPreferencesDataStore
) {
    constructor(
        context: Context,
        moveDao: MoveDao,
        goalDao: GoalDao,
        comboDao: ComboDao,
        gameplanDao: GameplanDao,
        logDao: TrainingLogDao,
        syncQueueDao: SyncQueueDao,
        prefs: UserPreferencesDataStore
    ) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        moveDao = moveDao,
        goalDao = goalDao,
        comboDao = comboDao,
        gameplanDao = gameplanDao,
        logDao = logDao,
        syncQueueDao = syncQueueDao,
        prefs = prefs
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Google Sign-In required before cloud sync.")
    }

    private fun sanitizeDocId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "doc_${System.currentTimeMillis()}" }

    suspend fun syncNow(currentProfile: AthleteProfilePrefs): Result<Int> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        var syncedCount = 0
        return try {
            // 1. Flush queued offline mutations first
            val pending = syncQueueDao.getPendingBatch()
            for (item in pending) {
                val ok = processQueueItem(uid, item)
                if (ok) {
                    syncQueueDao.remove(item.queueKey)
                    syncedCount++
                }
            }

            // 2. Push local profile state
            upsertProfile(uid, currentProfile)
            syncedCount++

            // 3. Push any local progressed moves / goals / combos / gameplans / logs not yet in cloud
            pushLocalDeltas(uid)

            // 4. Pull remote state and merge by lastUpdatedMs
            pullAndMergeRemote(uid)

            prefs.setLastSyncedMs(System.currentTimeMillis())
            Result.success(syncedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    private suspend fun upsertDocumentPreservingCreatedAt(
        docRef: DocumentReference,
        createFields: Map<String, Any>,
        updateFields: Map<String, Any>
    ) {
        val exists = try {
            docRef.get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }

        if (exists) {
            val payload = updateFields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(payload).await()
        } else {
            val payload = createFields.toMutableMap().apply {
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
        }
    }

    private suspend fun upsertProfile(uid: String, profile: AthleteProfilePrefs) {
        val docRef = db.collection("users").document(sanitizeDocId(uid))
        val safeName = profile.displayName.trim().ifBlank { "Fighter" }.take(80)
        val safeStance = if (profile.stance in listOf("Orthodox", "Southpaw", "Switch")) profile.stance else "Orthodox"
        val safeSore = profile.soreAreas.take(10).map { it.take(40) }
        val fields = mapOf<String, Any>(
            "userId" to uid,
            "displayName" to safeName,
            "stance" to safeStance,
            "heightCm" to profile.heightCm.coerceIn(120, 240),
            "reachCm" to profile.reachCm.coerceIn(120, 250),
            "gymVisitCount" to profile.gymVisitCount.coerceIn(0, 100000),
            "totalXp" to profile.totalXp.coerceIn(0, 10000000),
            "soreAreas" to safeSore
        )
        val updateFields = fields.filterKeys { it != "userId" }
        upsertDocumentPreservingCreatedAt(docRef, fields, updateFields)
    }

    private suspend fun processQueueItem(uid: String, item: SyncQueueEntity): Boolean {
        val safeId = sanitizeDocId(item.docId)
        val json = try {
            JSONObject(item.payloadJson)
        } catch (_: Exception) {
            JSONObject()
        }

        return try {
            when (item.entityType) {
                "moveProgress" -> {
                    val docRef = db.collection("users").document(uid)
                        .collection("moveProgress").document(safeId)
                    if (item.operation == "DELETE") {
                        docRef.delete().await()
                    } else {
                        val attempts = json.optInt("attempts", 0).coerceIn(0, 100000)
                        val landed = json.optInt("landed", 0).coerceIn(0, attempts)
                        val status = json.optString("goalStatus", "unlearned")
                            .takeIf { it in listOf("unlearned", "drilling", "sparring_landed", "mastered") }
                            ?: "unlearned"
                        val createMap = mapOf<String, Any>(
                            "userId" to uid,
                            "moveId" to safeId.take(100),
                            "goalStatus" to status,
                            "attempts" to attempts,
                            "landed" to landed,
                            "xp" to json.optInt("xp", 0).coerceIn(0, 100000),
                            "lastUpdatedMs" to json.optLong("lastUpdatedMs", System.currentTimeMillis()).coerceAtLeast(0L)
                        )
                        val updateMap = createMap.filterKeys { it != "userId" && it != "moveId" }
                        upsertDocumentPreservingCreatedAt(docRef, createMap, updateMap)
                    }
                }
                "goal" -> {
                    val docRef = db.collection("users").document(uid)
                        .collection("goals").document(safeId)
                    if (item.operation == "DELETE") {
                        docRef.delete().await()
                    } else {
                        val createMap = mapOf<String, Any>(
                            "userId" to uid,
                            "title" to json.optString("title", "Goal").ifBlank { "Goal" }.take(120),
                            "targetCount" to json.optInt("targetCount", 1).coerceIn(1, 500),
                            "currentCount" to json.optInt("currentCount", 0).coerceIn(0, 500),
                            "targetDays" to json.optInt("targetDays", 30).coerceIn(1, 365),
                            "category" to json.optString("category", "General").ifBlank { "General" }.take(40),
                            "completed" to json.optBoolean("completed", false),
                            "lastUpdatedMs" to json.optLong("lastUpdatedMs", System.currentTimeMillis()).coerceAtLeast(0L)
                        )
                        val updateMap = createMap.filterKeys { it != "userId" }
                        upsertDocumentPreservingCreatedAt(docRef, createMap, updateMap)
                    }
                }
                "combo" -> {
                    val docRef = db.collection("users").document(uid)
                        .collection("combos").document(safeId)
                    if (item.operation == "DELETE") {
                        docRef.delete().await()
                    } else {
                        val mode = json.optString("mode", "Hybrid MMA")
                            .takeIf { it in listOf("Striking", "Grappling", "Hybrid MMA") }
                            ?: "Hybrid MMA"
                        val createMap = mapOf<String, Any>(
                            "userId" to uid,
                            "name" to json.optString("name", "Custom Combo").ifBlank { "Custom Combo" }.take(100),
                            "mode" to mode,
                            "stepsSummary" to json.optString("stepsSummary", "Jab").ifBlank { "Jab" }.take(1500),
                            "transitionNotes" to json.optString("transitionNotes", "").take(1000),
                            "aiVerified" to json.optBoolean("aiVerified", false),
                            "aiFeedback" to json.optString("aiFeedback", "").take(2000),
                            "lastUpdatedMs" to json.optLong("lastUpdatedMs", System.currentTimeMillis()).coerceAtLeast(0L)
                        )
                        val updateMap = createMap.filterKeys { it != "userId" }
                        upsertDocumentPreservingCreatedAt(docRef, createMap, updateMap)
                    }
                }
                "gameplan" -> {
                    val docRef = db.collection("users").document(uid)
                        .collection("gameplans").document(safeId)
                    if (item.operation == "DELETE") {
                        docRef.delete().await()
                    } else {
                        val createMap = mapOf<String, Any>(
                            "userId" to uid,
                            "opponentName" to json.optString("opponentName", "Opponent").ifBlank { "Opponent" }.take(80),
                            "experience" to json.optString("experience", "Amateur").ifBlank { "Amateur" }.take(40),
                            "stance" to json.optString("stance", "Orthodox").ifBlank { "Orthodox" }.take(30),
                            "primaryStyle" to json.optString("primaryStyle", "MMA").ifBlank { "MMA" }.take(50),
                            "heightCm" to json.optInt("heightCm", 178).coerceIn(120, 240),
                            "reachCm" to json.optInt("reachCm", 180).coerceIn(120, 250),
                            "weightClass" to json.optString("weightClass", "Lightweight").ifBlank { "Lightweight" }.take(40),
                            "tendencies" to json.optString("tendencies", "").take(500),
                            "planSummary" to json.optString("planSummary", "Stick to fundamentals.").ifBlank { "Stick to fundamentals." }.take(4000),
                            "lastUpdatedMs" to json.optLong("lastUpdatedMs", System.currentTimeMillis()).coerceAtLeast(0L)
                        )
                        val updateMap = createMap.filterKeys { it != "userId" }
                        upsertDocumentPreservingCreatedAt(docRef, createMap, updateMap)
                    }
                }
                "trainingLog" -> {
                    val docRef = db.collection("users").document(uid)
                        .collection("trainingLogs").document(safeId)
                    if (item.operation == "DELETE") {
                        docRef.delete().await()
                    } else {
                        val createMap = mapOf<String, Any>(
                            "userId" to uid,
                            "dateEpochMs" to json.optLong("dateEpochMs", System.currentTimeMillis()).coerceAtLeast(0L),
                            "sessionType" to json.optString("sessionType", "MMA Class").ifBlank { "MMA Class" }.take(50),
                            "durationMinutes" to json.optInt("durationMinutes", 60).coerceIn(1, 600),
                            "rpe" to json.optInt("rpe", 7).coerceIn(1, 10),
                            "gymVisitCounted" to json.optBoolean("gymVisitCounted", true),
                            "movesSummary" to json.optString("movesSummary", "").take(1000),
                            "notes" to json.optString("notes", "").take(1500),
                            "xpEarned" to json.optInt("xpEarned", 50).coerceIn(0, 10000),
                            "lastUpdatedMs" to json.optLong("lastUpdatedMs", System.currentTimeMillis()).coerceAtLeast(0L)
                        )
                        val updateMap = createMap.filterKeys { it != "userId" }
                        upsertDocumentPreservingCreatedAt(docRef, createMap, updateMap)
                    }
                }
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/${item.entityType}/$safeId")
            false
        }
    }

    private suspend fun pushLocalDeltas(uid: String) {
        for (move in moveDao.getProgressedMovesOnce()) {
            val docRef = db.collection("users").document(uid)
                .collection("moveProgress").document(sanitizeDocId(move.id))
            val createMap = mapOf<String, Any>(
                "userId" to uid,
                "moveId" to move.id.take(100),
                "goalStatus" to move.goalStatus,
                "attempts" to move.attempts.coerceIn(0, 100000),
                "landed" to move.landedCount.coerceIn(0, move.attempts.coerceIn(0, 100000)),
                "xp" to move.xp.coerceIn(0, 100000),
                "lastUpdatedMs" to move.lastUpdatedMs.coerceAtLeast(0L)
            )
            upsertDocumentPreservingCreatedAt(docRef, createMap, createMap.filterKeys { it != "userId" && it != "moveId" })
        }
        for (goal in goalDao.getAllOnce()) {
            val docRef = db.collection("users").document(uid)
                .collection("goals").document(sanitizeDocId(goal.id))
            val createMap = mapOf<String, Any>(
                "userId" to uid,
                "title" to goal.title.ifBlank { "Goal" }.take(120),
                "targetCount" to goal.targetCount.coerceIn(1, 500),
                "currentCount" to goal.currentCount.coerceIn(0, 500),
                "targetDays" to goal.targetDays.coerceIn(1, 365),
                "category" to goal.category.ifBlank { "General" }.take(40),
                "completed" to goal.completed,
                "lastUpdatedMs" to goal.lastUpdatedMs.coerceAtLeast(0L)
            )
            upsertDocumentPreservingCreatedAt(docRef, createMap, createMap.filterKeys { it != "userId" })
        }
        for (combo in comboDao.getAllOnce()) {
            val docRef = db.collection("users").document(uid)
                .collection("combos").document(sanitizeDocId(combo.id))
            val mode = combo.mode.takeIf { it in listOf("Striking", "Grappling", "Hybrid MMA") } ?: "Hybrid MMA"
            val createMap = mapOf<String, Any>(
                "userId" to uid,
                "name" to combo.name.ifBlank { "Combo" }.take(100),
                "mode" to mode,
                "stepsSummary" to combo.stepsSummary.ifBlank { "Jab" }.take(1500),
                "transitionNotes" to combo.transitionNotes.take(1000),
                "aiVerified" to combo.aiVerified,
                "aiFeedback" to combo.aiFeedback.take(2000),
                "lastUpdatedMs" to combo.lastUpdatedMs.coerceAtLeast(0L)
            )
            upsertDocumentPreservingCreatedAt(docRef, createMap, createMap.filterKeys { it != "userId" })
        }
        for (plan in gameplanDao.getAllOnce()) {
            val docRef = db.collection("users").document(uid)
                .collection("gameplans").document(sanitizeDocId(plan.id))
            val createMap = mapOf<String, Any>(
                "userId" to uid,
                "opponentName" to plan.opponentName.ifBlank { "Opponent" }.take(80),
                "experience" to plan.experience.ifBlank { "Amateur" }.take(40),
                "stance" to plan.stance.ifBlank { "Orthodox" }.take(30),
                "primaryStyle" to plan.primaryStyle.ifBlank { "MMA" }.take(50),
                "heightCm" to plan.heightCm.coerceIn(120, 240),
                "reachCm" to plan.reachCm.coerceIn(120, 250),
                "weightClass" to plan.weightClass.ifBlank { "Lightweight" }.take(40),
                "tendencies" to plan.tendencies.take(500),
                "planSummary" to plan.planSummary.ifBlank { "Stick to fundamentals." }.take(4000),
                "lastUpdatedMs" to plan.lastUpdatedMs.coerceAtLeast(0L)
            )
            upsertDocumentPreservingCreatedAt(docRef, createMap, createMap.filterKeys { it != "userId" })
        }
        for (log in logDao.getAllOnce()) {
            val docRef = db.collection("users").document(uid)
                .collection("trainingLogs").document(sanitizeDocId(log.id))
            val createMap = mapOf<String, Any>(
                "userId" to uid,
                "dateEpochMs" to log.dateEpochMs.coerceAtLeast(0L),
                "sessionType" to log.sessionType.ifBlank { "MMA Class" }.take(50),
                "durationMinutes" to log.durationMinutes.coerceIn(1, 600),
                "rpe" to log.rpe.coerceIn(1, 10),
                "gymVisitCounted" to log.gymVisitCounted,
                "movesSummary" to log.movesSummary.take(1000),
                "notes" to log.notes.take(1500),
                "xpEarned" to log.xpEarned.coerceIn(0, 10000),
                "lastUpdatedMs" to log.lastUpdatedMs.coerceAtLeast(0L)
            )
            upsertDocumentPreservingCreatedAt(docRef, createMap, createMap.filterKeys { it != "userId" })
        }
    }

    private suspend fun pullAndMergeRemote(uid: String) {
        val profileSnap = db.collection("users").document(uid).get().await()
        if (profileSnap.exists()) {
            val data = profileSnap.data.orEmpty()
            val soreRaw = (data["soreAreas"] as? List<*>)?.mapNotNull { it as? String }?.toSet() ?: emptySet()
            prefs.mergeRemoteProfile(
                displayName = data["displayName"] as? String ?: "",
                stance = data["stance"] as? String ?: "Orthodox",
                heightCm = (data["heightCm"] as? Number)?.toInt() ?: 176,
                reachCm = (data["reachCm"] as? Number)?.toInt() ?: 180,
                remoteGymVisits = (data["gymVisitCount"] as? Number)?.toInt() ?: 0,
                remoteXp = (data["totalXp"] as? Number)?.toInt() ?: 0,
                remoteSoreAreas = soreRaw
            )
        }

        val moveSnaps = db.collection("users").document(uid).collection("moveProgress").get().await()
        for (doc in moveSnaps.documents) {
            val data = doc.data ?: continue
            val statusStr = data["goalStatus"] as? String ?: "unlearned"
            val status = GoalStatus.fromKey(statusStr)
            moveDao.mergeRemoteProgressIfNewer(
                moveId = data["moveId"] as? String ?: doc.id,
                status = status.key,
                progressOrder = status.progressWeight,
                attempts = (data["attempts"] as? Number)?.toInt() ?: 0,
                landedCount = (data["landed"] as? Number)?.toInt() ?: 0,
                xp = (data["xp"] as? Number)?.toInt() ?: 0,
                updatedMs = (data["lastUpdatedMs"] as? Number)?.toLong() ?: 0L
            )
        }

        val localGoals = goalDao.getAllOnce().associateBy { it.id }
        val goalSnaps = db.collection("users").document(uid).collection("goals").get().await()
        for (doc in goalSnaps.documents) {
            val data = doc.data ?: continue
            val remoteUpdated = (data["lastUpdatedMs"] as? Number)?.toLong() ?: 0L
            val existingLocal = localGoals[doc.id]
            if (existingLocal == null || existingLocal.lastUpdatedMs < remoteUpdated) {
                goalDao.upsert(
                    UserGoalEntity(
                        id = doc.id,
                        title = data["title"] as? String ?: "Goal",
                        targetCount = (data["targetCount"] as? Number)?.toInt() ?: 1,
                        currentCount = (data["currentCount"] as? Number)?.toInt() ?: 0,
                        targetDays = (data["targetDays"] as? Number)?.toInt() ?: 30,
                        category = data["category"] as? String ?: "General",
                        completed = data["completed"] as? Boolean ?: false,
                        createdAtMs = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: remoteUpdated,
                        lastUpdatedMs = remoteUpdated
                    )
                )
            }
        }

        val localCombos = comboDao.getAllOnce().associateBy { it.id }
        val comboSnaps = db.collection("users").document(uid).collection("combos").get().await()
        for (doc in comboSnaps.documents) {
            val data = doc.data ?: continue
            val remoteUpdated = (data["lastUpdatedMs"] as? Number)?.toLong() ?: 0L
            val existingLocal = localCombos[doc.id]
            if (existingLocal == null || existingLocal.lastUpdatedMs < remoteUpdated) {
                comboDao.upsert(
                    CustomComboEntity(
                        id = doc.id,
                        name = data["name"] as? String ?: "Combo",
                        mode = data["mode"] as? String ?: "Hybrid MMA",
                        stepsSummary = data["stepsSummary"] as? String ?: "",
                        transitionNotes = data["transitionNotes"] as? String ?: "",
                        aiVerified = data["aiVerified"] as? Boolean ?: false,
                        aiFeedback = data["aiFeedback"] as? String ?: "",
                        createdAtMs = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: remoteUpdated,
                        lastUpdatedMs = remoteUpdated
                    )
                )
            }
        }

        val localPlans = gameplanDao.getAllOnce().associateBy { it.id }
        val planSnaps = db.collection("users").document(uid).collection("gameplans").get().await()
        for (doc in planSnaps.documents) {
            val data = doc.data ?: continue
            val remoteUpdated = (data["lastUpdatedMs"] as? Number)?.toLong() ?: 0L
            val existingLocal = localPlans[doc.id]
            if (existingLocal == null || existingLocal.lastUpdatedMs < remoteUpdated) {
                gameplanDao.upsert(
                    GameplanEntity(
                        id = doc.id,
                        opponentName = data["opponentName"] as? String ?: "Opponent",
                        experience = data["experience"] as? String ?: "Amateur",
                        stance = data["stance"] as? String ?: "Orthodox",
                        primaryStyle = data["primaryStyle"] as? String ?: "MMA",
                        heightCm = (data["heightCm"] as? Number)?.toInt() ?: 178,
                        reachCm = (data["reachCm"] as? Number)?.toInt() ?: 180,
                        weightClass = data["weightClass"] as? String ?: "Lightweight",
                        tendencies = data["tendencies"] as? String ?: "",
                        planSummary = data["planSummary"] as? String ?: "",
                        createdAtMs = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: remoteUpdated,
                        lastUpdatedMs = remoteUpdated
                    )
                )
            }
        }

        val localLogs = logDao.getAllOnce().associateBy { it.id }
        val logSnaps = db.collection("users").document(uid).collection("trainingLogs").get().await()
        for (doc in logSnaps.documents) {
            val data = doc.data ?: continue
            val remoteUpdated = (data["lastUpdatedMs"] as? Number)?.toLong() ?: 0L
            val existingLocal = localLogs[doc.id]
            if (existingLocal == null || existingLocal.lastUpdatedMs < remoteUpdated) {
                logDao.upsert(
                    TrainingLogEntity(
                        id = doc.id,
                        dateEpochMs = (data["dateEpochMs"] as? Number)?.toLong() ?: remoteUpdated,
                        sessionType = data["sessionType"] as? String ?: "MMA Class",
                        durationMinutes = (data["durationMinutes"] as? Number)?.toInt() ?: 60,
                        rpe = (data["rpe"] as? Number)?.toInt() ?: 7,
                        gymVisitCounted = data["gymVisitCounted"] as? Boolean ?: true,
                        movesSummary = data["movesSummary"] as? String ?: "",
                        notes = data["notes"] as? String ?: "",
                        xpEarned = (data["xpEarned"] as? Number)?.toInt() ?: 50,
                        lastUpdatedMs = remoteUpdated
                    )
                )
            }
        }
        Log.d(SYNC_TAG, "Cloud sync completed cleanly for $uid")
    }
}
