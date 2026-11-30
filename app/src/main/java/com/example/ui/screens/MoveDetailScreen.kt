package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.MoveEntity
import com.example.data.model.GoalStatus
import com.example.ui.components.ScoreBarRow
import com.example.ui.components.SorenessWarningBanner
import com.example.ui.components.StickmanMovePreview
import com.example.ui.components.hasSorenessConflict
import com.example.ui.theme.CombatCrimson
import com.example.ui.theme.OptimalGreen
import com.example.ui.theme.StrikingCyan
import com.example.ui.theme.TacticalAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoveDetailScreen(
    move: MoveEntity?,
    activeSoreAreas: Set<String>,
    onBack: () -> Unit,
    onUpdateGoalStatus: (String, GoalStatus) -> Unit,
    onRecordReps: (String, Int, Int) -> Unit,
    onPracticeInFormChecker: (category: String, moveName: String) -> Unit
) {
    BackHandler(onBack = onBack)

    if (move == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Loading technique...", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.padding(8.dp))
            OutlinedButton(onClick = onBack) { Text("Back to Arsenal") }
        }
        return
    }

    var attemptsInput by remember(move.id) { mutableStateOf("10") }
    var landedInput by remember(move.id) { mutableStateOf("7") }

    val soreConflicts = hasSorenessConflict(move.stressAreasCsv, activeSoreAreas)
    val stylesList = move.stylesCsv.trim('|').split('|').filter { it.isNotBlank() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 860.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("move_detail_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(move.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    "${move.category} • ${move.primaryStyle} • ${move.rankTier}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TacticalAmber
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SorenessWarningBanner(soreConflicts)
            }

            item {
                StickmanMovePreview(
                    presetName = move.stickmanPreset,
                    setupPhase = move.setupPhase,
                    executionPhase = move.executionPhase,
                    recoveryPhase = move.recoveryPhase
                )
            }

            // Beginner-friendly Simple Explanation & Shared Styles Breakdown
            item {
                ElevatedCard(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Plain-English Breakdown", style = MaterialTheme.typography.titleMedium)
                        Text(move.simpleExplanation, style = MaterialTheme.typography.bodyLarge)

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "Martial Arts Lineage & Shared Roots",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StrikingCyan
                                )
                                Text(
                                    "Used in: ${stylesList.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TacticalAmber
                                )
                                Text(move.sharedArtsExplanation, style = MaterialTheme.typography.bodyMedium)
                            }
                        }

                        if (move.aliases.isNotBlank()) {
                            Text(
                                "Also known as: ${move.aliases}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // MMA Scores
            item {
                ElevatedCard(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("MMA Telemetry (${move.difficulty})", style = MaterialTheme.typography.titleMedium)
                        ScoreBarRow("Effectiveness", move.effectivenessScore, OptimalGreen)
                        ScoreBarRow("Popularity", move.popularityScore, StrikingCyan)
                        ScoreBarRow("Flashiness", move.flashinessScore, CombatCrimson)
                    }
                }
            }

            // Mechanics, Mistakes, Pro Examples
            item {
                ElevatedCard(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Key Biomechanics", style = MaterialTheme.typography.titleMedium, color = OptimalGreen)
                        Text(move.keyMechanics, style = MaterialTheme.typography.bodyMedium)

                        Text("Common Mistakes", style = MaterialTheme.typography.titleMedium, color = CombatCrimson)
                        Text(move.commonMistakes, style = MaterialTheme.typography.bodyMedium)

                        Text("Pro Fight Examples", style = MaterialTheme.typography.titleMedium, color = TacticalAmber)
                        Text(move.proExamples, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Goal Progression & Accuracy Tracker
            item {
                ElevatedCard(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Mastery Status", style = MaterialTheme.typography.titleMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GoalStatus.entries.forEach { gs ->
                                FilterChip(
                                    selected = move.goalStatus == gs.key,
                                    onClick = { onUpdateGoalStatus(move.id, gs) },
                                    label = { Text(gs.label) },
                                    modifier = Modifier.testTag("goal_status_chip_${gs.key}")
                                )
                            }
                        }

                        val pct = if (move.attempts > 0) (move.landedCount * 100) / move.attempts else 0
                        Text(
                            "Live Success Rate: ${move.landedCount}/${move.attempts} ($pct%)",
                            style = MaterialTheme.typography.titleSmall,
                            color = OptimalGreen
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = attemptsInput,
                                onValueChange = { attemptsInput = it.filter(Char::isDigit) },
                                label = { Text("Attempts") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("move_attempts_input")
                            )
                            OutlinedTextField(
                                value = landedInput,
                                onValueChange = { landedInput = it.filter(Char::isDigit) },
                                label = { Text("Landed") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("move_landed_input")
                            )
                            Button(
                                onClick = {
                                    val att = attemptsInput.toIntOrNull()?.coerceIn(1, 1000) ?: 1
                                    val land = (landedInput.toIntOrNull() ?: 0).coerceIn(0, att)
                                    onRecordReps(move.id, att, land)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("log_move_reps_button")
                            ) {
                                Text("+ Log")
                            }
                        }

                        Button(
                            onClick = { onPracticeInFormChecker(move.category, move.name) },
                            colors = ButtonDefaults.buttonColors(containerColor = StrikingCyan),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("practice_in_form_checker_button")
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null)
                            Spacer(Modifier.padding(horizontal = 4.dp))
                            Text("Practice in Form Camera")
                        }
                    }
                }
            }
        }
    }
}
