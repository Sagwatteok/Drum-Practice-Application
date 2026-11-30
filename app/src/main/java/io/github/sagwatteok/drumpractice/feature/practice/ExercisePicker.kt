package io.github.sagwatteok.drumpractice.feature.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun ExerciseCategoryPicker(category: ExerciseCategory, onSelect: (ExerciseCategory) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (option in ExerciseCategory.entries) {
            FilterChip(category == option, { onSelect(option) }, label = { Text(option.label) })
        }
    }
}

@Composable
fun ExerciseCard(exercise: PracticeExercise, current: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    ElevatedCard(
        onClick = onClick,
        enabled = enabled,
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (current) colors.secondaryContainer else colors.surfaceContainerLow,
        ),
        modifier = Modifier.fillMaxWidth().semantics { selected = current },
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(exercise.pattern.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text("${exercise.startBpm} BPM", style = MaterialTheme.typography.labelLarge)
            }
            Text(exercise.objective)
            if (current) Text("현재 선택", style = MaterialTheme.typography.labelMedium)
        }
    }
}
