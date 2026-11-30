package com.example.domain

import com.example.data.local.AthleteProfilePrefs
import com.example.data.local.CustomComboEntity
import com.example.data.local.GameplanEntity
import com.example.data.local.MoveEntity
import com.example.data.local.TrainingLogEntity
import com.example.data.local.UserGoalEntity
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BackupExporter {

    fun exportJson(
        profile: AthleteProfilePrefs,
        progressedMoves: List<MoveEntity>,
        goals: List<UserGoalEntity>,
        combos: List<CustomComboEntity>,
        gameplans: List<GameplanEntity>,
        logs: List<TrainingLogEntity>
    ): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAtMs", System.currentTimeMillis())

        root.put("profile", JSONObject().apply {
            put("displayName", profile.displayName)
            put("stance", profile.stance)
            put("heightCm", profile.heightCm)
            put("reachCm", profile.reachCm)
            put("gymVisitCount", profile.gymVisitCount)
            put("totalXp", profile.totalXp)
            put("soreAreas", JSONArray(profile.soreAreas.toList()))
        })

        root.put("moveProgress", JSONArray().apply {
            progressedMoves.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("goalStatus", m.goalStatus)
                    put("attempts", m.attempts)
                    put("landedCount", m.landedCount)
                    put("xp", m.xp)
                    put("lastUpdatedMs", m.lastUpdatedMs)
                })
            }
        })

        root.put("goals", JSONArray().apply {
            goals.forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id)
                    put("title", g.title)
                    put("targetCount", g.targetCount)
                    put("currentCount", g.currentCount)
                    put("targetDays", g.targetDays)
                    put("category", g.category)
                    put("completed", g.completed)
                    put("createdAtMs", g.createdAtMs)
                    put("lastUpdatedMs", g.lastUpdatedMs)
                })
            }
        })

        root.put("combos", JSONArray().apply {
            combos.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("mode", c.mode)
                    put("stepsSummary", c.stepsSummary)
                    put("transitionNotes", c.transitionNotes)
                    put("aiVerified", c.aiVerified)
                    put("aiFeedback", c.aiFeedback)
                    put("createdAtMs", c.createdAtMs)
                    put("lastUpdatedMs", c.lastUpdatedMs)
                })
            }
        })

        root.put("gameplans", JSONArray().apply {
            gameplans.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("opponentName", p.opponentName)
                    put("experience", p.experience)
                    put("stance", p.stance)
                    put("primaryStyle", p.primaryStyle)
                    put("heightCm", p.heightCm)
                    put("reachCm", p.reachCm)
                    put("weightClass", p.weightClass)
                    put("tendencies", p.tendencies)
                    put("planSummary", p.planSummary)
                    put("createdAtMs", p.createdAtMs)
                    put("lastUpdatedMs", p.lastUpdatedMs)
                })
            }
        })

        root.put("trainingLogs", JSONArray().apply {
            logs.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id)
                    put("dateEpochMs", l.dateEpochMs)
                    put("sessionType", l.sessionType)
                    put("durationMinutes", l.durationMinutes)
                    put("rpe", l.rpe)
                    put("gymVisitCounted", l.gymVisitCounted)
                    put("movesSummary", l.movesSummary)
                    put("notes", l.notes)
                    put("xpEarned", l.xpEarned)
                    put("lastUpdatedMs", l.lastUpdatedMs)
                })
            }
        })

        return root.toString(2)
    }

    fun exportTrainingLogsCsv(logs: List<TrainingLogEntity>): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("date,session_type,duration_min,rpe,gym_visit_counted,xp_earned,moves_summary,notes")
        for (l in logs) {
            val dateStr = fmt.format(Date(l.dateEpochMs))
            sb.appendLine(
                listOf(
                    csvEscape(dateStr),
                    csvEscape(l.sessionType),
                    l.durationMinutes.toString(),
                    l.rpe.toString(),
                    l.gymVisitCounted.toString(),
                    l.xpEarned.toString(),
                    csvEscape(l.movesSummary),
                    csvEscape(l.notes)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        val cleaned = value.replace("\"", "\"\"")
        return "\"$cleaned\""
    }
}
