package io.github.sagwatteok.drumpractice.feature.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.sagwatteok.drumpractice.core.midi.Drum

internal fun TransportState.guideTargets(): Set<Drum> {
    val current = position ?: return emptySet()
    val bar = current.bar ?: return emptySet()
    return if (running) plan.pattern.bars[bar][current.stepInBar] else emptySet()
}

private data class KitPad(
    val drums: Set<Drum>,
    val label: String,
    val x: Float,
    val y: Int,
    val width: Int,
    val height: Int,
)

private val pads = listOf(
    KitPad(setOf(Drum.CRASH), "크래시", 0.15f, 15, 48, 24),
    KitPad(setOf(Drum.RIDE), "라이드", 0.85f, 15, 48, 24),
    KitPad(setOf(Drum.KICK), "킥", 0.5f, 80, 48, 48),
    KitPad(setOf(Drum.TOM_1), "탐 1", 0.39f, 36, 37, 37),
    KitPad(setOf(Drum.TOM_2), "탐 2", 0.61f, 36, 37, 37),
    KitPad(setOf(Drum.HI_HAT, Drum.CLOSED_HI_HAT, Drum.OPEN_HI_HAT, Drum.HI_HAT_PEDAL),
        "하이햇", 0.14f, 49, 47, 25),
    KitPad(setOf(Drum.SNARE, Drum.SIDE_STICK, Drum.RIMSHOT), "스네어", 0.24f, 82, 45, 42),
    KitPad(setOf(Drum.FLOOR_TOM), "플로어 탐", 0.78f, 77, 55, 44),
)

@Composable
internal fun ExerciseScoreAndKit(state: TransportState, landscape: Boolean) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (landscape && maxWidth >= 700.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    ExerciseScore(state, showContext = false, landscape = true)
                }
                PracticeKit(state, Modifier.width(206.dp).heightIn(min = 176.dp))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExerciseScore(state, showContext = !landscape, landscape = landscape)
                PracticeKit(state, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun PracticeKit(state: TransportState, modifier: Modifier) {
    val targets = state.guideTargets()
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val position = state.position
    val bar = position?.bar
    val prompt = when {
        targets.isNotEmpty() -> targets.sortedBy { it.ordinal }.joinToString(" · ") { it.label }
        !state.running || position == null || bar == null -> "악보 위치 안내"
        state.exercise.showsRest(bar, position.stepInBar) -> "쉼"
        else -> "타격 없음"
    }
    Column(
        modifier.background(colors.surfaceContainerLow, RoundedCornerShape(15.dp)).padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("칠 위치", style = type.labelLarge, fontWeight = FontWeight.Bold)
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(110.dp).clearAndSetSemantics {},
            contentAlignment = Alignment.TopCenter,
        ) {
            val diagramWidth = minOf(maxWidth, 270.dp)
            for (pad in pads) {
                val active = pad.drums.any { it in targets }
                val fill = if (active) Color(0xFFCAB1D7) else colors.surfaceContainerHigh
                val ink = if (active) Color(0xFF26192E) else colors.onSurfaceVariant
                Box(
                    Modifier.offset(x = diagramWidth * (pad.x - 0.5f), y = (pad.y - pad.height / 2f).dp)
                        .size(pad.width.dp, pad.height.dp)
                        .background(fill, CircleShape)
                        .border(if (active) 2.5.dp else 1.dp, if (active) colors.onSurface else colors.outline, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(pad.label, color = ink, style = type.labelSmall,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                }
            }
        }
        Text(prompt, color = if (targets.isEmpty()) colors.onSurfaceVariant else colors.onSurface,
            style = type.labelMedium, fontWeight = if (targets.isEmpty()) FontWeight.Normal else FontWeight.Bold)
    }
}
