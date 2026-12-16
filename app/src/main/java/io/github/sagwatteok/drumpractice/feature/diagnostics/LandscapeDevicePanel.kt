package io.github.sagwatteok.drumpractice.feature.diagnostics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sagwatteok.drumpractice.core.audio.ProbeState
import io.github.sagwatteok.drumpractice.core.midi.Drum
import io.github.sagwatteok.drumpractice.core.midi.MidiConnection
import io.github.sagwatteok.drumpractice.core.midi.MidiPort

private val deviceMappingPreview = listOf(Drum.KICK, Drum.SNARE, Drum.CLOSED_HI_HAT, Drum.TOM_1)

@Composable
internal fun LandscapeDevicePanel(
    state: PracticeState,
    midi: MidiConnection,
    audio: ProbeState,
    preferredOutput: Int?,
    onOutputSelected: (Int?) -> Unit,
    onConnect: (MidiPort) -> Unit,
    onRefresh: () -> Unit,
    onDisconnect: () -> Unit,
    onToggleAudio: () -> Unit,
    onEditMapping: (Drum) -> Unit,
    onOpenMapping: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showGuide by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    BoxWithConstraints(
        modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
    ) {
        val readableWidth = maxWidth / LocalDensity.current.fontScale.coerceAtLeast(1f)
        val sideBySide = readableWidth >= 540.dp
        val stackActions = readableWidth < 300.dp
        val inputAndOutput: @Composable (Modifier) -> Unit = { cardModifier ->
            Column(cardModifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DeviceMidiCard(midi, state.usbDevices, onConnect, onRefresh, onDisconnect)
                DeviceAudioCard(audio, preferredOutput, onOutputSelected, onToggleAudio, stackActions)
            }
        }
        val mapping: @Composable (Modifier) -> Unit = { cardModifier ->
            DeviceMappingCard(
                state, midi.active != null, onEditMapping, onOpenMapping, stackActions, cardModifier,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("장비", Modifier.weight(1f), style = type.titleLarge, fontWeight = FontWeight.Bold)
                TextButton({ showGuide = true }) { Text("연결 가이드 ↗", style = type.labelMedium) }
            }
            if (sideBySide) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    inputAndOutput(Modifier.weight(0.59f))
                    mapping(Modifier.weight(0.41f))
                }
            } else {
                inputAndOutput(Modifier.fillMaxWidth())
                mapping(Modifier.fillMaxWidth())
            }
            DeviceActionRow(stackActions) { messageModifier ->
                Text("입력이 없나요? 데이터 케이블과 MIDI 포트를 확인하세요.",
                    messageModifier, style = type.bodySmall, color = colors.onSurfaceVariant)
                TextButton(onOpenDiagnostics) { Text("상세 MIDI 진단 →", style = type.labelMedium) }
            }
        }
    }

    if (showGuide) {
        AlertDialog(
            onDismissRequest = { showGuide = false },
            title = { Text("연결 가이드") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("데이터 전송이 가능한 USB 케이블로 전자드럼과 Android 기기를 연결하고 입력 포트를 선택하세요.")
                    Text("모듈의 PHONES/OUTPUT에 헤드폰을 연결한 뒤 테스트음을 재생해 출력 경로를 확인하세요.")
                    Text("USB 오디오를 사용할 수 없으면 MIDI를 USB에 두고 별도 아날로그 출력을 모듈 AUX IN에 연결할 수 있습니다.")
                }
            },
            confirmButton = { TextButton({ showGuide = false }) { Text("닫기") } },
        )
    }
}

@Composable
private fun DeviceMidiCard(
    midi: MidiConnection,
    usbDevices: List<String>,
    onConnect: (MidiPort) -> Unit,
    onRefresh: () -> Unit,
    onDisconnect: () -> Unit,
) {
    var showPorts by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val active = midi.active
    val portPickerEnabled = midi.ports.isNotEmpty() || midi.hasSelection
    DeviceCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("USB MIDI", Modifier.weight(1f), color = colors.onSurfaceVariant,
                fontFamily = FontFamily.Monospace, style = type.labelSmall)
            Text(if (active != null) "● 연결됨" else midi.status,
                color = if (active != null) colors.primary else colors.onSurfaceVariant,
                style = type.labelSmall)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(active?.name?.substringBefore(" · ") ?: usbDevices.firstOrNull() ?: "USB 장치 없음",
                Modifier.weight(1f), style = type.titleMedium, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            DeviceLink(if (active != null) "다시 연결 ↻" else "다시 검색 ↻",
                onClick = { if (active != null) onConnect(active) else onRefresh() })
        }
        Box(Modifier.fillMaxWidth()) {
            val portLabel = active?.name ?: if (portPickerEnabled) "포트 선택" else "선택할 포트 없음"
            DeviceSelector("입력 포트", portLabel, enabled = portPickerEnabled) {
                showPorts = true
            }
            DropdownMenu(showPorts, { showPorts = false }) {
                midi.ports.forEach { port ->
                    DropdownMenuItem(
                        text = { Text(port.name) },
                        onClick = { showPorts = false; onConnect(port) },
                        enabled = port != active,
                    )
                }
                if (midi.hasSelection) {
                    DropdownMenuItem(text = { Text("연결 해제") },
                        onClick = { showPorts = false; onDisconnect() })
                }
            }
        }
    }
}

@Composable
private fun DeviceAudioCard(
    audio: ProbeState,
    preferredOutput: Int?,
    onOutputSelected: (Int?) -> Unit,
    onToggleAudio: () -> Unit,
    stackActions: Boolean,
) {
    var showOutputs by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    DeviceCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("오디오 출력", Modifier.weight(1f), style = type.titleSmall, fontWeight = FontWeight.Bold)
            Text(if (audio.playing) "재생 중" else if (audio.actualRoute != null) "경로 확인됨" else "확인 필요",
                color = colors.primary, style = type.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("모듈 헤드폰에서 테스트음이 들리는지 확인하세요.",
            style = type.bodySmall, color = colors.onSurfaceVariant)
        if (audio.usbOutputs.isNotEmpty() || preferredOutput != null) {
            Box(Modifier.fillMaxWidth()) {
                val selected = audio.usbOutputs.firstOrNull { it.id == preferredOutput }
                val outputLabel = when {
                    selected != null -> selected.label
                    preferredOutput == null -> "시스템 기본"
                    else -> "연결 해제된 출력"
                }
                DeviceSelector("선호 출력", outputLabel) { showOutputs = true }
                DropdownMenu(showOutputs, { showOutputs = false }) {
                    DropdownMenuItem(
                        text = { Text("시스템 기본") },
                        onClick = { showOutputs = false; onOutputSelected(null) },
                    )
                    audio.usbOutputs.forEach { output ->
                        DropdownMenuItem(
                            text = { Text(output.label) },
                            onClick = { showOutputs = false; onOutputSelected(output.id) },
                        )
                    }
                }
            }
        }
        DeviceActionRow(stackActions) { messageModifier ->
            val outputStatus = when {
                audio.actualRoute != null -> "실제 출력 · ${audio.actualRoute}"
                !audio.playing && audio.status != "대기 중" -> audio.status
                else -> "실제 출력 경로 미확인"
            }
            Text(outputStatus,
                messageModifier, color = colors.onSurfaceVariant, style = type.bodySmall)
            DeviceButton(if (audio.playing) "테스트음 중지" else "12초 테스트음 재생", onToggleAudio)
        }
    }
}

@Composable
private fun DeviceMappingCard(
    state: PracticeState,
    connected: Boolean,
    onEditMapping: (Drum) -> Unit,
    onOpenMapping: () -> Unit,
    stackActions: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    DeviceCard(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("드럼 매핑", Modifier.weight(1f), style = type.titleSmall, fontWeight = FontWeight.Bold)
            DeviceLink("전체 보기 →", onClick = onOpenMapping)
        }
        Text("General MIDI 기본값 · 실제 타격으로 확인", style = type.bodySmall, color = colors.onSurfaceVariant)
        deviceMappingPreview.forEach { drum ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .clickable(enabled = state.mappingReady, role = Role.Button,
                        onClickLabel = "${drum.label} 매핑 수정") { onEditMapping(drum) },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(drum.label, Modifier.weight(1f), style = type.bodySmall)
                Text(state.mapping[drum]?.let { "NOTE $it" } ?: "미지정",
                    color = colors.onSurfaceVariant, fontFamily = FontFamily.Monospace, style = type.labelSmall)
                Text("수정", color = if (state.mappingReady) colors.primary else colors.onSurfaceVariant,
                    style = type.labelSmall)
            }
        }
        DeviceActionRow(stackActions) { messageModifier ->
            Text(if (connected) "직접 쳐서 등록하기" else "USB 연결 후 등록",
                messageModifier, color = colors.onSurfaceVariant, style = type.bodySmall)
            DeviceButton("MIDI Learn", onOpenMapping, enabled = connected && state.mappingReady)
        }
    }
}

@Composable
private fun DeviceActionRow(stacked: Boolean, content: @Composable (Modifier) -> Unit) {
    if (stacked) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            content(Modifier.fillMaxWidth())
        }
    } else {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            content(Modifier.weight(1f))
        }
    }
}

@Composable
private fun DeviceCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier, color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(10.dp)) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            content = content,
        )
    }
}

@Composable
private fun DeviceSelector(label: String, value: String, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val shape = RoundedCornerShape(5.dp)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(shape).background(colors.surfaceContainerHigh)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = colors.onSurfaceVariant, style = type.labelSmall)
        Text(value, Modifier.weight(1f), style = type.labelSmall, maxLines = 1,
            overflow = TextOverflow.Ellipsis, fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.End)
        if (enabled) Text("⌄", style = type.labelSmall)
    }
}

@Composable
private fun DeviceLink(label: String, onClick: () -> Unit) {
    Box(
        Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Text(label, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun DeviceButton(label: String, onClick: () -> Unit, enabled: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    FilledTonalButton(
        onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = colors.surfaceContainerHigh, contentColor = colors.onSurface,
        ),
    ) {
        Text(label, fontWeight = FontWeight.Bold)
    }
}
