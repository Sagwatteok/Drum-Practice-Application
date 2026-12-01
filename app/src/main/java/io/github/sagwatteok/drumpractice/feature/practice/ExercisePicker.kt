package io.github.sagwatteok.drumpractice.feature.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("레슨", Modifier.weight(1f), style = type.headlineSmall)
            FilledTonalButton(onInputSettings, enabled = enabled, shape = RoundedCornerShape(12.dp)) {
                Text("입력 설정")
            }
        }
        Column {
            Text("연습 선택", style = type.headlineMedium)
            Text("내장 연습 · 오프라인 가능", color = colors.onSurfaceVariant, style = type.bodySmall)
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val primary = listOf(ExerciseCategory.GROOVES, ExerciseCategory.FILLS)
            if (maxWidth >= 580.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    for (option in primary) {
                        CategoryCard(option, enabled, { onSelect(option) }, Modifier.weight(1f))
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
        FilledTonalButton({ onSelect(ExerciseCategory.SNARE) }, enabled = enabled, shape = RoundedCornerShape(12.dp)) {
            Text(ExerciseCategory.SNARE.label)
        }
    }
}

@Composable
private fun CategoryCard(
    category: ExerciseCategory,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val summary = when (category) {
        ExerciseCategory.GROOVES -> "닫힌 하이햇부터 기본 8비트까지"
        ExerciseCategory.SNARE -> "싱글 파라디들과 교대 타격"
        ExerciseCategory.FILLS -> "스네어에서 탐으로 이어 치기"
    }
    val pattern = practiceLibrary.first { it.category == category }.pattern
    val preview = if (category == ExerciseCategory.FILLS) pattern.bars.last() else pattern.bars.first()
    Card(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 120.dp).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        ) {
            Row(
                Modifier.height(28.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                preview.forEachIndexed { index, drums ->
                    Box(
                        Modifier.width(5.dp).height((5 + drums.size * if (index % 2 == 0) 10 else 5).dp)
                            .background(colors.primary.copy(alpha = if (index % 2 == 0) 0.9f else 0.5f), RoundedCornerShape(2.dp)),
                    )
                }
            }
            Text(category.label, style = type.titleMedium)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(summary, Modifier.weight(1f), color = colors.onSurfaceVariant, style = type.bodySmall)
                Icon(painterResource(R.drawable.practice_forward), contentDescription = null, tint = colors.primary)
            }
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
