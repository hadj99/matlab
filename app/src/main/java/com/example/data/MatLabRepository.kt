package com.example.data

import android.content.Context
import com.example.data.local.AthleteProfilePrefs
import com.example.data.local.CustomComboEntity
import com.example.data.local.GameplanEntity
import com.example.data.local.MatLabDatabase
import com.example.data.local.MoveEntity
import com.example.data.local.SyncQueueEntity
import com.example.data.local.TrainingLogEntity
import com.example.data.local.UserGoalEntity
import com.example.data.local.UserPreferencesDataStore
import com.example.data.model.GoalStatus
import com.example.data.model.SortOption
import com.example.data.remote.FirestoreSyncEngine
import com.example.data.seed.MoveCatalogSeed
import com.example.domain.BackupExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class MatLabRepository(
    context: Context
) {
    private val appContext = context.applicationContext
    private val db = MatLabDatabase.getInstance(appContext)
    private val moveDao = db.moveDao()
    private val goalDao = db.goalDao()
    private val comboDao = db.comboDao()
    private val gameplanDao = db.gameplanDao()
    private val logDao = db.trainingLogDao()
    private val syncQueueDao = db.syncQueueDao()
    private val prefs = UserPreferencesDataStore(appContext)

    private val syncEngine by lazy {
        FirestoreSyncEngine(
            context = appContext,
            moveDao = moveDao,
            goalDao = goalDao,
            comboDao = comboDao,
            gameplanDao = gameplanDao,
            logDao = logDao,
            syncQueueDao = syncQueueDao,
            prefs = prefs
        )
    }

    val profileFlow: Flow<AthleteProfilePrefs> = prefs.profileFlow
    val goalsFlow: Flow<List<UserGoalEntity>> = goalDao.observeGoals()
    val combosFlow: Flow<List<CustomComboEntity>> = comboDao.observeCombos()
    val gameplansFlow: Flow<List<GameplanEntity>> = gameplanDao.observeGameplans()
    val logsFlow: Flow<List<TrainingLogEntity>> = logDao.observeLogs()
    val masteredCountFlow: Flow<Int> = moveDao.observeMasteredCount()
    val activeMoveCountFlow: Flow<Int> = moveDao.observeActiveCount()
    val attemptedMovesFlow: Flow<List<MoveEntity>> = moveDao.observeAttemptedMoves(50)
    val pendingSyncCountFlow: Flow<Int> = syncQueueDao.observePendingCount()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val allMoves = MoveCatalogSeed.getAllMoves()
        val existingCount = moveDao.getMoveCount()
        val hasTaekwondo = moveDao.countFilteredMoves("", "Taekwondo", "", "") > 0
        moveDao.insertMovesIgnore(allMoves)
        if (existingCount > 0 && (existingCount < allMoves.size || !hasTaekwondo)) {
            allMoves.forEach { m ->
                moveDao.updateSeedMetadata(
                    id = m.id,
                    name = m.name,
                    aliases = m.aliases,
                    category = m.category,
                    primaryStyle = m.primaryStyle,
                    stylesCsv = m.stylesCsv,
                    rankTier = m.rankTier,
                    sharedArtsExplanation = m.sharedArtsExplanation,
                    simpleExplanation = m.simpleExplanation,
                    effectivenessScore = m.effectivenessScore,
                    popularityScore = m.popularityScore,
                    flashinessScore = m.flashinessScore,
                    difficulty = m.difficulty,
                    difficultyOrder = m.difficultyOrder,
                    keyMechanics = m.keyMechanics,
                    commonMistakes = m.commonMistakes,
                    proExamples = m.proExamples,
                    setupPhase = m.setupPhase,
                    executionPhase = m.executionPhase,
                    recoveryPhase = m.recoveryPhase,
                    stressAreasCsv = m.stressAreasCsv,
                    stickmanPreset = m.stickmanPreset
                )
            }
        }
    }

    suspend fun queryMovesPaged(
        category: String,
        styleFilter: String,
        goalStatus: String,
        query: String,
        sortOption: SortOption,
        pageSize: Int,
        offset: Int
    ): Pair<List<MoveEntity>, Int> = withContext(Dispatchers.IO) {
        val cleanCategory = if (category.equals("ALL", ignoreCase = true)) "" else category
        val cleanStyle = if (styleFilter.equals("ALL", ignoreCase = true)) "" else styleFilter
        val cleanStatus = if (goalStatus.equals("ALL", ignoreCase = true)) "" else goalStatus
        val sortKey = when (sortOption) {
            SortOption.EFFECTIVENESS -> "effectiveness"
            SortOption.POPULARITY -> "popularity"
            SortOption.FLASHINESS -> "flashiness"
            SortOption.DIFFICULTY -> "difficulty"
            SortOption.GOAL_PROGRESS -> "progress"
        }
        val items = moveDao.queryMovesPaged(
            category = cleanCategory,
            styleFilter = cleanStyle,
            goalStatus = cleanStatus,
            query = query.trim(),
            sortBy = sortKey,
            limit = pageSize,
            offset = offset
        )
        val total = moveDao.countFilteredMoves(
            category = cleanCategory,
            styleFilter = cleanStyle,
            goalStatus = cleanStatus,
            query = query.trim()
        )
        items to total
    }

    fun observeMove(moveId: String): Flow<MoveEntity?> = moveDao.observeMoveById(moveId)

    suspend fun getAllMoveNamesOnce(): List<MoveEntity> = withContext(Dispatchers.IO) {
        moveDao.getAllMovesOnce()
    }

    suspend fun updateMoveGoalStatus(moveId: String, status: GoalStatus) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val xpDelta = when (status) {
            GoalStatus.UNLEARNED -> 0
            GoalStatus.DRILLING -> 15
            GoalStatus.SPARRING_LANDED -> 35
            GoalStatus.MASTERED -> 75
        }
        moveDao.updateMoveStatus(
            moveId = moveId,
            status = status.key,
            progressOrder = status.progressWeight,
            xpDelta = xpDelta,
            updatedMs = now
        )
        if (xpDelta > 0) prefs.addXp(xpDelta)
        val updated = moveDao.getMoveById(moveId)
        if (updated != null) {
            enqueueMoveProgress(updated)
        }
    }

    suspend fun recordMoveAccuracyReps(
        moveId: String,
        attempts: Int,
        landed: Int
    ) = withContext(Dispatchers.IO) {
        if (attempts <= 0) return@withContext
        val safeLanded = landed.coerceIn(0, attempts)
        val xpGain = (safeLanded * 8) + ((attempts - safeLanded) * 2)
        val now = System.currentTimeMillis()
        moveDao.recordMoveReps(
            moveId = moveId,
            addAttempts = attempts,
            addLanded = safeLanded,
            xpDelta = xpGain,
            updatedMs = now
        )
        prefs.addXp(xpGain)
        val updated = moveDao.getMoveById(moveId)
        if (updated != null) {
            enqueueMoveProgress(updated)
        }
    }

    private suspend fun enqueueMoveProgress(move: MoveEntity) {
        val payload = JSONObject().apply {
            put("goalStatus", move.goalStatus)
            put("attempts", move.attempts)
            put("landed", move.landedCount)
            put("xp", move.xp)
            put("lastUpdatedMs", move.lastUpdatedMs)
        }.toString()
        syncQueueDao.enqueue(
            SyncQueueEntity(
                queueKey = "moveProgress:${move.id}",
                entityType = "moveProgress",
                docId = move.id,
                operation = "UPSERT",
                payloadJson = payload,
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveGoal(
        id: String? = null,
        title: String,
        targetCount: Int,
        currentCount: Int,
        targetDays: Int,
        category: String
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val goalId = id ?: "goal_${UUID.randomUUID().toString().take(12)}"
        val safeTarget = targetCount.coerceIn(1, 500)
        val safeCurrent = currentCount.coerceIn(0, safeTarget)
        val completed = safeCurrent >= safeTarget
        val entity = UserGoalEntity(
            id = goalId,
            title = title.trim().ifBlank { "Training Goal" }.take(120),
            targetCount = safeTarget,
            currentCount = safeCurrent,
            targetDays = targetDays.coerceIn(1, 365),
            category = category.ifBlank { "General" }.take(40),
            completed = completed,
            createdAtMs = now,
            lastUpdatedMs = now
        )
        goalDao.upsert(entity)
        val payload = JSONObject().apply {
            put("title", entity.title)
            put("targetCount", entity.targetCount)
            put("currentCount", entity.currentCount)
            put("targetDays", entity.targetDays)
            put("category", entity.category)
            put("completed", entity.completed)
            put("lastUpdatedMs", entity.lastUpdatedMs)
        }.toString()
        syncQueueDao.enqueue(
            SyncQueueEntity(
                queueKey = "goal:$goalId",
                entityType = "goal",
                docId = goalId,
                operation = "UPSERT",
                payloadJson = payload,
                createdAtMs = now
            )
        )
    }

    suspend fun incrementGoalProgress(goal: UserGoalEntity, delta: Int = 1) = withContext(Dispatchers.IO) {
        val next = (goal.currentCount + delta).coerceIn(0, goal.targetCount)
        val now = System.currentTimeMillis()
        val updated = goal.copy(
            currentCount = next,
            completed = next >= goal.targetCount,
            lastUpdatedMs = now
        )
        goalDao.upsert(updated)
        if (updated.completed && !goal.completed) {
            prefs.addXp(100)
        }
        val payload = JSONObject().apply {
            put("title", updated.title)
            put("targetCount", updated.targetCount)
            put("currentCount", updated.currentCount)
            put("targetDays", updated.targetDays)
            put("category", updated.category)
            put("completed", updated.completed)
            put("lastUpdatedMs", updated.lastUpdatedMs)
        }.toString()
        syncQueueDao.enqueue(
            SyncQueueEntity(
                queueKey = "goal:${updated.id}",
                entityType = "goal",
                docId = updated.id,
                operation = "UPSERT",
                payloadJson = payload,
                createdAtMs = now
            )
        )
    }

    suspend fun deleteGoal(goalId: String) = withContext(Dispatchers.IO) {
        goalDao.deleteById(goalId)
        syncQueueDao.enqueue(
            SyncQueueEntity(
                queueKey = "goal:$goalId",
                entityType = "goal",
                docId = goalId,
                operation = "DELETE",
                payloadJson = "{}",
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveCustomCombo(
        id: String? = null,
        name: String,
        mode: String,
        stepsSummary: String,
        transitionNotes: String,
        aiVerified: Boolean = false,
        aiFeedback: String = ""
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val comboId = id ?: "combo_${UUID.randomUUID().toString().take(12)}"
        val entity = CustomComboEntity(
            id = comboId,
            name = name.trim().ifBlank { "Custom Combo" }.take(100),
            mode = mode,
            stepsSummary = stepsSummary.take(1500),
            transitionNotes = transitionNotes.take(1000),
            aiVerified = aiVerified,
            aiFeedback = aiFeedback.take(2000),
            createdAtMs = now,
            lastUpdatedMs = now
        )
        comboDao.upsert(entity)
        val payload = JSONObject().apply {
            put("name", entity.name)
            put("mode", entity.mode)
            put("stepsSummary", entity.stepsSummary)
            put("transitionNotes", entity.transitionNotes)
            put("aiVerified", entity.aiVerified)
            put("aiFeedback", entity.aiFeedback)
            put("lastUpdatedMs", entity.lastUpdatedMs)
        }.toString()
        syncQueueDao.enqueue(
            SyncQueueEntity(
                queueKey = "combo:$comboId",
                entityType = "combo",
                docId = comboId,
                operation = "UPSERT",
                payloadJson = payload,
                createdAtMs = now
            )
        )
    }

    suspend fun deleteCombo(comboId: String) = withContext(Dispatchers.IO) {
        comboDao.deleteById(comboId)
        syncQueueDao.enqueue(
            SyncQueueEntity(
                queueKey = "combo:$comboId",
                entityType = "combo",
                docId = comboId,
                operation = "DELETE",
                payloadJson = "{}",
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveGameplan(
        opponentName: String,
        experience: String,
        stance: String,
        primaryStyle: String,
        heightCm: Int,
        reachCm: Int,
        weightClass: String,
        tendencies: String,
        planSummary: String
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val planId = "plan_${UUID.randomUUID().toString().take(12)}"
        val entity = GameplanEntity(
            id = planId,
            opponentName = opponentName.trim().ifBlank { "Opponent" }.take(80),
            experience = experience,
            stance = stance,
            primaryStyle = primaryStyle,
            heightCm = heightCm.coerceIn(120, 240),
            reachCm = reachCm.coerceIn(120, 250),
            weightClass = weightClass,
            tendencies = tendencies.take(500),
            planSummary = planSummary.take(4000),
            createdAtMs = now,
            lastUpdatedMs = now
        )
        gameplanDao.upsert(entity)
        val payload = JSONObject().apply {
            put("opponentName", entity.opponentName)
            put("experience", entity.experience)
            put("stance", entity.stance)
            put("primaryStyle", entity.primaryStyle)
            put("heightCm", entity.heightCm)
            put("reachCm", entity.reachCm)
            put("weightClass", entity.weightClass)
            put("tendencies", entity.tendencies)
            put("planSummary", entity.planSummary)
            put("lastUpdatedMs", entity.lastUpdatedMs)
        }.toString()
        syncQueueDao.enqueue(
            SyncQueueEntity(
                queueKey = "gameplan:$planId",
                entityType = "gameplan",
                docId = planId,
                operation = "UPSERT",
                payloadJson = payload,
                createdAtMs = now
            )
        )
    }

    suspend fun deleteGameplan(planId: String) = withContext(Dispatchers.IO) {
        gameplanDao.deleteById(planId)
        syncQueueDao.enqueue(
            SyncQueueEntity(
                queueKey = "gameplan:$planId",
                entityType = "gameplan",
                docId = planId,
                operation = "DELETE",
                payloadJson = "{}",
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun logTrainingSession(
        sessionType: String,
        durationMinutes: Int,
        rpe: Int,
        countAsGymVisit: Boolean,
        movesSummary: String,
        notes: String,
        drilledMoveId: String? = null,
        moveAttempts: Int = 0,
        moveLanded: Int = 0
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val logId = "log_${UUID.randomUUID().toString().take(12)}"
        val xpEarned = ((durationMinutes.coerceIn(1, 600) / 2) + (rpe.coerceIn(1, 10) * 5)).coerceIn(15, 500)
        val entity = TrainingLogEntity(
            id = logId,
            dateEpochMs = now,
            sessionType = sessionType,
            durationMinutes = durationMinutes.coerceIn(1, 600),
            rpe = rpe.coerceIn(1, 10),
            gymVisitCounted = countAsGymVisit,
            movesSummary = movesSummary.take(1000),
            notes = notes.take(1500),
            xpEarned = xpEarned,
            lastUpdatedMs = now
        )
        logDao.upsert(entity)
        if (countAsGymVisit) {
            prefs.incrementGymVisit(xpEarned)
        } else {
            prefs.addXp(xpEarned)
        }

        if (!drilledMoveId.isNullOrBlank() && moveAttempts > 0) {
            recordMoveAccuracyReps(drilledMoveId, moveAttempts, moveLanded)
        }

        val payload = JSONObject().apply {
            put("dateEpochMs", entity.dateEpochMs)
            put("sessionType", entity.sessionType)
            put("durationMinutes", entity.durationMinutes)
            put("rpe", entity.rpe)
            put("gymVisitCounted", entity.gymVisitCounted)
            put("movesSummary", entity.movesSummary)
            put("notes", entity.notes)
            put("xpEarned", entity.xpEarned)
            put("lastUpdatedMs", entity.lastUpdatedMs)
        }.toString()
        syncQueueDao.enqueue(
            SyncQueueEntity(
                queueKey = "trainingLog:$logId",
                entityType = "trainingLog",
                docId = logId,
                operation = "UPSERT",
                payloadJson = payload,
                createdAtMs = now
            )
        )
    }

    suspend fun quickGymCheckIn() = withContext(Dispatchers.IO) {
        logTrainingSession(
            sessionType = "Gym Check-In",
            durationMinutes = 60,
            rpe = 7,
            countAsGymVisit = true,
            movesSummary = "Quick mat attendance check-in",
            notes = ""
        )
    }

    suspend fun toggleSoreArea(area: String) = withContext(Dispatchers.IO) {
        prefs.toggleSoreArea(area)
    }

    suspend fun updateAthleteProfile(
        displayName: String,
        stance: String,
        heightCm: Int,
        reachCm: Int
    ) = withContext(Dispatchers.IO) {
        prefs.updateProfile(displayName, stance, heightCm, reachCm)
    }

    suspend fun setLowPowerCamera(enabled: Boolean) = withContext(Dispatchers.IO) {
        prefs.setLowPowerCamera(enabled)
    }

    suspend fun setDynamicMaterialYou(enabled: Boolean) = withContext(Dispatchers.IO) {
        prefs.setDynamicMaterialYou(enabled)
    }

    suspend fun setCustomGeminiApiKey(apiKey: String) = withContext(Dispatchers.IO) {
        prefs.setCustomGeminiApiKey(apiKey)
    }

    suspend fun syncWithCloud(): Result<Int> = withContext(Dispatchers.IO) {
        val currentProfile = prefs.profileFlow.first()
        syncEngine.syncNow(currentProfile)
    }

    suspend fun buildTechniqueStatsSummary(): String = withContext(Dispatchers.IO) {
        val attempted = moveDao.getAttemptedMovesOnce()
        if (attempted.isEmpty()) return@withContext ""
        attempted.sortedByDescending { it.attempts }
            .take(15)
            .joinToString("\n") { m ->
                val pct = if (m.attempts > 0) (m.landedCount * 100) / m.attempts else 0
                "- ${m.name} (${m.primaryStyle}): ${m.landedCount}/${m.attempts} ($pct% success, status=${m.goalStatus})"
            }
    }

    suspend fun exportJsonBackup(): String = withContext(Dispatchers.IO) {
        BackupExporter.exportJson(
            profile = prefs.profileFlow.first(),
            progressedMoves = moveDao.getProgressedMovesOnce(),
            goals = goalDao.getAllOnce(),
            combos = comboDao.getAllOnce(),
            gameplans = gameplanDao.getAllOnce(),
            logs = logDao.getAllOnce()
        )
    }

    suspend fun exportLogsCsv(): String = withContext(Dispatchers.IO) {
        BackupExporter.exportTrainingLogsCsv(logDao.getAllOnce())
    }

    suspend fun importJsonBackup(jsonText: String): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject(jsonText)
            var count = 0
            root.optJSONObject("profile")?.let { p ->
                val soreArr = p.optJSONArray("soreAreas") ?: JSONArray()
                val soreSet = (0 until soreArr.length()).mapNotNull { soreArr.optString(it) }.toSet()
                prefs.mergeRemoteProfile(
                    displayName = p.optString("displayName", "Fighter"),
                    stance = p.optString("stance", "Orthodox"),
                    heightCm = p.optInt("heightCm", 176),
                    reachCm = p.optInt("reachCm", 180),
                    remoteGymVisits = p.optInt("gymVisitCount", 0),
                    remoteXp = p.optInt("totalXp", 0),
                    remoteSoreAreas = soreSet
                )
            }
            root.optJSONArray("moveProgress")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val status = GoalStatus.fromKey(obj.optString("goalStatus", "unlearned"))
                    moveDao.mergeRemoteProgressIfNewer(
                        moveId = obj.getString("id"),
                        status = status.key,
                        progressOrder = status.progressWeight,
                        attempts = obj.optInt("attempts", 0),
                        landedCount = obj.optInt("landedCount", 0),
                        xp = obj.optInt("xp", 0),
                        updatedMs = obj.optLong("lastUpdatedMs", System.currentTimeMillis())
                    )
                    count++
                }
            }
            root.optJSONArray("goals")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    goalDao.upsert(
                        UserGoalEntity(
                            id = obj.getString("id"),
                            title = obj.getString("title"),
                            targetCount = obj.optInt("targetCount", 1),
                            currentCount = obj.optInt("currentCount", 0),
                            targetDays = obj.optInt("targetDays", 30),
                            category = obj.optString("category", "General"),
                            completed = obj.optBoolean("completed", false),
                            createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                            lastUpdatedMs = obj.optLong("lastUpdatedMs", System.currentTimeMillis())
                        )
                    )
                    count++
                }
            }
            root.optJSONArray("combos")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    comboDao.upsert(
                        CustomComboEntity(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            mode = obj.optString("mode", "Hybrid MMA"),
                            stepsSummary = obj.optString("stepsSummary", ""),
                            transitionNotes = obj.optString("transitionNotes", ""),
                            aiVerified = obj.optBoolean("aiVerified", false),
                            aiFeedback = obj.optString("aiFeedback", ""),
                            createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                            lastUpdatedMs = obj.optLong("lastUpdatedMs", System.currentTimeMillis())
                        )
                    )
                    count++
                }
            }
            root.optJSONArray("trainingLogs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    logDao.upsert(
                        TrainingLogEntity(
                            id = obj.getString("id"),
                            dateEpochMs = obj.optLong("dateEpochMs", System.currentTimeMillis()),
                            sessionType = obj.optString("sessionType", "MMA Class"),
                            durationMinutes = obj.optInt("durationMinutes", 60),
                            rpe = obj.optInt("rpe", 7),
                            gymVisitCounted = obj.optBoolean("gymVisitCounted", true),
                            movesSummary = obj.optString("movesSummary", ""),
                            notes = obj.optString("notes", ""),
                            xpEarned = obj.optInt("xpEarned", 50),
                            lastUpdatedMs = obj.optLong("lastUpdatedMs", System.currentTimeMillis())
                        )
                    )
                    count++
                }
            }
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
