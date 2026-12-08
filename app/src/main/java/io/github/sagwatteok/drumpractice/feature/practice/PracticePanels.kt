package io.github.sagwatteok.drumpractice.feature.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sagwatteok.drumpractice.R
import io.github.sagwatteok.drumpractice.core.midi.Drum
import io.github.sagwatteok.drumpractice.core.scoring.HitSource
import io.github.sagwatteok.drumpractice.core.scoring.Judgment
import io.github.sagwatteok.drumpractice.core.scoring.PracticeScore
import io.github.sagwatteok.drumpractice.core.timing.STEPS_PER_BEAT

@Composable
fun MetronomeSettings(state: TransportState, transport: PracticeTransport) {
    var bpmText by rememberSaveable(state.plan.bpm) { mutableStateOf(state.plan.bpm.toString()) }
    val newBpm = bpmText.toIntOrNull()?.takeIf { it in 40..240 }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = bpmText,
            onValueChange = { bpmText = it.filter(Char::isDigit).take(3) },
            enabled = !state.paused,
            label = { Text("BPM (40–240)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(0.48f),
        )
        OutlinedButton(
            onClick = { newBpm?.let(transport::setBpm) },
            enabled = !state.paused && newBpm != null && newBpm != state.plan.bpm,
        ) { Text("BPM 적용") }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = state.plan.repeat, onClick = { transport.setRepeat(!state.plan.repeat) },
            enabled = !state.paused,
            label = { Text("반복") })
        FilterChip(selected = state.autoMock, onClick = { transport.setAutoMock(!state.autoMock) },
            enabled = !state.running, label = { Text("Mock 자동 타격") })
    }
    state.clockSource?.let { Text(it.label, style = MaterialTheme.typography.bodySmall) }
    state.output?.let { Text("오디오 출력 · $it", style = MaterialTheme.typography.bodySmall) }
}

@Composable
internal fun LandscapeLessonHeader(
    state: TransportState,
    usbConnected: Boolean,
    navigationPending: Boolean,
    openLibrary: () -> Unit,
    openSettings: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilledTonalIconButton(openLibrary, enabled = !navigationPending, modifier = Modifier.size(48.dp)) {
            Icon(painterResource(R.drawable.practice_back), contentDescription = "연습 선택")
        }
        Text(state.exercise.pattern.title, Modifier.weight(1f), maxLines = 1,
            overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold)
        Text(if (usbConnected) "USB 연결됨" else "USB 미연결",
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(openSettings, enabled = !navigationPending, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("재생 설정")
        }
    }
}

@Composable
internal fun LandscapeLessonStatus(state: TransportState, usbConnected: Boolean) {
    val color = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val source = if (usbConnected) HitSource.USB else HitSource.MOCK
    val score = state.scores[source]
    val loss = state.inputLoss
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .background(color.surfaceContainer, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(lessonPosition(state), style = type.titleSmall, fontWeight = FontWeight.Bold)
            if (loss.packets > 0) {
                Text("신뢰도 저하 · 입력 패킷 ${loss.packets}개, 채점 타격 ${loss.noteOns}개 누락",
                    color = color.error, style = type.bodySmall)
            } else {
                score?.last?.let { last ->
                    Text(listOfNotNull(last.drum?.label, last.offsetMs?.let { "%+.1f ms".format(it) }).joinToString(" · "),
                        color = color.onSurfaceVariant, style = type.bodySmall)
                }
            }
        }
        if (score?.last != null && loss.packets == 0L) {
            Column(horizontalAlignment = Alignment.End) {
                Text(score.last.judgment.label, color = color.primary, style = type.titleSmall)
                Text("${source.label} · ${score.points}점", color = color.onSurfaceVariant, style = type.bodySmall)
            }
        }
    }
}

@Composable
internal fun LandscapeLessonControls(
    state: TransportState,
    adjustBpm: (Int) -> Unit,
    start: () -> Unit,
    stop: () -> Unit,
    togglePause: () -> Unit,
    openSettings: () -> Unit,
    navigationPending: Boolean,
) {
    val bpm = state.plan.bpm
    val color = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.background(color.surfaceContainer, RoundedCornerShape(8.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton({ adjustBpm(-1) }, enabled = bpm > 40 && !state.paused && !navigationPending,
                modifier = Modifier.size(48.dp)) { Text("−", Modifier.semantics { contentDescription = "BPM 줄이기" }) }
            Text("$bpm BPM", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.titleMedium)
            TextButton({ adjustBpm(1) }, enabled = bpm < 240 && !state.paused && !navigationPending,
                modifier = Modifier.size(48.dp)) { Text("+", Modifier.semantics { contentDescription = "BPM 늘리기" }) }
        }
        TextButton(openSettings, enabled = !navigationPending, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
            Text(repeatDescription(state), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (state.running) {
            FilledTonalButton(stop, modifier = Modifier.widthIn(min = 80.dp).heightIn(min = 48.dp)) {
                Text("정지")
            }
            Button(togglePause, enabled = !navigationPending,
                modifier = Modifier.widthIn(min = 112.dp).heightIn(min = 48.dp)) {
                Text(if (state.paused) "계속 연주" else "일시정지")
            }
        } else {
            Button(start, enabled = !navigationPending,
                modifier = Modifier.widthIn(min = 128.dp).heightIn(min = 48.dp)) { Text("재생") }
        }
    }
}

private fun lessonPosition(state: TransportState): String {
    val position = state.position ?: return state.message.ifBlank { "연습 대기 중" }
    val prefix = if (state.paused) "일시정지 · " else ""
    val bar = position.bar ?: return "${prefix}카운트인 · ${position.beat}/4박"
    val subdivision = if (position.stepInBar % STEPS_PER_BEAT == 0) "" else " &"
    return "$prefix${bar + 1}번 마디 · ${position.beat}박$subdivision"
}

@Composable
fun LessonPlayback(
    state: TransportState,
    start: () -> Unit,
    stop: () -> Unit,
    openLibrary: () -> Unit,
    navigationPending: Boolean,
    togglePause: () -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(if (state.running) togglePause else start, enabled = !navigationPending) {
            Text(when {
                state.paused -> "계속 연주"
                state.running -> "일시정지"
                else -> "재생"
            })
        }
        OutlinedButton(stop, enabled = state.running) { Text("정지") }
        OutlinedButton(openLibrary, enabled = !navigationPending) { Text("연습 선택") }
    }
    Text("${state.plan.bpm} BPM · ${lessonPosition(state)}", style = MaterialTheme.typography.titleMedium)
    val loss = state.inputLoss
    if (loss.packets > 0) {
        Text("신뢰도 저하 · 입력 패킷 ${loss.packets}개, 채점 타격 ${loss.noteOns}개 누락",
            color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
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
                enabled = !state.paused && bar in plan.bars,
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
                enabled = !state.paused,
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
