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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomComboEntity
import com.example.data.local.MoveEntity
import com.example.data.model.ConditioningCategory
import com.example.data.remote.ComboVerificationResult
import com.example.data.seed.ConditioningCatalogSeed
import com.example.data.seed.RealisticComboCatalogSeed
import com.example.ui.AsyncUiState
import com.example.ui.TimerUiState
import com.example.ui.components.SorenessWarningBanner
import com.example.ui.components.formatSecondsMmSs
import com.example.ui.theme.CombatCrimson
import com.example.ui.theme.OptimalGreen
import com.example.ui.theme.StrikingCyan
import com.example.ui.theme.TacticalAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LabScreen(
    allMoves: List<MoveEntity>,
    savedCombos: List<CustomComboEntity>,
    activeSoreAreas: Set<String>,
    comboVerifyState: AsyncUiState<ComboVerificationResult>,
    timerState: TimerUiState,
    onVerifyCombo: (name: String, mode: String, steps: List<String>, notes: String) -> Unit,
    onSaveCombo: (name: String, mode: String, steps: List<String>, notes: String, result: ComboVerificationResult?) -> Unit,
    onDeleteCombo: (String) -> Unit,
    onConfigureTimer: (label: String, workSec: Int, restSec: Int, rounds: Int, steps: List<String>) -> Unit,
    onStartTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleVoice: () -> Unit,
    onLogConditioning: (name: String, durationMin: Int) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Combos", "Conditioning", "Timer")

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
                    modifier = Modifier.testTag("lab_tab_${label.lowercase()}")
                ) {
                    Text(label)
                }
            }
        }

        when (selectedTab) {
            0 -> CombosTabContent(
                allMoves = allMoves,
                savedCombos = savedCombos,
                comboVerifyState = comboVerifyState,
                onVerifyCombo = onVerifyCombo,
                onSaveCombo = onSaveCombo,
                onDeleteCombo = onDeleteCombo,
                onDrillCombo = { name, steps ->
                    onConfigureTimer("$name (Callout)", 120, 30, 3, steps)
                    selectedTab = 2
                }
            )
            1 -> ConditioningTabContent(
                activeSoreAreas = activeSoreAreas,
                onStartDrillTimer = { drill ->
                    onConfigureTimer(drill.name, drill.durationSec, drill.restSec, 4, emptyList())
                    selectedTab = 2
                },
                onLogDrill = onLogConditioning
            )
            else -> RoundTimerTabContent(
                timerState = timerState,
                onConfigureTimer = onConfigureTimer,
                onStart = onStartTimer,
                onPause = onPauseTimer,
                onReset = onResetTimer,
                onToggleVoice = onToggleVoice
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CombosTabContent(
    allMoves: List<MoveEntity>,
    savedCombos: List<CustomComboEntity>,
    comboVerifyState: AsyncUiState<ComboVerificationResult>,
    onVerifyCombo: (String, String, List<String>, String) -> Unit,
    onSaveCombo: (String, String, List<String>, String, ComboVerificationResult?) -> Unit,
    onDeleteCombo: (String) -> Unit,
    onDrillCombo: (String, List<String>) -> Unit
) {
    var comboName by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf("Hybrid MMA") }
    var transitionNotes by remember { mutableStateOf("") }
    var stepFilterCategory by remember { mutableStateOf("Feint") }
    val selectedSteps = remember { mutableStateListOf<String>() }

    val quickStepPool = remember(allMoves, stepFilterCategory) {
        allMoves.filter { it.category == stepFilterCategory }.take(14).map { it.name }
            .ifEmpty { listOf("Jab", "Jab Feint", "Cross", "Lead Hook", "Calf Kick", "Level-Change Feint", "Double-Leg") }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ElevatedCard(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Custom Realistic Combo Builder", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = comboName,
                        onValueChange = { comboName = it },
                        label = { Text("Combo Name (e.g. Feint Cross to Single-Leg)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("combo_name_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Striking", "Grappling", "Hybrid MMA").forEach { mode ->
                            FilterChip(
                                selected = selectedMode == mode,
                                onClick = { selectedMode = mode },
                                label = { Text(mode) },
                                modifier = Modifier.testTag("combo_mode_${mode.lowercase().replace(" ", "_")}")
                            )
                        }
                    }

                    Text("Add Feints, Strikes, or Grappling Steps:", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val cats = listOf("Feint", "Punch", "Kick", "Knee", "Elbow", "Clinch", "Takedown", "Throw", "Submission", "Defense/Escape")
                        items(cats) { cat ->
                            FilterChip(
                                selected = stepFilterCategory == cat,
                                onClick = { stepFilterCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickStepPool.forEach { stepName ->
                            FilterChip(
                                selected = false,
                                onClick = { if (selectedSteps.size < 8) selectedSteps.add(stepName) },
                                label = { Text("+ $stepName") }
                            )
                        }
                    }

                    if (selectedSteps.isNotEmpty()) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = selectedSteps.joinToString(" -> "),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = StrikingCyan
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { if (selectedSteps.isNotEmpty()) selectedSteps.removeAt(selectedSteps.lastIndex) }) {
                                        Text("Undo Step")
                                    }
                                    OutlinedButton(onClick = { selectedSteps.clear() }) { Text("Clear") }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = transitionNotes,
                        onValueChange = { transitionNotes = it },
                        label = { Text("If opponent counters / defends...") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onVerifyCombo(comboName, selectedMode, selectedSteps.toList(), transitionNotes) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("verify_combo_gemini_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.padding(horizontal = 3.dp))
                            Text("Verify AI")
                        }
                        Button(
                            onClick = {
                                val verifiedResult = (comboVerifyState as? AsyncUiState.Success)?.data
                                onSaveCombo(
                                    comboName.ifBlank { selectedSteps.take(3).joinToString(" -> ") },
                                    selectedMode,
                                    selectedSteps.toList(),
                                    transitionNotes,
                                    verifiedResult
                                )
                                comboName = ""
                                transitionNotes = ""
                                selectedSteps.clear()
                            },
                            enabled = selectedSteps.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = CombatCrimson),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("save_combo_button")
                        ) {
                            Text("Save Combo")
                        }
                    }

                    when (comboVerifyState) {
                        AsyncUiState.Loading -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator()
                            Text("Gemini Coach analyzing biomechanics & range...")
                        }
                        is AsyncUiState.Error -> Text(comboVerifyState.message, color = CombatCrimson, style = MaterialTheme.typography.bodySmall)
                        is AsyncUiState.Success -> {
                            val r = comboVerifyState.data
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (r.realistic) OptimalGreen.copy(alpha = 0.14f) else TacticalAmber.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = if (r.realistic) "Realistic Combo • Score ${r.score}/100" else "Needs Adjustment • Score ${r.score}/100",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (r.realistic) OptimalGreen else TacticalAmber
                                    )
                                    Text(r.verdictSummary, style = MaterialTheme.typography.bodySmall)
                                    Text("Biomechanics: ${r.biomechanicsNotes}", style = MaterialTheme.typography.bodySmall)
                                    Text("Counter Risk: ${r.counterRisks}", style = MaterialTheme.typography.bodySmall)
                                    Text("Coach Upgrade: ${r.suggestedUpgrade}", style = MaterialTheme.typography.bodySmall, color = StrikingCyan)
                                }
                            }
                        }
                        AsyncUiState.Idle -> Unit
                    }
                }
            }
        }

        if (savedCombos.isNotEmpty()) {
            item { Text("Your Saved Combos", style = MaterialTheme.typography.titleLarge) }
            items(savedCombos, key = { it.id }) { combo ->
                ElevatedCard(shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(combo.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (combo.aiVerified) "${combo.mode} • Gemini Verified" else combo.mode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (combo.aiVerified) OptimalGreen else TacticalAmber
                                )
                            }
                            IconButton(onClick = { onDeleteCombo(combo.id) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete combo")
                            }
                        }
                        Text(combo.stepsSummary, style = MaterialTheme.typography.bodyMedium, color = StrikingCyan)
                        if (combo.transitionNotes.isNotBlank()) {
                            Text("Transition: ${combo.transitionNotes}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (combo.aiFeedback.isNotBlank()) {
                            Text(combo.aiFeedback, style = MaterialTheme.typography.bodySmall, color = OptimalGreen)
                        }
                        OutlinedButton(
                            onClick = {
                                val steps = combo.stepsSummary.split(" -> ").filter { it.isNotBlank() }
                                onDrillCombo(combo.name, steps)
                            },
                            modifier = Modifier.testTag("drill_saved_combo_${combo.id}")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Text("Callout Drill Timer")
                        }
                    }
                }
            }
        }

        item { Text("Curated Pro Sequences", style = MaterialTheme.typography.titleLarge) }
        items(RealisticComboCatalogSeed.presets, key = { it.id }) { preset ->
            ElevatedCard(shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(preset.name, style = MaterialTheme.typography.titleMedium)
                    Text(preset.mode, style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                    Text(preset.steps.joinToString(" -> "), style = MaterialTheme.typography.bodyMedium, color = StrikingCyan)
                    Text("Why it works: ${preset.whyItWorks}", style = MaterialTheme.typography.bodySmall)
                    Text("Counter response: ${preset.transitionNotes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(
                        onClick = { onDrillCombo(preset.name, preset.steps) },
                        modifier = Modifier.testTag("drill_preset_combo_${preset.id}")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Text("Run Callout Drill")
                    }
                }
            }
        }
    }
}

@Composable
private fun ConditioningTabContent(
    activeSoreAreas: Set<String>,
    onStartDrillTimer: (com.example.data.model.ConditioningDrill) -> Unit,
    onLogDrill: (String, Int) -> Unit
) {
    var selectedCat by remember { mutableStateOf<ConditioningCategory?>(null) }
    val drills = remember(selectedCat) {
        if (selectedCat == null) ConditioningCatalogSeed.drills
        else ConditioningCatalogSeed.drills.filter { it.category == selectedCat }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedCat == null,
                    onClick = { selectedCat = null },
                    label = { Text("All 7 Pillars") }
                )
            }
            items(ConditioningCategory.entries) { cat ->
                FilterChip(
                    selected = selectedCat == cat,
                    onClick = { selectedCat = cat },
                    label = { Text(cat.label) },
                    modifier = Modifier.testTag("cond_filter_${cat.name.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(drills, key = { it.id }) { drill ->
                val conflicts = drill.stressAreas.map { it.label }.filter { it in activeSoreAreas }
                ElevatedCard(shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(drill.name, style = MaterialTheme.typography.titleMedium)
                        Text("${drill.category.label} • ${drill.protocol}", style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                        Text("MMA Transfer: ${drill.mmaTransfer}", style = MaterialTheme.typography.bodySmall, color = StrikingCyan)
                        Text(drill.explanation, style = MaterialTheme.typography.bodySmall)
                        SorenessWarningBanner(conflicts)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onStartDrillTimer(drill) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("start_cond_${drill.id}")
                            ) {
                                Text("Run ${drill.durationSec}s/${drill.restSec}s")
                            }
                            OutlinedButton(
                                onClick = { onLogDrill(drill.name, 15) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("log_cond_${drill.id}")
                            ) {
                                Text("+ Log Set")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundTimerTabContent(
    timerState: TimerUiState,
    onConfigureTimer: (String, Int, Int, Int, List<String>) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onToggleVoice: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ElevatedCard(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(timerState.modeLabel, style = MaterialTheme.typography.titleMedium, color = TacticalAmber)
                    Text(
                        text = if (timerState.finished) "COMPLETE" else if (timerState.isRestPhase) "REST" else "ROUND ${timerState.currentRound} / ${timerState.totalRounds}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (timerState.isRestPhase) OptimalGreen else CombatCrimson
                    )
                    Text(
                        text = formatSecondsMmSs(timerState.remainingSeconds),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (timerState.activeCalloutStep.isNotBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "CALLOUT: ${timerState.activeCalloutStep}",
                                style = MaterialTheme.typography.titleMedium,
                                color = StrikingCyan,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { if (timerState.isRunning) onPause() else onStart() },
                            colors = ButtonDefaults.buttonColors(containerColor = if (timerState.isRunning) TacticalAmber else OptimalGreen),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("timer_play_pause_button")
                        ) {
                            Icon(
                                if (timerState.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = null
                            )
                            Text(if (timerState.isRunning) "Pause" else "Start")
                        }
                        OutlinedButton(
                            onClick = onReset,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("timer_reset_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Text("Reset")
                        }
                        IconButton(
                            onClick = onToggleVoice,
                            modifier = Modifier.testTag("timer_voice_toggle")
                        ) {
                            Icon(
                                if (timerState.voiceEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                contentDescription = "Toggle voice callouts"
                            )
                        }
                    }
                }
            }
        }

        item {
            Text("Quick Timer Presets", style = MaterialTheme.typography.titleMedium)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onConfigureTimer("MMA Pro Rounds (3 x 5:00)", 300, 60, 3, emptyList()) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("MMA Pro Rounds • 3 x 5:00 / 1:00 rest") }
                OutlinedButton(
                    onClick = { onConfigureTimer("Amateur / Sparring (3 x 3:00)", 180, 60, 3, emptyList()) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Sparring / Pad Rounds • 3 x 3:00 / 1:00 rest") }
                OutlinedButton(
                    onClick = { onConfigureTimer("Tabata Anaerobic Shark Tank (8 x 20s)", 20, 10, 8, emptyList()) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Tabata Shark Tank • 8 x 20s / 10s rest") }
            }
        }
    }
}
