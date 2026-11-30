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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.AthleteProfilePrefs
import com.example.data.local.MoveEntity
import com.example.data.local.UserGoalEntity
import com.example.data.model.SoreArea
import com.example.ui.components.MetricPill
import com.example.ui.theme.CombatCrimson
import com.example.ui.theme.OptimalGreen
import com.example.ui.theme.StrikingCyan
import com.example.ui.theme.TacticalAmber
import com.google.firebase.auth.FirebaseUser

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrainDashboardScreen(
    profile: AthleteProfilePrefs,
    currentUser: FirebaseUser?,
    pendingSyncCount: Int,
    masteredCount: Int,
    activeMoveCount: Int,
    goals: List<UserGoalEntity>,
    attemptedMoves: List<MoveEntity>,
    onQuickGymCheckIn: () -> Unit,
    onToggleSoreArea: (String) -> Unit,
    onAddGoal: (title: String, target: Int, days: Int, category: String) -> Unit,
    onIncrementGoal: (UserGoalEntity) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onOpenMoves: () -> Unit,
    onOpenMoveDetail: (String) -> Unit,
    onOpenCombos: () -> Unit,
    onOpenFormChecker: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var showAddGoalDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 820.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ElevatedCard(
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CAMP READINESS • ${profile.stance.uppercase()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TacticalAmber
                            )
                            Text(
                                text = "Ready to Train, ${profile.displayName}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.SportsMma,
                            contentDescription = "MatLab MMA badge",
                            tint = CombatCrimson
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricPill(
                            label = "GYM VISITS",
                            value = "${profile.gymVisitCount}",
                            accentColor = OptimalGreen,
                            modifier = Modifier.weight(1f)
                        )
                        MetricPill(
                            label = "TOTAL XP",
                            value = "${profile.totalXp}",
                            accentColor = TacticalAmber,
                            modifier = Modifier.weight(1f)
                        )
                        MetricPill(
                            label = "MASTERED",
                            value = "$masteredCount",
                            accentColor = StrikingCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onQuickGymCheckIn,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("quick_gym_checkin_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = CombatCrimson)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Spacer(Modifier.padding(horizontal = 4.dp))
                            Text("+1 Gym Visit")
                        }
                        OutlinedButton(
                            onClick = onOpenFormChecker,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("dashboard_form_checker_button")
                        ) {
                            Icon(Icons.Filled.FlashOn, contentDescription = null)
                            Spacer(Modifier.padding(horizontal = 4.dp))
                            Text("Form Cam")
                        }
                    }
                }
            }
        }

        // Google Cloud Sync & Settings Card
        item {
            ElevatedCard(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (currentUser != null) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                contentDescription = "Cloud backup status",
                                tint = if (currentUser != null) OptimalGreen else TacticalAmber
                            )
                            Column {
                                Text(
                                    text = if (currentUser != null) "Synced: ${currentUser.email ?: "Google"}" else "Google Login & Cloud Backup",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (currentUser != null) OptimalGreen else TacticalAmber
                                )
                                Text(
                                    text = if (currentUser != null) {
                                        "$pendingSyncCount local updates queued for sync"
                                    } else {
                                        "Sign in with Google to save & access your data anywhere"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("dashboard_settings_button")
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = "Open Settings & API Key")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (currentUser == null) {
                            Button(
                                onClick = onGoogleSignIn,
                                colors = ButtonDefaults.buttonColors(containerColor = StrikingCyan),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("dashboard_google_signin_button")
                            ) {
                                Text("Google Sign-In")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onSyncNow,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("dashboard_sync_now_button")
                            ) {
                                Icon(Icons.Filled.Sync, contentDescription = null)
                                Spacer(Modifier.padding(horizontal = 3.dp))
                                Text("Sync Now")
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("dashboard_open_api_settings_button")
                        ) {
                            Text("Settings & API Key")
                        }
                    }
                }
            }
        }

        // Quick Shortcuts Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onOpenMoves,
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("dashboard_open_moves_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.FitnessCenter, contentDescription = null, tint = StrikingCyan)
                        Text("Move Arsenal", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Browse MMA, TKD, Muay Thai, Boxing & more ($activeMoveCount active)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    onClick = onOpenCombos,
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("dashboard_open_combos_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = TacticalAmber)
                        Text("Combo & Cond.", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Build, drill & time rounds",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Quick Soreness / Injury Flags
        item {
            ElevatedCard(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Quick Soreness / Injury Flags", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Tap sore areas to highlight drill cautions in Move Library & Conditioning.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SoreArea.entries.forEach { area ->
                            val selected = area.label in profile.soreAreas
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleSoreArea(area.label) },
                                label = { Text(area.label) },
                                modifier = Modifier.testTag("sore_chip_${area.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Active Goals Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.TrackChanges, contentDescription = null, tint = OptimalGreen)
                    Text("Fight Camp Goals", style = MaterialTheme.typography.titleLarge)
                }
                OutlinedButton(
                    onClick = { showAddGoalDialog = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("add_goal_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.padding(horizontal = 2.dp))
                    Text("New Goal")
                }
            }
        }

        if (goals.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "No custom goals yet. Add a target like \"Land 10 Calf Kicks in Sparring\" or \"Attend 12 Gym Sessions\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onAddGoal("Attend 12 MMA Gym Sessions", 12, 30, "Attendance") },
                                modifier = Modifier.testTag("preset_goal_gym_button")
                            ) { Text("+ 12 Gym Visits") }
                            OutlinedButton(
                                onClick = { onAddGoal("Land 15 Double-Legs in Sparring", 15, 21, "Wrestling") },
                                modifier = Modifier.testTag("preset_goal_takedown_button")
                            ) { Text("+ 15 Takedowns") }
                        }
                    }
                }
            }
        } else {
            items(goals, key = { it.id }) { goal ->
                ElevatedCard(shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(goal.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${goal.category} • ${goal.currentCount}/${goal.targetCount} (${goal.targetDays}d window)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (goal.completed) OptimalGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = { onIncrementGoal(goal) },
                                    enabled = !goal.completed,
                                    modifier = Modifier.testTag("increment_goal_${goal.id}")
                                ) {
                                    Text(if (goal.completed) "Done" else "+1")
                                }
                                IconButton(
                                    onClick = { onDeleteGoal(goal.id) },
                                    modifier = Modifier.testTag("delete_goal_${goal.id}")
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete goal")
                                }
                            }
                        }
                        LinearProgressIndicator(
                            progress = {
                                (goal.currentCount.toFloat() / goal.targetCount.coerceAtLeast(1)).coerceIn(0f, 1f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (goal.completed) OptimalGreen else StrikingCyan,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    }
                }
            }
        }

        // Technique Success Rate Spotlight
        if (attemptedMoves.isNotEmpty()) {
            item {
                Text("Technique Success Rates", style = MaterialTheme.typography.titleLarge)
            }
            items(attemptedMoves.take(6), key = { it.id }) { move ->
                val pct = if (move.attempts > 0) (move.landedCount * 100) / move.attempts else 0
                Surface(
                    onClick = { onOpenMoveDetail(move.id) },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("accuracy_move_${move.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(move.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${move.primaryStyle} • ${move.landedCount} landed / ${move.attempts} attempts",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            "$pct%",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (pct >= 55) OptimalGreen else TacticalAmber
                        )
                    }
                }
            }
        }
    }

    if (showAddGoalDialog) {
        AddGoalDialog(
            onDismiss = { showAddGoalDialog = false },
            onConfirm = { title, target, days, cat ->
                onAddGoal(title, target, days, cat)
                showAddGoalDialog = false
            }
        )
    }
}

@Composable
private fun AddGoalDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, target: Int, days: Int, category: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("10") }
    var daysText by remember { mutableStateOf("30") }
    var category by remember { mutableStateOf("MMA") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Training Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Goal title (e.g. Land 10 Check Hooks)") },
                    singleLine = true,
                    modifier = Modifier.testTag("goal_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it.filter(Char::isDigit) },
                        label = { Text("Target reps") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("goal_target_input")
                    )
                    OutlinedTextField(
                        value = daysText,
                        onValueChange = { daysText = it.filter(Char::isDigit) },
                        label = { Text("Days") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("goal_days_input")
                    )
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Style / Category") },
                    singleLine = true,
                    modifier = Modifier.testTag("goal_category_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val t = targetText.toIntOrNull()?.coerceIn(1, 500) ?: 10
                    val d = daysText.toIntOrNull()?.coerceIn(1, 365) ?: 30
                    onConfirm(title.ifBlank { "Camp Milestone" }, t, d, category.ifBlank { "MMA" })
                },
                modifier = Modifier.testTag("confirm_create_goal_button")
            ) {
                Text("Save Goal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
