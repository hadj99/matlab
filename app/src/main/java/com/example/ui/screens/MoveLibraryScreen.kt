package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.MoveEntity
import com.example.data.model.CombatStyle
import com.example.data.model.GoalStatus
import com.example.data.model.MoveCategory
import com.example.data.model.SortOption
import com.example.ui.MoveLibraryUiState
import com.example.ui.components.ScoreBarRow
import com.example.ui.components.SorenessWarningBanner
import com.example.ui.components.StatusTagChip
import com.example.ui.components.StickmanMovePreview
import com.example.ui.components.hasSorenessConflict
import com.example.ui.theme.CombatCrimson
import com.example.ui.theme.OptimalGreen
import com.example.ui.theme.StrikingCyan
import com.example.ui.theme.TacticalAmber

@Composable
fun MoveLibraryScreen(
    uiState: MoveLibraryUiState,
    activeSoreAreas: Set<String>,
    onSearchChange: (String) -> Unit,
    onStyleSelect: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onGoalStatusSelect: (String) -> Unit,
    onSortSelect: (SortOption) -> Unit,
    onLoadMore: () -> Unit,
    onMoveClick: (String) -> Unit
) {
    var demoMove by remember { mutableStateOf<MoveEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 860.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search moves, aliases, fighters...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search moves") },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("move_search_input")
            )

            // Combat Styles Filter
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = uiState.selectedStyle == "ALL",
                        onClick = { onStyleSelect("ALL") },
                        label = { Text("All Styles") },
                        modifier = Modifier.testTag("style_filter_all")
                    )
                }
                items(CombatStyle.entries) { style ->
                    FilterChip(
                        selected = uiState.selectedStyle == style.displayName,
                        onClick = { onStyleSelect(style.displayName) },
                        label = { Text(style.shortTag) },
                        modifier = Modifier.testTag("style_filter_${style.name.lowercase()}")
                    )
                }
            }

            // Category Filter
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = uiState.selectedCategory == "ALL",
                        onClick = { onCategorySelect("ALL") },
                        label = { Text("All Categories") },
                        modifier = Modifier.testTag("cat_filter_all")
                    )
                }
                items(MoveCategory.entries) { cat ->
                    FilterChip(
                        selected = uiState.selectedCategory == cat.displayName,
                        onClick = { onCategorySelect(cat.displayName) },
                        label = { Text(cat.displayName) },
                        modifier = Modifier.testTag("cat_filter_${cat.name.lowercase()}")
                    )
                }
            }

            // Sort + Goal Status Row
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(SortOption.entries) { sortOpt ->
                    FilterChip(
                        selected = uiState.sortOption == sortOpt,
                        onClick = { onSortSelect(sortOpt) },
                        label = { Text(sortOpt.label) },
                        modifier = Modifier.testTag("sort_${sortOpt.name.lowercase()}")
                    )
                }
                item {
                    Spacer(Modifier.padding(horizontal = 4.dp))
                }
                item {
                    FilterChip(
                        selected = uiState.selectedGoalStatus == "ALL",
                        onClick = { onGoalStatusSelect("ALL") },
                        label = { Text("Any Status") }
                    )
                }
                items(GoalStatus.entries) { gs ->
                    FilterChip(
                        selected = uiState.selectedGoalStatus == gs.key,
                        onClick = { onGoalStatusSelect(gs.key) },
                        label = { Text(gs.label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Showing ${uiState.moves.size} of ${uiState.totalCount} techniques",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (uiState.moves.isEmpty() && !uiState.isLoading) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "No techniques match these combined filters.",
                                style = MaterialTheme.typography.titleSmall
                            )
                            OutlinedButton(
                                onClick = {
                                    onStyleSelect("ALL")
                                    onCategorySelect("ALL")
                                    onGoalStatusSelect("ALL")
                                    onSearchChange("")
                                },
                                modifier = Modifier.testTag("reset_move_filters_button")
                            ) {
                                Text("Reset All Filters")
                            }
                        }
                    }
                }
            }

            items(uiState.moves, key = { it.id }) { move ->
                MoveCatalogCard(
                    move = move,
                    activeSoreAreas = activeSoreAreas,
                    onClick = { onMoveClick(move.id) },
                    onWatchDemo = { demoMove = move }
                )
            }

            if (uiState.hasMore) {
                item {
                    OutlinedButton(
                        onClick = onLoadMore,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("load_more_moves_button")
                    ) {
                        Text("Load Next Page (${uiState.totalCount - uiState.moves.size} remaining)")
                    }
                }
            }
        }
    }

    demoMove?.let { selected ->
        AlertDialog(
            onDismissRequest = { demoMove = null },
            title = { Text(selected.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StickmanMovePreview(
                        presetName = selected.stickmanPreset,
                        setupPhase = selected.setupPhase,
                        executionPhase = selected.executionPhase,
                        recoveryPhase = selected.recoveryPhase,
                        compact = true
                    )
                    Text(
                        text = selected.executionPhase,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = selected.id
                        demoMove = null
                        onMoveClick(id)
                    },
                    modifier = Modifier.testTag("demo_full_breakdown_button")
                ) {
                    Text("Full Breakdown")
                }
            },
            dismissButton = {
                TextButton(onClick = { demoMove = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun MoveCatalogCard(
    move: MoveEntity,
    activeSoreAreas: Set<String>,
    onClick: () -> Unit,
    onWatchDemo: () -> Unit
) {
    val soreConflicts = hasSorenessConflict(move.stressAreasCsv, activeSoreAreas)
    val stylesLabel = move.stylesCsv.trim('|').split('|').filter { it.isNotBlank() }.joinToString(" • ")

    ElevatedCard(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("move_card_${move.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = move.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${move.category} • ${move.difficulty} • ${move.rankTier}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalAmber
                    )
                }
                StatusTagChip(move.goalStatus)
            }

            Text(
                text = move.simpleExplanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Styles ($stylesLabel): ${move.sharedArtsExplanation}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StrikingCyan,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            SorenessWarningBanner(soreConflicts)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ScoreBarRow(
                    label = "EFF",
                    score = move.effectivenessScore,
                    barColor = OptimalGreen,
                    modifier = Modifier.weight(1f)
                )
                ScoreBarRow(
                    label = "FLASH",
                    score = move.flashinessScore,
                    barColor = CombatCrimson,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (move.attempts > 0) {
                    val pct = (move.landedCount * 100) / move.attempts
                    Text(
                        text = "Accuracy: ${move.landedCount}/${move.attempts} ($pct%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = OptimalGreen
                    )
                } else {
                    Text(
                        text = move.primaryStyle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onWatchDemo,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("demo_move_${move.id}")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.padding(horizontal = 2.dp))
                    Text("Watch Demo")
                }
            }
        }
    }
}
