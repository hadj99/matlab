package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MoveDao {
    @Query("SELECT COUNT(*) FROM moves")
    suspend fun getMoveCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMovesIgnore(moves: List<MoveEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMove(move: MoveEntity)

    @Query("SELECT * FROM moves WHERE id = :moveId LIMIT 1")
    fun observeMoveById(moveId: String): Flow<MoveEntity?>

    @Query("SELECT * FROM moves WHERE id = :moveId LIMIT 1")
    suspend fun getMoveById(moveId: String): MoveEntity?

    @Query("SELECT * FROM moves ORDER BY name ASC")
    suspend fun getAllMovesOnce(): List<MoveEntity>

    @Query(
        """
        UPDATE moves
        SET name = :name,
            aliases = :aliases,
            category = :category,
            primaryStyle = :primaryStyle,
            stylesCsv = :stylesCsv,
            rankTier = :rankTier,
            sharedArtsExplanation = :sharedArtsExplanation,
            simpleExplanation = :simpleExplanation,
            effectivenessScore = :effectivenessScore,
            popularityScore = :popularityScore,
            flashinessScore = :flashinessScore,
            difficulty = :difficulty,
            difficultyOrder = :difficultyOrder,
            keyMechanics = :keyMechanics,
            commonMistakes = :commonMistakes,
            proExamples = :proExamples,
            setupPhase = :setupPhase,
            executionPhase = :executionPhase,
            recoveryPhase = :recoveryPhase,
            stressAreasCsv = :stressAreasCsv,
            stickmanPreset = :stickmanPreset
        WHERE id = :id
        """
    )
    suspend fun updateSeedMetadata(
        id: String,
        name: String,
        aliases: String,
        category: String,
        primaryStyle: String,
        stylesCsv: String,
        rankTier: String,
        sharedArtsExplanation: String,
        simpleExplanation: String,
        effectivenessScore: Int,
        popularityScore: Int,
        flashinessScore: Int,
        difficulty: String,
        difficultyOrder: Int,
        keyMechanics: String,
        commonMistakes: String,
        proExamples: String,
        setupPhase: String,
        executionPhase: String,
        recoveryPhase: String,
        stressAreasCsv: String,
        stickmanPreset: String
    )

    @Query(
        """
        SELECT * FROM moves
        WHERE (:category = '' OR :category = 'ALL' OR category = :category)
          AND (:styleFilter = '' OR :styleFilter = 'ALL' OR stylesCsv LIKE '%|' || :styleFilter || '|%')
          AND (:goalStatus = '' OR :goalStatus = 'ALL' OR goalStatus = :goalStatus)
          AND (:query = '' OR name LIKE '%' || :query || '%' OR aliases LIKE '%' || :query || '%' OR primaryStyle LIKE '%' || :query || '%' OR stylesCsv LIKE '%' || :query || '%')
        ORDER BY
          CASE WHEN :sortBy = 'effectiveness' THEN effectivenessScore END DESC,
          CASE WHEN :sortBy = 'popularity' THEN popularityScore END DESC,
          CASE WHEN :sortBy = 'flashiness' THEN flashinessScore END DESC,
          CASE WHEN :sortBy = 'difficulty' THEN difficultyOrder END ASC,
          CASE WHEN :sortBy = 'progress' THEN goalProgressOrder END DESC,
          name ASC
        LIMIT :limit OFFSET :offset
        """
    )
    suspend fun queryMovesPaged(
        category: String,
        styleFilter: String,
        goalStatus: String,
        query: String,
        sortBy: String,
        limit: Int,
        offset: Int
    ): List<MoveEntity>

    @Query(
        """
        SELECT COUNT(*) FROM moves
        WHERE (:category = '' OR :category = 'ALL' OR category = :category)
          AND (:styleFilter = '' OR :styleFilter = 'ALL' OR stylesCsv LIKE '%|' || :styleFilter || '|%')
          AND (:goalStatus = '' OR :goalStatus = 'ALL' OR goalStatus = :goalStatus)
          AND (:query = '' OR name LIKE '%' || :query || '%' OR aliases LIKE '%' || :query || '%' OR primaryStyle LIKE '%' || :query || '%' OR stylesCsv LIKE '%' || :query || '%')
        """
    )
    suspend fun countFilteredMoves(
        category: String,
        styleFilter: String,
        goalStatus: String,
        query: String
    ): Int

    @Query("SELECT * FROM moves WHERE attempts > 0 ORDER BY (CAST(landedCount AS REAL) / attempts) DESC, attempts DESC LIMIT :limit")
    fun observeAttemptedMoves(limit: Int = 50): Flow<List<MoveEntity>>

    @Query("SELECT * FROM moves WHERE attempts > 0")
    suspend fun getAttemptedMovesOnce(): List<MoveEntity>

    @Query("SELECT * FROM moves WHERE goalStatus != 'unlearned'")
    suspend fun getProgressedMovesOnce(): List<MoveEntity>

    @Query("SELECT COUNT(*) FROM moves WHERE goalStatus = 'mastered'")
    fun observeMasteredCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM moves WHERE goalStatus IN ('drilling', 'sparring_landed', 'mastered')")
    fun observeActiveCount(): Flow<Int>

    @Query(
        """
        UPDATE moves
        SET goalStatus = :status,
            goalProgressOrder = :progressOrder,
            xp = xp + :xpDelta,
            lastUpdatedMs = :updatedMs
        WHERE id = :moveId
        """
    )
    suspend fun updateMoveStatus(
        moveId: String,
        status: String,
        progressOrder: Int,
        xpDelta: Int,
        updatedMs: Long
    )

    @Query(
        """
        UPDATE moves
        SET attempts = attempts + :addAttempts,
            landedCount = landedCount + :addLanded,
            xp = xp + :xpDelta,
            lastUpdatedMs = :updatedMs
        WHERE id = :moveId
        """
    )
    suspend fun recordMoveReps(
        moveId: String,
        addAttempts: Int,
        addLanded: Int,
        xpDelta: Int,
        updatedMs: Long
    )

    @Query(
        """
        UPDATE moves
        SET goalStatus = :status,
            goalProgressOrder = :progressOrder,
            attempts = :attempts,
            landedCount = :landedCount,
            xp = :xp,
            lastUpdatedMs = :updatedMs
        WHERE id = :moveId AND lastUpdatedMs < :updatedMs
        """
    )
    suspend fun mergeRemoteProgressIfNewer(
        moveId: String,
        status: String,
        progressOrder: Int,
        attempts: Int,
        landedCount: Int,
        xp: Int,
        updatedMs: Long
    )
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM user_goals ORDER BY completed ASC, lastUpdatedMs DESC")
    fun observeGoals(): Flow<List<UserGoalEntity>>

    @Query("SELECT * FROM user_goals")
    suspend fun getAllOnce(): List<UserGoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: UserGoalEntity)

    @Query("DELETE FROM user_goals WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ComboDao {
    @Query("SELECT * FROM custom_combos ORDER BY lastUpdatedMs DESC")
    fun observeCombos(): Flow<List<CustomComboEntity>>

    @Query("SELECT * FROM custom_combos")
    suspend fun getAllOnce(): List<CustomComboEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(combo: CustomComboEntity)

    @Query("DELETE FROM custom_combos WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface GameplanDao {
    @Query("SELECT * FROM gameplans ORDER BY lastUpdatedMs DESC")
    fun observeGameplans(): Flow<List<GameplanEntity>>

    @Query("SELECT * FROM gameplans")
    suspend fun getAllOnce(): List<GameplanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(plan: GameplanEntity)

    @Query("DELETE FROM gameplans WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface TrainingLogDao {
    @Query("SELECT * FROM training_logs ORDER BY dateEpochMs DESC LIMIT 100")
    fun observeLogs(): Flow<List<TrainingLogEntity>>

    @Query("SELECT * FROM training_logs ORDER BY dateEpochMs DESC")
    suspend fun getAllOnce(): List<TrainingLogEntity>

    @Query("SELECT COUNT(*) FROM training_logs WHERE gymVisitCounted = 1")
    fun observeGymSessionLogsCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: TrainingLogEntity)

    @Query("DELETE FROM training_logs WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface SyncQueueDao {
    @Query("SELECT COUNT(*) FROM sync_queue")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT * FROM sync_queue ORDER BY createdAtMs ASC LIMIT 100")
    suspend fun getPendingBatch(): List<SyncQueueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(item: SyncQueueEntity)

    @Query("DELETE FROM sync_queue WHERE queueKey = :queueKey")
    suspend fun remove(queueKey: String)

    @Query("DELETE FROM sync_queue")
    suspend fun clearAll()
}
