package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "moves",
    indices = [
        Index(value = ["category"]),
        Index(value = ["difficultyOrder"]),
        Index(value = ["goalStatus"]),
        Index(value = ["effectivenessScore"]),
        Index(value = ["popularityScore"]),
        Index(value = ["flashinessScore"]),
        Index(value = ["name"])
    ]
)
data class MoveEntity(
    @PrimaryKey val id: String,
    val name: String,
    val aliases: String,
    val category: String,
    val primaryStyle: String,
    val stylesCsv: String, // Pipe-delimited e.g. "|MMA|Boxing|"
    val rankTier: String,
    val sharedArtsExplanation: String,
    val simpleExplanation: String,
    val effectivenessScore: Int,
    val popularityScore: Int,
    val flashinessScore: Int,
    val difficulty: String,
    val difficultyOrder: Int,
    val keyMechanics: String,
    val commonMistakes: String,
    val proExamples: String,
    val setupPhase: String,
    val executionPhase: String,
    val recoveryPhase: String,
    val stressAreasCsv: String, // Pipe-delimited e.g. "|Shin|Knee|"
    val stickmanPreset: String,
    val goalStatus: String = "unlearned",
    val goalProgressOrder: Int = 0,
    val attempts: Int = 0,
    val landedCount: Int = 0,
    val xp: Int = 0,
    val lastUpdatedMs: Long = 0L
)

@Entity(
    tableName = "user_goals",
    indices = [
        Index(value = ["completed"]),
        Index(value = ["lastUpdatedMs"])
    ]
)
data class UserGoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val targetCount: Int,
    val currentCount: Int,
    val targetDays: Int,
    val category: String,
    val completed: Boolean = false,
    val createdAtMs: Long,
    val lastUpdatedMs: Long
)

@Entity(
    tableName = "custom_combos",
    indices = [
        Index(value = ["mode"]),
        Index(value = ["lastUpdatedMs"])
    ]
)
data class CustomComboEntity(
    @PrimaryKey val id: String,
    val name: String,
    val mode: String, // Striking, Grappling, Hybrid MMA
    val stepsSummary: String,
    val transitionNotes: String,
    val aiVerified: Boolean = false,
    val aiFeedback: String = "",
    val createdAtMs: Long,
    val lastUpdatedMs: Long
)

@Entity(
    tableName = "gameplans",
    indices = [Index(value = ["lastUpdatedMs"])]
)
data class GameplanEntity(
    @PrimaryKey val id: String,
    val opponentName: String,
    val experience: String,
    val stance: String,
    val primaryStyle: String,
    val heightCm: Int,
    val reachCm: Int,
    val weightClass: String,
    val tendencies: String,
    val planSummary: String,
    val createdAtMs: Long,
    val lastUpdatedMs: Long
)

@Entity(
    tableName = "training_logs",
    indices = [Index(value = ["dateEpochMs"])]
)
data class TrainingLogEntity(
    @PrimaryKey val id: String,
    val dateEpochMs: Long,
    val sessionType: String,
    val durationMinutes: Int,
    val rpe: Int,
    val gymVisitCounted: Boolean,
    val movesSummary: String,
    val notes: String,
    val xpEarned: Int,
    val lastUpdatedMs: Long
)

@Entity(
    tableName = "sync_queue",
    indices = [Index(value = ["createdAtMs"])]
)
data class SyncQueueEntity(
    @PrimaryKey val queueKey: String, // e.g. "moveProgress:jab"
    val entityType: String, // profile, moveProgress, goal, combo, gameplan, trainingLog
    val docId: String,
    val operation: String, // UPSERT or DELETE
    val payloadJson: String,
    val createdAtMs: Long
)
