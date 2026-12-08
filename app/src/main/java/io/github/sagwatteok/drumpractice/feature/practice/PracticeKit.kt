package io.github.sagwatteok.drumpractice.feature.practice

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sagwatteok.drumpractice.R
import io.github.sagwatteok.drumpractice.core.midi.Drum

internal fun TransportState.guideTargets(): Set<Drum> {
    val current = position ?: return emptySet()
    val bar = current.bar ?: return emptySet()
    return if (running) plan.pattern.bars[bar][current.stepInBar] else emptySet()
}

private data class KitPart(
    @param:DrawableRes val artwork: Int,
    val x: Float,
    val y: Float,
    val label: String = "",
    val drums: Set<Drum> = emptySet(),
    @param:DrawableRes val highlight: Int? = null,
)

// Offsets are in the coordinate system of the Figma kit background.
private val kitParts = listOf(
    KitPart(R.drawable.kit_stand, 13.3f, 26.4f),
    KitPart(R.drawable.kit_crash, 7.86f, 11.68f, "크래시", setOf(Drum.CRASH)),
    KitPart(R.drawable.kit_ride, 115.02f, 11.67f, "라이드", setOf(Drum.RIDE)),
    KitPart(R.drawable.kit_high_tom, 48.16f, 35.3f, "탐 1", setOf(Drum.TOM_1)),
    KitPart(R.drawable.kit_mid_tom, 89.18f, 35.3f, "탐 2", setOf(Drum.TOM_2)),
    KitPart(R.drawable.kit_hi_hat, 4.06f, 61.81f, "하이햇",
        setOf(Drum.HI_HAT, Drum.CLOSED_HI_HAT, Drum.OPEN_HI_HAT, Drum.HI_HAT_PEDAL), R.drawable.kit_hi_hat_highlight),
    KitPart(R.drawable.kit_snare, 30.64f, 79.26f, "스네어",
        setOf(Drum.SNARE, Drum.SIDE_STICK, Drum.RIMSHOT), R.drawable.kit_snare_highlight),
    KitPart(R.drawable.kit_floor_tom, 104.35f, 77.74f, "플로어 탐", setOf(Drum.FLOOR_TOM)),
    KitPart(R.drawable.kit_pedal, 76.5f, 81.7f, "킥", setOf(Drum.KICK)),
)

@Composable
internal fun ExerciseScoreAndKit(
    state: TransportState,
    landscape: Boolean,
    status: @Composable () -> Unit = {},
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (landscape && maxWidth >= 564.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(0.65f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExerciseScore(state, showContext = false, landscape = true)
                    status()
                }
                PracticeKit(state, Modifier.weight(0.35f).heightIn(min = 218.dp))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExerciseScore(state, showContext = !landscape, landscape = landscape)
                status()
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
    val ghostSnare = bar != null && state.exercise.isGhostSnare(bar, position.stepInBar)
    val prompt = when {
        targets.isNotEmpty() -> targets.sortedWith(compareBy({ it != Drum.CLOSED_HI_HAT }, { it.ordinal }))
            .joinToString(" + ") { if (it == Drum.SNARE && ghostSnare) "${it.label}(고스트)" else it.label }
        !state.running -> "재생하면 칠 위치가 표시됩니다"
        position == null || bar == null -> "카운트인"
        state.exercise.showsRest(bar, position.stepInBar) ||
            state.exercise.showsQuarterRest(bar, position.stepInBar - position.stepInBar % position.stepsPerBeat) -> "쉼"
        else -> "타격 없음"
    }
    Column(
        modifier.background(colors.surfaceContainerLow, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("드럼 가이드", style = type.titleSmall, fontWeight = FontWeight.Bold)
            Text("악보 기준", color = colors.onSurfaceVariant, style = type.labelSmall)
        }
        KitDiagram(targets)
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            HorizontalDivider(color = colors.outlineVariant)
            Text(
                prompt,
                color = if (targets.isEmpty()) colors.onSurfaceVariant else colors.primary,
                style = type.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun KitDiagram(targets: Set<Drum>) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxWidth().clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        val scale = (maxWidth / 174.8.dp).coerceAtMost(1f)
        val diagramWidth = 174.8.dp * scale
        val sourceWidth = painterResource(R.drawable.kit_background).intrinsicSize.width
        Box(Modifier.size(diagramWidth, 144.4.dp * scale)) {
            for (part in kitParts) {
                val active = part.drums.any { it in targets }
                val painter = painterResource(part.artwork)
                val width = diagramWidth * (painter.intrinsicSize.width / sourceWidth)
                val height = width * (painter.intrinsicSize.height / painter.intrinsicSize.width)
                Box(
                    Modifier.offset(part.x.dp * scale, part.y.dp * scale).size(width, height),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(painter, null, Modifier.size(width, height), contentScale = ContentScale.FillBounds,
                        colorFilter = if (active && part.highlight == null) ColorFilter.tint(colors.primary) else null)
                    if (active) {
                        part.highlight?.let {
                            Image(painterResource(it), null, Modifier.size(width, height),
                                colorFilter = ColorFilter.tint(colors.primary))
                        }
                        Text(
                            part.label,
                            style = TextStyle(color = colors.onPrimary, fontSize = 9.sp * scale,
                                fontWeight = FontWeight.Bold, platformStyle = PlatformTextStyle(includeFontPadding = false)),
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}
