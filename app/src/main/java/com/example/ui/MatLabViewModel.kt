package com.example.ui

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MatLabRepository
import com.example.data.local.AthleteProfilePrefs
import com.example.data.local.CustomComboEntity
import com.example.data.local.GameplanEntity
import com.example.data.local.MoveEntity
import com.example.data.local.TrainingLogEntity
import com.example.data.local.UserGoalEntity
import com.example.data.model.GoalStatus
import com.example.data.model.SortOption
import com.example.data.remote.AuthManager
import com.example.data.remote.CoachInsightsResult
import com.example.data.remote.ComboVerificationResult
import com.example.data.remote.GeminiCoachService
import com.example.domain.GameplanEngine
import com.example.domain.GeneratedGameplan
import com.example.domain.OpponentInput
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

sealed interface AsyncUiState<out T> {
    data object Idle : AsyncUiState<Nothing>
    data object Loading : AsyncUiState<Nothing>
    data class Success<T>(val data: T) : AsyncUiState<T>
    data class Error(val message: String) : AsyncUiState<Nothing>
}

data class MoveLibraryUiState(
    val moves: List<MoveEntity> = emptyList(),
    val totalCount: Int = 0,
    val selectedCategory: String = "ALL",
    val selectedStyle: String = "ALL",
    val selectedGoalStatus: String = "ALL",
    val searchQuery: String = "",
    val sortOption: SortOption = SortOption.EFFECTIVENESS,
    val isLoading: Boolean = false,
    val hasMore: Boolean = false
)

data class TimerUiState(
    val modeLabel: String = "MMA Sparring Rounds",
    val isRunning: Boolean = false,
    val isRestPhase: Boolean = false,
    val currentRound: Int = 1,
    val totalRounds: Int = 3,
    val workSeconds: Int = 180,
    val restSeconds: Int = 60,
    val remainingSeconds: Int = 180,
    val calloutSteps: List<String> = emptyList(),
    val activeCalloutStep: String = "",
    val voiceEnabled: Boolean = true,
    val finished: Boolean = false
)

data class CoachChatMessage(
    val isUser: Boolean,
    val text: String
)

class MatLabViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MatLabRepository(application)
    private val geminiCoach = GeminiCoachService()

    val profileState: StateFlow<AthleteProfilePrefs> = repository.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AthleteProfilePrefs())

    val goalsState: StateFlow<List<UserGoalEntity>> = repository.goalsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val combosState: StateFlow<List<CustomComboEntity>> = repository.combosFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gameplansState: StateFlow<List<GameplanEntity>> = repository.gameplansFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val logsState: StateFlow<List<TrainingLogEntity>> = repository.logsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val masteredCountState: StateFlow<Int> = repository.masteredCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val activeMoveCountState: StateFlow<Int> = repository.activeMoveCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val attemptedMovesState: StateFlow<List<MoveEntity>> = repository.attemptedMovesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingSyncCountState: StateFlow<Int> = repository.pendingSyncCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val currentUserState: StateFlow<FirebaseUser?> = AuthManager.authStateFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _allMovesPicker = MutableStateFlow<List<MoveEntity>>(emptyList())
    val allMovesPicker: StateFlow<List<MoveEntity>> = _allMovesPicker.asStateFlow()

    private val _libraryState = MutableStateFlow(MoveLibraryUiState())
    val libraryState: StateFlow<MoveLibraryUiState> = _libraryState.asStateFlow()

    private val _timerState = MutableStateFlow(TimerUiState())
    val timerState: StateFlow<TimerUiState> = _timerState.asStateFlow()

    private val _comboVerifyState = MutableStateFlow<AsyncUiState<ComboVerificationResult>>(AsyncUiState.Idle)
    val comboVerifyState: StateFlow<AsyncUiState<ComboVerificationResult>> = _comboVerifyState.asStateFlow()

    private val _coachInsightsState = MutableStateFlow<AsyncUiState<CoachInsightsResult>>(AsyncUiState.Idle)
    val coachInsightsState: StateFlow<AsyncUiState<CoachInsightsResult>> = _coachInsightsState.asStateFlow()

    private val _generatedGameplan = MutableStateFlow<GeneratedGameplan?>(null)
    val generatedGameplan: StateFlow<GeneratedGameplan?> = _generatedGameplan.asStateFlow()

    private val _lastOpponentInput = MutableStateFlow<OpponentInput?>(null)
    val lastOpponentInput: StateFlow<OpponentInput?> = _lastOpponentInput.asStateFlow()

    private val _aiGameplanNotesState = MutableStateFlow<AsyncUiState<String>>(AsyncUiState.Idle)
    val aiGameplanNotesState: StateFlow<AsyncUiState<String>> = _aiGameplanNotesState.asStateFlow()

    private val _coachMessages = MutableStateFlow<List<CoachChatMessage>>(
        listOf(
            CoachChatMessage(
                isUser = false,
                text = "Coach online. Ask about striking setups, takedown chains, cage escapes, or how to adjust around soreness."
            )
        )
    )
    val coachMessages: StateFlow<List<CoachChatMessage>> = _coachMessages.asStateFlow()

    private val _isChatStreaming = MutableStateFlow(false)
    val isChatStreaming: StateFlow<Boolean> = _isChatStreaming.asStateFlow()

    private val _syncState = MutableStateFlow<AsyncUiState<String>>(AsyncUiState.Idle)
    val syncState: StateFlow<AsyncUiState<String>> = _syncState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var timerJob: Job? = null
    private var chatJob: Job? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val pageSize = 20
    private var currentOffset = 0

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            _allMovesPicker.value = repository.getAllMoveNamesOnce()
            loadMoves(reset = true)
        }
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(getApplication()) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                ttsReady = true
            }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    // --- Move Library & Detail ---

    fun setCategoryFilter(category: String) {
        _libraryState.update { it.copy(selectedCategory = category) }
        loadMoves(reset = true)
    }

    fun setStyleFilter(style: String) {
        _libraryState.update { it.copy(selectedStyle = style) }
        loadMoves(reset = true)
    }

    fun setGoalStatusFilter(goalStatus: String) {
        _libraryState.update { it.copy(selectedGoalStatus = goalStatus) }
        loadMoves(reset = true)
    }

    fun setSearchQuery(query: String) {
        _libraryState.update { it.copy(searchQuery = query) }
        loadMoves(reset = true)
    }

    fun setSortOption(sortOption: SortOption) {
        _libraryState.update { it.copy(sortOption = sortOption) }
        loadMoves(reset = true)
    }

    fun loadMoves(reset: Boolean) {
        viewModelScope.launch {
            if (reset) currentOffset = 0
            _libraryState.update { it.copy(isLoading = true) }
            val state = _libraryState.value
            val (items, total) = repository.queryMovesPaged(
                category = state.selectedCategory,
                styleFilter = state.selectedStyle,
                goalStatus = state.selectedGoalStatus,
                query = state.searchQuery,
                sortOption = state.sortOption,
                pageSize = pageSize,
                offset = currentOffset
            )
            val combined = if (reset) items else state.moves + items
            currentOffset += items.size
            _libraryState.update {
                it.copy(
                    moves = combined,
                    totalCount = total,
                    isLoading = false,
                    hasMore = combined.size < total
                )
            }
        }
    }

    fun observeMove(moveId: String): Flow<MoveEntity?> = repository.observeMove(moveId)

    fun updateMoveGoalStatus(moveId: String, status: GoalStatus) {
        viewModelScope.launch {
            repository.updateMoveGoalStatus(moveId, status)
            _allMovesPicker.value = repository.getAllMoveNamesOnce()
            refreshCurrentLibraryPage()
            _statusBanner.value = "Updated status to ${status.label}"
        }
    }

    fun recordMoveAccuracyReps(moveId: String, attempts: Int, landed: Int) {
        viewModelScope.launch {
            repository.recordMoveAccuracyReps(moveId, attempts, landed)
            _allMovesPicker.value = repository.getAllMoveNamesOnce()
            refreshCurrentLibraryPage()
            _statusBanner.value = "Logged $landed/$attempts landed reps"
        }
    }

    private suspend fun refreshCurrentLibraryPage() {
        val state = _libraryState.value
        val limit = maxOf(pageSize, state.moves.size)
        val (items, total) = repository.queryMovesPaged(
            category = state.selectedCategory,
            styleFilter = state.selectedStyle,
            goalStatus = state.selectedGoalStatus,
            query = state.searchQuery,
            sortOption = state.sortOption,
            pageSize = limit,
            offset = 0
        )
        currentOffset = items.size
        _libraryState.update {
            it.copy(moves = items, totalCount = total, hasMore = items.size < total)
        }
    }

    // --- Dashboard, Goals & Soreness ---

    fun quickGymCheckIn() {
        viewModelScope.launch {
            repository.quickGymCheckIn()
            _statusBanner.value = "Gym visit +1 logged (+50 XP)"
        }
    }

    fun toggleSoreArea(area: String) {
        viewModelScope.launch {
            repository.toggleSoreArea(area)
        }
    }

    fun saveGoal(title: String, targetCount: Int, targetDays: Int, category: String) {
        viewModelScope.launch {
            repository.saveGoal(
                title = title,
                targetCount = targetCount,
                currentCount = 0,
                targetDays = targetDays,
                category = category
            )
            _statusBanner.value = "Goal added"
        }
    }

    fun incrementGoal(goal: UserGoalEntity) {
        viewModelScope.launch {
            repository.incrementGoalProgress(goal, 1)
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch {
            repository.deleteGoal(goalId)
        }
    }

    // --- Combos & Gemini Verification ---

    fun verifyComboWithGemini(
        comboName: String,
        mode: String,
        steps: List<String>,
        transitionNotes: String
    ) {
        if (steps.isEmpty()) {
            _comboVerifyState.value = AsyncUiState.Error("Add at least 1 move or feint to verify.")
            return
        }
        viewModelScope.launch {
            _comboVerifyState.value = AsyncUiState.Loading
            val res = geminiCoach.verifyCombo(
                comboName = comboName.ifBlank { "Custom Combo" },
                mode = mode,
                steps = steps,
                transitionNotes = transitionNotes,
                customApiKey = profileState.value.customGeminiApiKey
            )
            _comboVerifyState.value = res.fold(
                onSuccess = { AsyncUiState.Success(it) },
                onFailure = { AsyncUiState.Error(it.message ?: "Verification failed") }
            )
        }
    }

    fun resetComboVerifyState() {
        _comboVerifyState.value = AsyncUiState.Idle
    }

    fun saveCustomCombo(
        name: String,
        mode: String,
        steps: List<String>,
        transitionNotes: String,
        verification: ComboVerificationResult?
    ) {
        if (steps.isEmpty()) return
        viewModelScope.launch {
            val feedback = if (verification != null) {
                "Score ${verification.score}/100: ${verification.verdictSummary} Upgrade: ${verification.suggestedUpgrade}"
            } else ""
            repository.saveCustomCombo(
                name = name,
                mode = mode,
                stepsSummary = steps.joinToString(" -> "),
                transitionNotes = transitionNotes,
                aiVerified = verification?.realistic == true,
                aiFeedback = feedback
            )
            _comboVerifyState.value = AsyncUiState.Idle
            _statusBanner.value = "Combo saved to library"
        }
    }

    fun deleteCombo(comboId: String) {
        viewModelScope.launch {
            repository.deleteCombo(comboId)
        }
    }

    // --- Conditioning & Round / Callout Timer ---

    fun configureTimer(
        modeLabel: String,
        workSeconds: Int,
        restSeconds: Int,
        totalRounds: Int,
        calloutSteps: List<String> = emptyList(),
        autoStart: Boolean = true
    ) {
        timerJob?.cancel()
        _timerState.value = TimerUiState(
            modeLabel = modeLabel,
            isRunning = false,
            isRestPhase = false,
            currentRound = 1,
            totalRounds = totalRounds.coerceIn(1, 12),
            workSeconds = workSeconds.coerceIn(10, 600),
            restSeconds = restSeconds.coerceIn(5, 300),
            remainingSeconds = workSeconds.coerceIn(10, 600),
            calloutSteps = calloutSteps,
            activeCalloutStep = calloutSteps.firstOrNull().orEmpty(),
            voiceEnabled = _timerState.value.voiceEnabled,
            finished = false
        )
        if (autoStart) startTimer()
    }

    fun toggleTimerVoice() {
        _timerState.update { it.copy(voiceEnabled = !it.voiceEnabled) }
    }

    fun startTimer() {
        if (_timerState.value.isRunning) return
        if (_timerState.value.finished) {
            val s = _timerState.value
            _timerState.value = s.copy(
                currentRound = 1,
                isRestPhase = false,
                remainingSeconds = s.workSeconds,
                finished = false
            )
        }
        _timerState.update { it.copy(isRunning = true) }
        vibratePulse(80L)
        speakIfEnabled("Round ${_timerState.value.currentRound}, work")

        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var tickCounter = 0
            while (_timerState.value.isRunning) {
                delay(1000L)
                tickCounter++
                val current = _timerState.value
                if (!current.isRunning) break

                if (current.remainingSeconds > 1) {
                    val nextSec = current.remainingSeconds - 1
                    var nextStep = current.activeCalloutStep
                    if (!current.isRestPhase && current.calloutSteps.isNotEmpty() && tickCounter % 4 == 0) {
                        val idx = (tickCounter / 4) % current.calloutSteps.size
                        nextStep = current.calloutSteps[idx]
                        speakIfEnabled(nextStep)
                    }
                    _timerState.update { it.copy(remainingSeconds = nextSec, activeCalloutStep = nextStep) }
                } else {
                    vibratePulse(180L)
                    if (!current.isRestPhase) {
                        if (current.currentRound >= current.totalRounds) {
                            speakIfEnabled("Time! Workout complete")
                            _timerState.update {
                                it.copy(isRunning = false, remainingSeconds = 0, finished = true)
                            }
                        } else {
                            speakIfEnabled("Rest")
                            _timerState.update {
                                it.copy(
                                    isRestPhase = true,
                                    remainingSeconds = current.restSeconds,
                                    activeCalloutStep = "Recover & Breathe"
                                )
                            }
                        }
                    } else {
                        val nextRound = current.currentRound + 1
                        speakIfEnabled("Round $nextRound, go")
                        _timerState.update {
                            it.copy(
                                isRestPhase = false,
                                currentRound = nextRound,
                                remainingSeconds = current.workSeconds,
                                activeCalloutStep = current.calloutSteps.firstOrNull().orEmpty()
                            )
                        }
                    }
                }
            }
        }
    }

    fun pauseTimer() {
        timerJob?.cancel()
        _timerState.update { it.copy(isRunning = false) }
    }

    fun resetTimer() {
        timerJob?.cancel()
        _timerState.update {
            it.copy(
                isRunning = false,
                isRestPhase = false,
                currentRound = 1,
                remainingSeconds = it.workSeconds,
                finished = false
            )
        }
    }

    private fun speakIfEnabled(text: String) {
        if (_timerState.value.voiceEnabled && ttsReady && text.isNotBlank()) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "matlab_cue")
        }
    }

    private fun vibratePulse(ms: Long) {
        try {
            val ctx = getApplication<Application>()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(ms)
                }
            }
        } catch (_: Exception) {
        }
    }

    // --- Gameplan Engine ---

    fun generateOfflineGameplan(input: OpponentInput) {
        _lastOpponentInput.value = input
        _generatedGameplan.value = GameplanEngine.generate(input)
        _aiGameplanNotesState.value = AsyncUiState.Idle
    }

    fun enhanceGameplanWithGemini() {
        val input = _lastOpponentInput.value ?: return
        val base = _generatedGameplan.value ?: return
        viewModelScope.launch {
            _aiGameplanNotesState.value = AsyncUiState.Loading
            val prompt = buildString {
                appendLine("Review and sharpen this MMA tactical gameplan in 4 concise bullet points:")
                appendLine("Athlete: ${input.userStance}, ${input.userHeightCm}cm tall, ${input.userReachCm}cm reach.")
                appendLine("Opponent (${input.opponentName}): ${input.experience}, ${input.weightClass}, ${input.opponentStance}, ${input.primaryStyle}, ${input.opponentHeightCm}cm tall, ${input.opponentReachCm}cm reach.")
                appendLine("Tendencies: ${input.tendencies.joinToString(", ").ifBlank { "Balanced" }}")
                appendLine("Base Offline Plan:\n${base.toSummaryText()}")
            }
            val buffer = StringBuilder()
            try {
                geminiCoach.streamStrategyPrompt(prompt, profileState.value.customGeminiApiKey).collect { accumulated ->
                    buffer.clear()
                    buffer.append(accumulated)
                    _aiGameplanNotesState.value = AsyncUiState.Success(accumulated)
                }
            } catch (e: Exception) {
                _aiGameplanNotesState.value = AsyncUiState.Error(e.message ?: "Could not connect to AI Coach")
            }
        }
    }

    fun saveGeneratedGameplan() {
        val input = _lastOpponentInput.value ?: return
        val base = _generatedGameplan.value ?: return
        val aiAddOn = (_aiGameplanNotesState.value as? AsyncUiState.Success)?.data
        val fullSummary = buildString {
            append(base.toSummaryText())
            if (!aiAddOn.isNullOrBlank()) {
                appendLine()
                appendLine("GEMINI COACH REFINEMENT:")
                append(aiAddOn)
            }
        }
        viewModelScope.launch {
            repository.saveGameplan(
                opponentName = input.opponentName,
                experience = input.experience,
                stance = input.opponentStance,
                primaryStyle = input.primaryStyle,
                heightCm = input.opponentHeightCm,
                reachCm = input.opponentReachCm,
                weightClass = input.weightClass,
                tendencies = input.tendencies.joinToString(", "),
                planSummary = fullSummary
            )
            _statusBanner.value = "Gameplan saved"
        }
    }

    fun deleteGameplan(planId: String) {
        viewModelScope.launch {
            repository.deleteGameplan(planId)
        }
    }

    // --- Logs & Gemini AI Coach ---

    fun logTrainingSession(
        sessionType: String,
        durationMinutes: Int,
        rpe: Int,
        countAsGymVisit: Boolean,
        movesSummary: String,
        notes: String,
        drilledMoveId: String? = null,
        moveAttempts: Int = 0,
        moveLanded: Int = 0
    ) {
        viewModelScope.launch {
            repository.logTrainingSession(
                sessionType = sessionType,
                durationMinutes = durationMinutes,
                rpe = rpe,
                countAsGymVisit = countAsGymVisit,
                movesSummary = movesSummary,
                notes = notes,
                drilledMoveId = drilledMoveId,
                moveAttempts = moveAttempts,
                moveLanded = moveLanded
            )
            _allMovesPicker.value = repository.getAllMoveNamesOnce()
            refreshCurrentLibraryPage()
            _statusBanner.value = if (countAsGymVisit) "Session & Gym Visit +1 logged" else "Session logged"
        }
    }

    fun generatePersonalizedInsights() {
        viewModelScope.launch {
            _coachInsightsState.value = AsyncUiState.Loading
            val prof = profileState.value
            val sessionCount = logsState.value.size
            val stats = repository.buildTechniqueStatsSummary()
            val res = geminiCoach.generatePersonalizedInsights(
                gymVisits = prof.gymVisitCount,
                sessionCount = sessionCount,
                moveAccuracySummary = stats,
                soreAreas = prof.soreAreas,
                customApiKey = prof.customGeminiApiKey
            )
            _coachInsightsState.value = res.fold(
                onSuccess = { AsyncUiState.Success(it) },
                onFailure = { AsyncUiState.Error(it.message ?: "Failed to generate insights") }
            )
        }
    }

    fun sendCoachChatMessage(userText: String) {
        val clean = userText.trim()
        if (clean.isBlank() || _isChatStreaming.value) return
        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            _isChatStreaming.value = true
            _coachMessages.update { it + CoachChatMessage(isUser = true, text = clean) + CoachChatMessage(isUser = false, text = "...") }
            val prof = profileState.value
            val accuracySummary = repository.buildTechniqueStatsSummary()
            val fullPrompt = buildString {
                appendLine("Fighter Context: ${prof.displayName}, Stance=${prof.stance}, Height=${prof.heightCm}cm, Reach=${prof.reachCm}cm, GymVisits=${prof.gymVisitCount}, SoreAreas=${prof.soreAreas.joinToString(", ").ifBlank { "None" }}")
                if (accuracySummary.isNotBlank()) {
                    appendLine("Logged Technique Success Rates:\n$accuracySummary")
                }
                appendLine("Question: $clean")
            }
            try {
                geminiCoach.streamStrategyPrompt(fullPrompt, prof.customGeminiApiKey).collect { text ->
                    _coachMessages.update { list ->
                        if (list.isEmpty()) list else list.dropLast(1) + CoachChatMessage(isUser = false, text = text)
                    }
                }
            } catch (e: Exception) {
                _coachMessages.update { list ->
                    val errText = "Coach error: ${e.message ?: "Unable to reach Gemini Coach"}"
                    if (list.isEmpty()) list else list.dropLast(1) + CoachChatMessage(isUser = false, text = errText)
                }
            } finally {
                _isChatStreaming.value = false
            }
        }
    }

    // --- Profile, Sync & Backup ---

    fun syncWithCloud() {
        viewModelScope.launch {
            _syncState.value = AsyncUiState.Loading
            val result = repository.syncWithCloud()
            _syncState.value = result.fold(
                onSuccess = { count ->
                    refreshCurrentLibraryPage()
                    _allMovesPicker.value = repository.getAllMoveNamesOnce()
                    AsyncUiState.Success("Synced $count item(s)")
                },
                onFailure = { e -> AsyncUiState.Error(e.message ?: "Sync failed") }
            )
        }
    }

    fun updateAthleteProfile(displayName: String, stance: String, heightCm: Int, reachCm: Int) {
        viewModelScope.launch {
            repository.updateAthleteProfile(displayName, stance, heightCm, reachCm)
            _statusBanner.value = "Fighter profile saved"
        }
    }

    fun setLowPowerCamera(enabled: Boolean) {
        viewModelScope.launch {
            repository.setLowPowerCamera(enabled)
        }
    }

    fun setDynamicMaterialYou(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDynamicMaterialYou(enabled)
        }
    }

    fun saveCustomGeminiApiKey(apiKey: String) {
        viewModelScope.launch {
            repository.setCustomGeminiApiKey(apiKey)
            _statusBanner.value = if (apiKey.isBlank()) {
                "Cleared custom key — using built-in keyless Firebase AI"
            } else {
                "Gemini API key saved locally on device"
            }
        }
    }

    suspend fun exportJsonBackup(): String = repository.exportJsonBackup()
    suspend fun exportLogsCsv(): String = repository.exportLogsCsv()

    fun importJsonBackup(jsonText: String) {
        viewModelScope.launch {
            val res = repository.importJsonBackup(jsonText)
            res.fold(
                onSuccess = { count ->
                    refreshCurrentLibraryPage()
                    _allMovesPicker.value = repository.getAllMoveNamesOnce()
                    _statusBanner.value = "Restored $count records from backup"
                },
                onFailure = { e ->
                    _statusBanner.value = "Import failed: ${e.message}"
                }
            )
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        chatJob?.cancel()
        tts?.stop()
        tts?.shutdown()
        super.onCleared()
    }
}
