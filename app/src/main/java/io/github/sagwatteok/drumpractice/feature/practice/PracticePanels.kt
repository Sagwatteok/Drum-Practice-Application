package io.github.sagwatteok.drumpractice.feature.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sagwatteok.drumpractice.R
import io.github.sagwatteok.drumpractice.core.midi.Drum
import io.github.sagwatteok.drumpractice.core.scoring.HitSource
import io.github.sagwatteok.drumpractice.core.scoring.Judgment
import io.github.sagwatteok.drumpractice.core.scoring.PracticeScore

@Composable
fun MetronomeSettings(state: TransportState, transport: PracticeTransport) {
    var bpmText by rememberSaveable(state.plan.bpm) { mutableStateOf(state.plan.bpm.toString()) }
    val newBpm = bpmText.toIntOrNull()?.takeIf { it in 40..240 }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = bpmText,
            onValueChange = { bpmText = it.filter(Char::isDigit).take(3) },
            label = { Text("BPM (40–240)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(0.48f),
        )
        OutlinedButton(
            onClick = { newBpm?.let(transport::setBpm) },
            enabled = newBpm != null && newBpm != state.plan.bpm,
        ) { Text("BPM 적용") }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = state.plan.repeat, onClick = { transport.setRepeat(!state.plan.repeat) },
            label = { Text("반복") })
        FilterChip(selected = state.autoMock, onClick = { transport.setAutoMock(!state.autoMock) },
            enabled = !state.running, label = { Text("Mock 자동 타격") })
    }
    state.clockSource?.let { Text(it.label, style = MaterialTheme.typography.bodySmall) }
    state.output?.let { Text("오디오 출력 · $it", style = MaterialTheme.typography.bodySmall) }
}

@Composable
fun LessonPlayback(
    state: TransportState,
    start: () -> Unit,
    stop: () -> Unit,
    openLibrary: () -> Unit,
    compact: Boolean,
    navigationPending: Boolean,
    usbConnected: Boolean,
) {
    val position = state.position
    val status = when {
        position == null -> state.message.ifBlank { "연습 대기 중" }
        position.bar == null -> "카운트인 · ${position.beat}/4박"
        else -> "현재 · ${position.bar + 1}마디 · ${position.beat}/4박"
    }
    val positionText = "${state.plan.bpm} BPM · $status"
    val loss = state.inputLoss
    val warning = if (loss.packets > 0) {
        "신뢰도 저하 · 입력 패킷 ${loss.packets}개, 채점 타격 ${loss.noteOns}개 누락"
    } else null
    if (compact) {
        val colors = MaterialTheme.colorScheme
        val type = MaterialTheme.typography
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalIconButton(openLibrary, modifier = Modifier.size(48.dp), enabled = !navigationPending,
                shape = RoundedCornerShape(12.dp)) {
                Icon(painterResource(R.drawable.practice_back), contentDescription = "연습 선택",
                    modifier = Modifier.size(12.6.dp, 11.6.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(state.exercise.category.label, color = colors.onSurfaceVariant, style = type.labelMedium)
                Text(state.plan.pattern.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = type.titleLarge)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.practice_usb), contentDescription = null,
                    modifier = Modifier.size(11.6.dp, 13.6.dp), tint = colors.primary)
                Text(if (usbConnected) "USB 연결됨" else "USB 미연결", color = colors.primary, style = type.labelMedium)
            }
            Button(
                onClick = if (state.running) stop else start,
                enabled = !navigationPending,
                modifier = Modifier.widthIn(min = 108.dp).heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(if (state.running) "정지" else "재생")
            }
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 39.dp)
                .background(colors.surfaceContainerLow, RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("독립 연주", style = type.labelLarge)
            StatusDivider()
            Text("${state.plan.bpm} BPM", fontFamily = FontFamily.Monospace, style = type.labelLarge)
            StatusDivider()
            Text(status, Modifier.weight(1f), style = type.titleSmall)
            if (state.running && position?.bar != null && warning == null) {
                val source = if (usbConnected) HitSource.USB else HitSource.MOCK
                state.scores[source]?.last?.let { last ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (last.judgment == Judgment.PERFECT) {
                            Icon(painterResource(R.drawable.practice_check), contentDescription = null,
                                modifier = Modifier.size(11.6.dp, 8.6.dp), tint = colors.primary)
                        }
                        Text("${source.label} · ${last.judgment.label}", color = colors.primary, style = type.labelMedium)
                    }
                }
            }
        }
        if (warning != null) Text(warning, color = colors.error, style = type.bodySmall)
    } else {
        PlaybackButtons(state, start, stop, openLibrary, navigationPending)
        Text(positionText, style = MaterialTheme.typography.titleMedium)
        if (warning != null) {
            Text(warning, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun StatusDivider() {
    androidx.compose.foundation.layout.Box(
        Modifier.height(19.dp).width(1.dp).background(MaterialTheme.colorScheme.outlineVariant),
    )
}

@Composable
private fun PlaybackButtons(
    state: TransportState,
    start: () -> Unit,
    stop: () -> Unit,
    openLibrary: () -> Unit,
    navigationPending: Boolean,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(start, enabled = !state.running && !navigationPending) { Text("재생") }
        OutlinedButton(stop, enabled = state.running) { Text("정지") }
        OutlinedButton(openLibrary, enabled = !navigationPending) { Text("연습 선택") }
    }
}

@Composable
fun LessonRangeSettings(state: TransportState, transport: PracticeTransport) {
    val plan = state.plan
    Text("시작 마디", style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (bar in plan.pattern.bars.indices) {
            FilterChip(
                selected = plan.firstBar == bar,
                onClick = { transport.setPlan(plan.copy(firstBar = bar)) },
                enabled = bar in plan.bars,
                label = { Text("${bar + 1}마디부터") },
            )
        }
    }
    Text("연주 구간", style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (range in listOf(0..1, 0..0, 1..1)) {
            FilterChip(
                selected = range == plan.bars,
                onClick = { transport.setPlan(plan.copy(bars = range, firstBar = plan.firstBar.takeIf { it in range } ?: range.first)) },
                label = { Text(barRangeLabel(range)) },
            )
        }
    }
}

@Composable
fun PracticeMockPads(drums: List<Drum>, enabled: Boolean, onHit: (Drum) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        drums.forEach { drum ->
            OutlinedButton({ onHit(drum) }, enabled = enabled) { Text(drum.label) }
        }
    }
}

@Composable
fun PracticeScores(scores: Map<HitSource, PracticeScore>) {
    for (source in HitSource.entries) {
        val score = scores[source] ?: PracticeScore()
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("${source.label} 점수 · ${score.points}", style = MaterialTheme.typography.titleMedium)
            Text(listOf(Judgment.PERFECT, Judgment.GREAT, Judgment.GOOD, Judgment.BAD, Judgment.MISS)
                .joinToString(" · ") { "${it.label} ${score.count(it)}" })
            if (score.count(Judgment.WRONG_DRUM) > 0 || score.count(Judgment.EXTRA) > 0) {
                Text("다른 드럼 ${score.count(Judgment.WRONG_DRUM)} · 추가 타격 ${score.count(Judgment.EXTRA)}")
            }
            score.last?.let { last ->
                val parts = listOfNotNull(
                    last.drum?.label,
                    last.judgment.label,
                    last.offsetMs?.let { offset ->
                        val direction = if (offset < 0) "Early" else if (offset > 0) "Late" else "정박"
                        if (offset == 0.0) direction else "$direction %.1f ms".format(kotlin.math.abs(offset))
                    },
                )
                Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
