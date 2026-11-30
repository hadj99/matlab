package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.AthleteProfilePrefs
import com.example.ui.AsyncUiState
import com.example.ui.theme.CombatCrimson
import com.example.ui.theme.OptimalGreen
import com.example.ui.theme.StrikingCyan
import com.example.ui.theme.TacticalAmber
import com.google.firebase.auth.FirebaseUser
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AccountSyncTab(
    profile: AthleteProfilePrefs,
    currentUser: FirebaseUser?,
    pendingSyncCount: Int,
    syncState: AsyncUiState<String>,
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
    var nameText by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var stance by remember(profile.stance) { mutableStateOf(profile.stance) }
    var heightText by remember(profile.heightCm) { mutableStateOf("${profile.heightCm}") }
    var reachText by remember(profile.reachCm) { mutableStateOf("${profile.reachCm}") }
    var apiKeyInput by remember(profile.customGeminiApiKey) { mutableStateOf(profile.customGeminiApiKey) }
    var showApiKey by remember { mutableStateOf(false) }

    val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.US) }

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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (currentUser != null) "Google Cloud Sync Active" else "Google Login & Cloud Backup",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (currentUser != null) OptimalGreen else TacticalAmber
                            )
                            Text(
                                text = currentUser?.email ?: "Sign in with Google to save moves, goals, combos, and logs so you can access them on any device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (currentUser != null) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                            contentDescription = "Cloud sync status",
                            tint = if (currentUser != null) OptimalGreen else TacticalAmber
                        )
                    }

                    Text(
                        text = "Pending local changes queued: $pendingSyncCount • Last synced: " +
                            if (profile.lastSyncedMs > 0L) dateFmt.format(Date(profile.lastSyncedMs)) else "Never",
                        style = MaterialTheme.typography.labelSmall,
                        color = StrikingCyan
                    )

                    if (currentUser == null) {
                        Button(
                            onClick = onGoogleSignIn,
                            colors = ButtonDefaults.buttonColors(containerColor = StrikingCyan),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("google_sign_in_button")
                        ) {
                            Text("Sign in with Google for Cloud Sync")
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onSyncNow,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("sync_now_button")
                            ) {
                                Icon(Icons.Filled.Sync, contentDescription = null)
                                Spacer(Modifier.padding(horizontal = 3.dp))
                                Text("Sync Now")
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("sign_out_button")
                            ) {
                                Text("Sign Out")
                            }
                        }
                    }

                    when (syncState) {
                        AsyncUiState.Loading -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator()
                            Text("Syncing queued deltas...")
                        }
                        is AsyncUiState.Success -> Text(syncState.data, color = OptimalGreen, style = MaterialTheme.typography.bodySmall)
                        is AsyncUiState.Error -> Text(syncState.message, color = CombatCrimson, style = MaterialTheme.typography.bodySmall)
                        AsyncUiState.Idle -> Unit
                    }
                }
            }
        }

        item {
            val hasCustomKey = profile.customGeminiApiKey.isNotBlank()
            ElevatedCard(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gemini AI Settings", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = if (hasCustomKey) {
                                    "Using your custom Gemini API key (stored privately on this device only)."
                                } else {
                                    "Built-in Firebase AI Coach active. Paste your own Gemini API key below anytime."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (hasCustomKey) OptimalGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = "Gemini API Key",
                            tint = if (hasCustomKey) OptimalGreen else StrikingCyan
                        )
                    }

                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        label = { Text("Paste Gemini API Key (Optional)") },
                        placeholder = { Text("AIza...") },
                        singleLine = true,
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(
                                onClick = { showApiKey = !showApiKey },
                                modifier = Modifier.testTag("toggle_gemini_key_visibility")
                            ) {
                                Icon(
                                    imageVector = if (showApiKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showApiKey) "Hide API key" else "Show API key"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gemini_api_key_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSaveGeminiApiKey(apiKeyInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = StrikingCyan),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("save_gemini_api_key_button")
                        ) {
                            Text("Save API Key")
                        }
                        if (hasCustomKey || apiKeyInput.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    apiKeyInput = ""
                                    onSaveGeminiApiKey("")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("clear_gemini_api_key_button")
                            ) {
                                Text("Clear Key")
                            }
                        }
                    }
                }
            }
        }

        item {
            ElevatedCard(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Fighter Profile & Gameplan Metrics", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = nameText,
                        onValueChange = { nameText = it },
                        label = { Text("Fighter Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Orthodox", "Southpaw", "Switch").forEach { st ->
                            FilterChip(selected = stance == st, onClick = { stance = st }, label = { Text(st) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { heightText = it.filter(Char::isDigit) },
                            label = { Text("Height (cm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = reachText,
                            onValueChange = { reachText = it.filter(Char::isDigit) },
                            label = { Text("Reach (cm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            onUpdateProfile(
                                nameText.ifBlank { "Fighter" },
                                stance,
                                heightText.toIntOrNull() ?: 176,
                                reachText.toIntOrNull() ?: 180
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("save_fighter_profile_button")
                    ) {
                        Text("Save Fighter Profile")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Material You Dynamic Accents", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Uses Android 12+ wallpaper accents on true AMOLED black",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = profile.dynamicMaterialYou,
                            onCheckedChange = onToggleMaterialYou,
                            modifier = Modifier.testTag("material_you_switch")
                        )
                    }
                }
            }
        }

        item {
            ElevatedCard(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Local JSON & CSV Backup", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Export or restore all progress, gym visits, goals, custom combos, gameplans, and training logs offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onExportJsonRequested,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("export_json_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null)
                            Text("Export JSON")
                        }
                        OutlinedButton(
                            onClick = onExportCsvRequested,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("export_csv_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null)
                            Text("Export CSV")
                        }
                    }
                    Button(
                        onClick = onImportJsonRequested,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("import_json_button")
                    ) {
                        Icon(Icons.Filled.Upload, contentDescription = null)
                        Spacer(Modifier.padding(horizontal = 3.dp))
                        Text("Restore from JSON Backup")
                    }
                }
            }
        }
    }
}
