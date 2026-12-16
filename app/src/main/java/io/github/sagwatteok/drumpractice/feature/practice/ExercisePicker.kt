package io.github.sagwatteok.drumpractice.feature.practice

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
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

internal enum class ExerciseDifficultySort(val label: String) {
    INTERMEDIATE_FIRST("중급 이상 먼저"),
    EASIEST_FIRST("낮은 난이도순"),
    HARDEST_FIRST("높은 난이도순");

    fun order(exercises: List<PracticeExercise>): List<PracticeExercise> = when (this) {
        INTERMEDIATE_FIRST -> exercises.sortedBy { it.difficulty == ExerciseDifficulty.BEGINNER }
        EASIEST_FIRST -> exercises.sortedBy { it.difficulty }
        HARDEST_FIRST -> exercises.sortedByDescending { it.difficulty }
    }
}

@Composable
internal fun LandscapeExercisePicker(
    category: ExerciseCategory,
    recent: PracticeExercise?,
    enabled: Boolean,
    onCategory: (ExerciseCategory) -> Unit,
    onExercise: (PracticeExercise) -> Unit,
    difficultySort: ExerciseDifficultySort,
    onDifficultySort: (ExerciseDifficultySort) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val exercises = remember(category, difficultySort) {
        difficultySort.order(practiceLibrary.filter { it.category == category })
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (category == ExerciseCategory.FILLS) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("필인 라이브러리", Modifier.weight(1f), fontWeight = FontWeight.Bold, style = type.titleLarge)
                ExerciseDifficultyMenu(difficultySort, enabled, onDifficultySort)
            }
            LandscapeExerciseCategories(category, enabled, onCategory)
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                LandscapeExerciseCategories(category, enabled, onCategory, Modifier.weight(1f))
                ExerciseDifficultyMenu(difficultySort, enabled, onDifficultySort)
            }
        }
        if (recent != null) {
            Card(
                onClick = { onExercise(recent) },
                enabled = enabled,
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerHigh),
            ) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${recent.pattern.title} · ${recent.startBpm} BPM", Modifier.weight(1f),
                        style = type.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    ExercisePickerAction("이어서 연습")
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = when {
                maxWidth >= 516.dp -> 3
                maxWidth >= 340.dp -> 2
                else -> 1
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                for (group in exercises.chunked(columns)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (exercise in group) {
                            LandscapeExerciseCard(
                                exercise, enabled, { onExercise(exercise) }, Modifier.weight(1f),
                            )
                        }
                        repeat(columns - group.size) {
                            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LandscapeExerciseCategories(
    category: ExerciseCategory,
    enabled: Boolean,
    onCategory: (ExerciseCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (option in listOf(ExerciseCategory.GROOVES, ExerciseCategory.FILLS, ExerciseCategory.SNARE)) {
            FilterChip(
                selected = category == option,
                onClick = { onCategory(option) },
                label = { Text(option.label) },
                enabled = enabled,
                shape = RoundedCornerShape(percent = 50),
                border = null,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = colors.surfaceContainer,
                    labelColor = colors.onSurfaceVariant,
                    selectedContainerColor = colors.primary,
                    selectedLabelColor = colors.onPrimary,
                ),
            )
        }
    }
}

@Composable
internal fun ExerciseDifficultyMenu(
    sort: ExerciseDifficultySort,
    enabled: Boolean,
    onSort: (ExerciseDifficultySort) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }, enabled = enabled) {
            Text("${sort.label} ↓", style = MaterialTheme.typography.labelMedium)
        }
        DropdownMenu(expanded = enabled && expanded, onDismissRequest = { expanded = false }) {
            for (option in ExerciseDifficultySort.entries) {
                val current = sort == option
                DropdownMenuItem(
                    text = {
                        Text(option.label, fontWeight = if (current) FontWeight.Bold else FontWeight.Normal)
                    },
                    onClick = {
                        expanded = false
                        onSort(option)
                    },
                    modifier = Modifier.semantics { selected = current },
                )
            }
        }
    }
}

@Composable
private fun LandscapeExerciseCard(
    exercise: PracticeExercise,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Card(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(exercise.difficulty.label, Modifier.weight(1f), color = colors.primary,
                    style = type.labelMedium, fontWeight = FontWeight.SemiBold)
                Text("${exercise.startBpm} BPM", color = colors.onSurfaceVariant,
                    style = type.labelMedium, fontFamily = FontFamily.Monospace)
            }
            ExerciseNotationPreview(exercise)
            Text(exercise.pattern.title, style = type.titleMedium, fontWeight = FontWeight.Bold,
                minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(exercise.objective, color = colors.onSurfaceVariant, style = type.bodySmall,
                minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("악보 2마디 미리보기", Modifier.weight(1f), color = colors.onSurfaceVariant,
                    style = type.labelSmall)
                ExercisePickerAction("연습하기")
            }
        }
    }
}

@Composable
private fun ExercisePickerAction(label: String) {
    val accent = MaterialTheme.colorScheme.primary
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = accent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        Icon(painterResource(R.drawable.practice_forward), null, Modifier.size(10.dp), tint = accent)
    }
}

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
            Text(exercise.difficulty.label, color = colors.primary, style = MaterialTheme.typography.labelMedium)
            Text(exercise.objective, color = colors.onSurfaceVariant)
        }
    }
}
