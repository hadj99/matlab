package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.GoalStatus
import com.example.ui.theme.CombatCrimson
import com.example.ui.theme.OptimalGreen
import com.example.ui.theme.StrikingCyan
import com.example.ui.theme.TacticalAmber

@Composable
fun MetricPill(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accentColor
            )
        }
    }
}

@Composable
fun ScoreBarRow(
    label: String,
    score: Int,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.32f)
        )
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .weight(0.54f)
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
        Text(
            text = "$score",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.14f)
        )
    }
}

@Composable
fun StatusTagChip(goalStatusKey: String) {
    val status = GoalStatus.fromKey(goalStatusKey)
    val bgColor = when (status) {
        GoalStatus.MASTERED -> OptimalGreen.copy(alpha = 0.16f)
        GoalStatus.SPARRING_LANDED -> StrikingCyan.copy(alpha = 0.16f)
        GoalStatus.DRILLING -> TacticalAmber.copy(alpha = 0.16f)
        GoalStatus.UNLEARNED -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val textColor = when (status) {
        GoalStatus.MASTERED -> OptimalGreen
        GoalStatus.SPARRING_LANDED -> StrikingCyan
        GoalStatus.DRILLING -> TacticalAmber
        GoalStatus.UNLEARNED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

fun hasSorenessConflict(stressAreasCsv: String, activeSoreAreas: Set<String>): List<String> {
    if (stressAreasCsv.isBlank() || activeSoreAreas.isEmpty()) return emptyList()
    return activeSoreAreas.filter { area ->
        stressAreasCsv.contains("|$area|", ignoreCase = true)
    }
}

fun formatSecondsMmSs(totalSec: Int): String {
    val m = (totalSec.coerceAtLeast(0)) / 60
    val s = (totalSec.coerceAtLeast(0)) % 60
    return "%02d:%02d".format(m, s)
}

@Composable
fun SorenessWarningBanner(conflicts: List<String>) {
    if (conflicts.isEmpty()) return
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CombatCrimson.copy(alpha = 0.15f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Soreness Caution: loads ${conflicts.joinToString(", ")}. Drill light or substitute.",
            style = MaterialTheme.typography.labelSmall,
            color = CombatCrimson,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
