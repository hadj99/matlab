package com.example.data.remote

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val AI_TAG = "GeminiCoachService"
private const val AI_TIMEOUT_MS = 60_000L
private const val REST_MODEL = "gemini-2.5-flash"

data class ComboVerificationResult(
    val realistic: Boolean,
    val score: Int,
    val verdictSummary: String,
    val biomechanicsNotes: String,
    val counterRisks: String,
    val suggestedUpgrade: String
)

data class CoachInsightsResult(
    val headline: String,
    val strengthsSummary: String,
    val priorityFix: String,
    val nextSessionFocus: String
)

/**
 * Gemini AI Coach powered by Firebase AI Logic (`Firebase.ai` + App Check) by default,
 * with optional user-supplied Gemini API key routing when pasted in Settings.
 */
class GeminiCoachService {

    private val systemPromptText =
        "You are an elite, concise MMA Head Coach covering Boxing, Muay Thai/Kickboxing, " +
            "Taekwondo, Karate Kyokushin, Wrestling, Judo, BJJ, and MMA. Give practical, biomechanically " +
            "realistic advice tailored to the athlete's real stats, gym visits, and soreness. " +
            "Never recommend fantasy or unrealistic sequences. Keep answers direct and structured."

    private val chatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = content { text(systemPromptText) }
        )
    }

    private val comboVerifierModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "realistic" to Schema.boolean(description = "True if combo transitions are realistic in live MMA/combat sports"),
                "score" to Schema.integer(description = "Effectiveness score 1 to 100"),
                "verdictSummary" to Schema.string(description = "1-2 sentence assessment of why this combo works or breaks down"),
                "biomechanicsNotes" to Schema.string(description = "Weight transfer, stance, and range continuity check"),
                "counterRisks" to Schema.string(description = "What opponent counters to watch out for"),
                "suggestedUpgrade" to Schema.string(description = "A realistic improvement or feint/transition addition")
            )
        )
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    private val insightsModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "headline" to Schema.string(description = "Short headline summarizing current training trajectory"),
                "strengthsSummary" to Schema.string(description = "What techniques and habits are trending strongest"),
                "priorityFix" to Schema.string(description = "Specific low-accuracy move or gap to drill next"),
                "nextSessionFocus" to Schema.string(description = "Concrete 3-step next mat session prescription")
            )
        )
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    suspend fun verifyCombo(
        comboName: String,
        mode: String,
        steps: List<String>,
        transitionNotes: String,
        customApiKey: String = ""
    ): Result<ComboVerificationResult> {
        return try {
            val prompt = buildString {
                appendLine("Evaluate this MMA/combat sports combination for realism, range continuity, and tactical effectiveness.")
                appendLine("Combo Name: $comboName")
                appendLine("Mode: $mode")
                appendLine("Sequence: ${steps.joinToString(" -> ")}")
                if (transitionNotes.isNotBlank()) {
                    appendLine("Planned Transition Notes: $transitionNotes")
                }
                appendLine("Be strict: flag unrealistic stance leaps, awkward weight shifts, or takedown/submission gaps.")
                if (customApiKey.isNotBlank()) {
                    appendLine("Return ONLY valid JSON with keys: realistic (boolean), score (int 1-100), verdictSummary (string), biomechanicsNotes (string), counterRisks (string), suggestedUpgrade (string).")
                }
            }

            val rawJson = if (customApiKey.isNotBlank()) {
                callDirectGeminiRest(customApiKey.trim(), prompt, expectJson = true)
            } else {
                val response = withTimeout(AI_TIMEOUT_MS) {
                    comboVerifierModel.generateContent(prompt)
                }
                response.text ?: throw IllegalStateException("Gemini returned an empty response.")
            }
            val json = JSONObject(extractJsonObject(rawJson))
            Result.success(
                ComboVerificationResult(
                    realistic = json.optBoolean("realistic", true),
                    score = json.optInt("score", 75).coerceIn(1, 100),
                    verdictSummary = json.optString("verdictSummary", ""),
                    biomechanicsNotes = json.optString("biomechanicsNotes", ""),
                    counterRisks = json.optString("counterRisks", ""),
                    suggestedUpgrade = json.optString("suggestedUpgrade", "")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Combo verification timed out", e)
            Result.failure(Exception("AI Coach timed out after 60s. Check connection and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Combo verification failed", e)
            Result.failure(e)
        }
    }

    suspend fun generatePersonalizedInsights(
        gymVisits: Int,
        sessionCount: Int,
        moveAccuracySummary: String,
        soreAreas: Set<String>,
        customApiKey: String = ""
    ): Result<CoachInsightsResult> {
        return try {
            val prompt = buildString {
                appendLine("Analyze this athlete's real MMA training metrics and generate personalized coaching insights:")
                appendLine("- Gym Visits Counted: $gymVisits")
                appendLine("- Total Logged Sessions: $sessionCount")
                appendLine("- Active Soreness Areas: ${if (soreAreas.isEmpty()) "None" else soreAreas.joinToString(", ")}")
                appendLine("- Specific Technique Success Rates (landed/attempts):")
                appendLine(moveAccuracySummary.ifBlank { "No specific reps logged yet—recommend foundational Boxing/Muay Thai/Taekwondo/Wrestling accuracy benchmarks." })
                if (customApiKey.isNotBlank()) {
                    appendLine("Return ONLY valid JSON with keys: headline, strengthsSummary, priorityFix, nextSessionFocus (all strings).")
                }
            }
            val rawJson = if (customApiKey.isNotBlank()) {
                callDirectGeminiRest(customApiKey.trim(), prompt, expectJson = true)
            } else {
                val response = withTimeout(AI_TIMEOUT_MS) {
                    insightsModel.generateContent(prompt)
                }
                response.text ?: throw IllegalStateException("Gemini returned an empty response.")
            }
            val json = JSONObject(extractJsonObject(rawJson))
            Result.success(
                CoachInsightsResult(
                    headline = json.optString("headline", "Training Trajectory"),
                    strengthsSummary = json.optString("strengthsSummary", ""),
                    priorityFix = json.optString("priorityFix", ""),
                    nextSessionFocus = json.optString("nextSessionFocus", "")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Personalized insights timed out", e)
            Result.failure(Exception("AI Coach timed out after 60s. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Personalized insights failed", e)
            Result.failure(e)
        }
    }

    fun streamStrategyPrompt(prompt: String, customApiKey: String = ""): Flow<String> = flow {
        val cleanKey = customApiKey.trim()
        if (cleanKey.isNotBlank()) {
            val text = callDirectGeminiRest(cleanKey, prompt, expectJson = false)
            emit(text)
            return@flow
        }
        val responseBuilder = StringBuilder()
        try {
            withTimeout(AI_TIMEOUT_MS) {
                chatModel.generateContentStream(prompt).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        responseBuilder.append(piece)
                        emit(responseBuilder.toString())
                    }
                }
            }
            if (responseBuilder.isBlank()) {
                throw IllegalStateException("Gemini returned an empty response.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Streaming timed out", e)
            throw Exception("AI Coach request timed out after 60s.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Streaming failed", e)
            throw e
        }
    }

    private suspend fun callDirectGeminiRest(
        apiKey: String,
        prompt: String,
        expectJson: Boolean
    ): String = withTimeout(AI_TIMEOUT_MS) {
        withContext(Dispatchers.IO) {
            val endpoint = URL("https://generativelanguage.googleapis.com/v1beta/models/$REST_MODEL:generateContent")
            val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 55_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("X-goog-api-key", apiKey)
            }
            try {
                val body = JSONObject().apply {
                    put(
                        "systemInstruction",
                        JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPromptText)))
                    )
                    put(
                        "contents",
                        JSONArray().put(
                            JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                        )
                    )
                    if (expectJson) {
                        put("generationConfig", JSONObject().put("responseMimeType", "application/json"))
                    }
                }
                conn.outputStream.use { os ->
                    os.write(body.toString().toByteArray(Charsets.UTF_8))
                }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    val errMsg = try {
                        JSONObject(responseText).optJSONObject("error")?.optString("message").orEmpty()
                    } catch (_: Exception) {
                        ""
                    }
                    throw IllegalStateException(
                        errMsg.ifBlank { "Gemini API error (HTTP $code). Check your API key in Settings." }
                    )
                }
                val parsed = JSONObject(responseText)
                val text = parsed.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    .orEmpty()
                if (text.isBlank()) {
                    throw IllegalStateException("Gemini returned an empty response.")
                }
                text
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
    }
}
