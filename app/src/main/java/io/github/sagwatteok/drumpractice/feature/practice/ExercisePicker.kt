package io.github.sagwatteok.drumpractice.feature.practice

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.sagwatteok.drumpractice.R

@Composable
fun ExerciseCategoryPicker(
    enabled: Boolean,
    onSelect: (ExerciseCategory) -> Unit,
    onInputSettings: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("레슨", Modifier.weight(1f), style = type.headlineMedium, fontWeight = FontWeight.Bold)
            FilledTonalButton(
                onInputSettings, enabled = enabled, shape = RoundedCornerShape(12.dp),
                modifier = Modifier.widthIn(min = 120.dp).heightIn(min = 48.dp),
            ) {
                Text("입력 설정")
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val primary = listOf(ExerciseCategory.GROOVES, ExerciseCategory.FILLS)
            if (maxWidth >= 520.dp) {
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (option in primary) {
                        CategoryCard(option, enabled, { onSelect(option) }, Modifier.weight(1f), wide = true)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (option in primary) {
                        CategoryCard(option, enabled, { onSelect(option) })
                    }
                }
            }
        }
        TextButton({ onSelect(ExerciseCategory.SNARE) }, enabled = enabled) {
            Text(ExerciseCategory.SNARE.label, color = colors.onSurface)
            Icon(painterResource(R.drawable.practice_forward), null, Modifier.padding(start = 8.dp).size(12.dp),
                tint = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun CategoryCard(
    category: ExerciseCategory,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    wide: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val fill = category == ExerciseCategory.FILLS
    val summary = if (fill) "마디를 잇는 스네어와 탐" else "일정한 그루브와 킥 변형"
    Card(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(9.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = if (wide) 196.dp else 152.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(category.label, style = type.headlineSmall, fontWeight = FontWeight.Bold)
                Text(summary, color = colors.onSurfaceVariant, style = type.bodyMedium)
            }
            CategoryNotationPreview(fill)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("열기", style = type.labelLarge, fontWeight = FontWeight.Bold)
                Icon(painterResource(R.drawable.practice_forward), null, Modifier.size(14.dp), tint = colors.onSurface)
            }
        }
    }
}

@Composable
private fun CategoryNotationPreview(fill: Boolean) {
    val colors = MaterialTheme.colorScheme
    val staff = colors.outline.copy(alpha = 0.75f)
    val offsets = if (fill) fillPreviewNotes else groovePreviewNotes
    BoxWithConstraints(Modifier.widthIn(max = 324.dp).fillMaxWidth().height(48.dp)) {
        Canvas(Modifier.fillMaxWidth().height(42.dp)) {
            repeat(3) { line ->
                val y = (4 + line * 14).dp.toPx()
                drawLine(staff, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }
        }
        val note = painterResource(if (fill) R.drawable.lesson_preview_drum else R.drawable.lesson_preview_hat)
        offsets.forEach { (x, y) ->
            Icon(note, null, Modifier.offset(x = (maxWidth - 16.dp) * (x / 308f), y = (4 + y).dp)
                .size(16.dp, 28.dp), tint = colors.onSurface)
        }
    }
}

private val groovePreviewNotes = List(8) { (27 + 37 * it) to 0 }
private val fillPreviewNotes = listOf(27 to 0, 101 to 16, 175 to 8, 212 to 16, 249 to 0, 286 to 8)

@Composable
fun ExerciseCard(exercise: PracticeExercise, current: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(9.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
        border = BorderStroke(1.dp, if (current) colors.primary else colors.outlineVariant),
        modifier = Modifier.fillMaxWidth().semantics { selected = current },
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(exercise.pattern.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text("${exercise.startBpm} BPM", style = MaterialTheme.typography.labelLarge)
            }
            Text(exercise.objective, color = colors.onSurfaceVariant)
        }
    }
}
