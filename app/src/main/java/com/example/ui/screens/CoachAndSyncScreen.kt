package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.AthleteProfilePrefs
import com.example.data.local.MoveEntity
import com.example.data.local.TrainingLogEntity
import com.example.data.remote.CoachInsightsResult
import com.example.ui.AsyncUiState
import com.example.ui.CoachChatMessage
import com.example.ui.theme.CombatCrimson
import com.example.ui.theme.OptimalGreen
import com.example.ui.theme.StrikingCyan
import com.example.ui.theme.TacticalAmber
import com.google.firebase.auth.FirebaseUser
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CoachAndSyncScreen(
    initialTab: Int = 0,
    profile: AthleteProfilePrefs,
    currentUser: FirebaseUser?,
    pendingSyncCount: Int,
    syncState: AsyncUiState<String>,
    allMoves: List<MoveEntity>,
    attemptedMoves: List<MoveEntity>,
    logs: List<TrainingLogEntity>,
    insightsState: AsyncUiState<CoachInsightsResult>,
    chatMessages: List<CoachChatMessage>,
    isChatStreaming: Boolean,
    onLogSession: (
        sessionType: String,
        durationMin: Int,
        rpe: Int,
        countGymVisit: Boolean,
        movesSummary: String,
        notes: String,
        moveId: String?,
        attempts: Int,
        landed: Int
    ) -> Unit,
    onGenerateInsights: () -> Unit,
    onSendChat: (String) -> Unit,
    onGoogleSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onSyncNow: () -> Unit,
    onUpdateProfile: (name: String, stance: String, heightCm: Int, reachCm: Int) -> Unit,
    onToggleMaterialYou: (Boolean) -> Unit,
    onSaveGeminiApiKey: (String) -> Unit,
    onExportJsonRequested: () -> Unit,
    onExportCsvRequested: () -> Unit,
    onImportJsonRequested: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val tabs = listOf("Log & Stats", "AI Coach", "Settings & Sync")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 860.dp)
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                    modifier = Modifier.testTag("coach_tab_$idx")
                ) {
                    Text(label)
                }
            }
        }

        when (selectedTab) {
            0 -> TrainingLogTab(
                allMoves = allMoves,
                attemptedMoves = attemptedMoves,
                logs = logs,
                gymVisits = profile.gymVisitCount,
                onLogSession = onLogSession
            )
            1 -> GeminiCoachTab(
                gymVisits = profile.gymVisitCount,
                sessionCount = logs.size,
                insightsState = insightsState,
                chatMessages = chatMessages,
                isChatStreaming = isChatStreaming,
                onGenerateInsights = onGenerateInsights,
                onSendChat = onSendChat
            )
            else -> AccountSyncTab(
                profile = profile,
                currentUser = currentUser,
                pendingSyncCount = pendingSyncCount,
                syncState = syncState,
                onGoogleSignIn = onGoogleSignIn,
                onSignOut = onSignOut,
                onSyncNow = onSyncNow,
                onUpdateProfile = onUpdateProfile,
                onToggleMaterialYou = onToggleMaterialYou,
                onSaveGeminiApiKey = onSaveGeminiApiKey,
                onExportJsonRequested = onExportJsonRequested,
                onExportCsvRequested = onExportCsvRequested,
                onImportJsonRequested = onImportJsonRequested
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrainingLogTab(
    allMoves: List<MoveEntity>,
    attemptedMoves: List<MoveEntity>,
    logs: List<TrainingLogEntity>,
    gymVisits: Int,
    onLogSession: (String, Int, Int, Boolean, String, String, String?, Int, Int) -> Unit
) {
    var sessionType by remember { mutableStateOf("MMA Sparring") }
    var durationText by remember { mutableStateOf("60") }
    var rpe by remember { mutableIntStateOf(7) }
    var countGymVisit by remember { mutableStateOf(true) }
    var notes by remember { mutableStateOf("") }
    var selectedMove by remember { mutableStateOf<MoveEntity?>(null) }
    var moveSearch by remember { mutableStateOf("") }
    var attemptsText by remember { mutableStateOf("10") }
    var landedText by remember { mutableStateOf("6") }

    val matchingMoves = remember(allMoves, moveSearch) {
        val q = moveSearch.trim()
        if (q.isBlank()) allMoves.take(6)
        else allMoves.filter { it.name.contains(q, ignoreCase = true) || it.primaryStyle.contains(q, ignoreCase = true) }.take(6)
    }
    val dateFmt = remember { SimpleDateFormat("MMM d • HH:mm", Locale.US) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ElevatedCard(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Log Training & Technique Accuracy", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "$gymVisits Visits",
                            style = MaterialTheme.typography.labelMedium,
                            color = OptimalGreen
                        )
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("MMA Sparring", "Striking Padwork", "Wrestling / Judo", "BJJ Rolling", "Conditioning").forEach { st ->
                            FilterChip(selected = sessionType == st, onClick = { sessionType = st }, label = { Text(st) })
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = durationText,
                            onValueChange = { durationText = it.filter(Char::isDigit) },
                            label = { Text("Minutes") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = "$rpe",
                            onValueChange = {
                                val v = it.filter(Char::isDigit).toIntOrNull()
                                if (v != null) rpe = v.coerceIn(1, 10)
                            },
                            label = { Text("RPE (1-10)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = countGymVisit,
                            onCheckedChange = { countGymVisit = it },
                            modifier = Modifier.testTag("count_gym_visit_checkbox")
                        )
                        Text("Count toward Gym Visit Attendance (+1)", style = MaterialTheme.typography.bodyMedium)
                    }

                    OutlinedTextField(
                        value = moveSearch,
                        onValueChange = { moveSearch = it },
                        label = { Text("Optional: Pick technique drilled/landed") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        matchingMoves.forEach { mv ->
                            FilterChip(
                                selected = selectedMove?.id == mv.id,
                                onClick = { selectedMove = if (selectedMove?.id == mv.id) null else mv },
                                label = { Text(mv.name) }
                            )
                        }
                    }

                    if (selectedMove != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = attemptsText,
                                onValueChange = { attemptsText = it.filter(Char::isDigit) },
                                label = { Text("Attempts") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = landedText,
                                onValueChange = { landedText = it.filter(Char::isDigit) },
                                label = { Text("Landed") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes / Wins / Adjustments") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            val dur = durationText.toIntOrNull()?.coerceIn(1, 600) ?: 60
                            val att = if (selectedMove != null) attemptsText.toIntOrNull()?.coerceIn(1, 500) ?: 1 else 0
                            val land = if (selectedMove != null) (landedText.toIntOrNull() ?: 0).coerceIn(0, att) else 0
                            val mvSummary = selectedMove?.let { "${it.name} ($land/$att)" } ?: "General rounds"
                            onLogSession(sessionType, dur, rpe, countGymVisit, mvSummary, notes, selectedMove?.id, att, land)
                            notes = ""
                            selectedMove = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CombatCrimson),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("save_training_log_button")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Spacer(Modifier.padding(horizontal = 4.dp))
                        Text("Save Training Session")
                    }
                }
            }
        }

        if (attemptedMoves.isNotEmpty()) {
            item { Text("Technique Success Rate Leaderboard", style = MaterialTheme.typography.titleLarge) }
            items(attemptedMoves.take(8), key = { "stat_${it.id}" }) { mv ->
                val pct = if (mv.attempts > 0) (mv.landedCount * 100) / mv.attempts else 0
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mv.name, style = MaterialTheme.typography.titleSmall)
                            Text("${mv.landedCount}/${mv.attempts} landed • ${mv.primaryStyle}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("$pct%", style = MaterialTheme.typography.titleMedium, color = if (pct >= 55) OptimalGreen else TacticalAmber)
                    }
                }
            }
        }

        item { Text("Recent Sessions (${logs.size})", style = MaterialTheme.typography.titleLarge) }
        items(logs, key = { it.id }) { log ->
            ElevatedCard(shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.sessionType, style = MaterialTheme.typography.titleSmall)
                        Text(dateFmt.format(Date(log.dateEpochMs)), style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                    }
                    Text(
                        "${log.durationMinutes} min • RPE ${log.rpe}/10 • +${log.xpEarned} XP" +
                            if (log.gymVisitCounted) " • Gym Visit" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = StrikingCyan
                    )
                    if (log.movesSummary.isNotBlank()) Text(log.movesSummary, style = MaterialTheme.typography.bodySmall)
                    if (log.notes.isNotBlank()) Text(log.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun GeminiCoachTab(
    gymVisits: Int,
    sessionCount: Int,
    insightsState: AsyncUiState<CoachInsightsResult>,
    chatMessages: List<CoachChatMessage>,
    isChatStreaming: Boolean,
    onGenerateInsights: () -> Unit,
    onSendChat: (String) -> Unit
) {
    var chatInput by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                ElevatedCard(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Personalized AI Coach Insights", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Analyzes your $gymVisits gym visits, $sessionCount logged sessions, technique success percentages, and active soreness flags.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onGenerateInsights,
                            colors = ButtonDefaults.buttonColors(containerColor = StrikingCyan),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("generate_ai_insights_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.padding(horizontal = 4.dp))
                            Text("Analyze My Stats with Gemini")
                        }

                        when (insightsState) {
                            AsyncUiState.Loading -> Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator()
                                Text("Evaluating your fight camp telemetry...")
                            }
                            is AsyncUiState.Error -> Text(insightsState.message, color = CombatCrimson, style = MaterialTheme.typography.bodySmall)
                            is AsyncUiState.Success -> {
                                val r = insightsState.data
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(r.headline, style = MaterialTheme.typography.titleMedium, color = OptimalGreen)
                                        Text("Strengths: ${r.strengthsSummary}", style = MaterialTheme.typography.bodySmall)
                                        Text("Priority Fix: ${r.priorityFix}", style = MaterialTheme.typography.bodySmall, color = TacticalAmber)
                                        Text("Next Session: ${r.nextSessionFocus}", style = MaterialTheme.typography.bodySmall, color = StrikingCyan)
                                    }
                                }
                            }
                            AsyncUiState.Idle -> Unit
                        }
                    }
                }
            }

            item { Text("Corner Strategy Chat", style = MaterialTheme.typography.titleMedium) }
            items(chatMessages) { msg ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (msg.isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = if (msg.isUser) "You" else "Gemini MMA Coach",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (msg.isUser) CombatCrimson else OptimalGreen
                        )
                        Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = chatInput,
                onValueChange = { chatInput = it },
                placeholder = { Text("Ask about takedowns, feints, counters...") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("coach_chat_input")
            )
            IconButton(
                onClick = {
                    val text = chatInput
                    chatInput = ""
                    onSendChat(text)
                },
                enabled = chatInput.isNotBlank() && !isChatStreaming,
                modifier = Modifier.testTag("send_coach_chat_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send to Coach")
            }
        }
    }
}
