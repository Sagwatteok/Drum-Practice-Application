package io.github.sagwatteok.drumpractice.feature.diagnostics

import android.app.Activity
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sagwatteok.drumpractice.R
import io.github.sagwatteok.drumpractice.core.midi.Drum
import io.github.sagwatteok.drumpractice.core.midi.MidiKind
import io.github.sagwatteok.drumpractice.feature.practice.ExerciseCard
import io.github.sagwatteok.drumpractice.feature.practice.ExerciseCategory
import io.github.sagwatteok.drumpractice.feature.practice.ExerciseCategoryPicker
import io.github.sagwatteok.drumpractice.feature.practice.ExerciseDifficultyMenu
import io.github.sagwatteok.drumpractice.feature.practice.ExerciseDifficultySort
import io.github.sagwatteok.drumpractice.feature.practice.ExerciseGuide
import io.github.sagwatteok.drumpractice.feature.practice.ExerciseScoreAndKit
import io.github.sagwatteok.drumpractice.feature.practice.LessonPlayback
import io.github.sagwatteok.drumpractice.feature.practice.LandscapeLessonControls
import io.github.sagwatteok.drumpractice.feature.practice.LandscapeLessonHeader
import io.github.sagwatteok.drumpractice.feature.practice.LandscapeLessonStatus
import io.github.sagwatteok.drumpractice.feature.practice.LandscapeExercisePicker
import io.github.sagwatteok.drumpractice.feature.practice.LessonRangeSettings
import io.github.sagwatteok.drumpractice.feature.practice.MetronomeSettings
import io.github.sagwatteok.drumpractice.feature.practice.PracticeMockPads
import io.github.sagwatteok.drumpractice.feature.practice.PracticeScores
import io.github.sagwatteok.drumpractice.feature.practice.practiceLibrary
import io.github.sagwatteok.drumpractice.feature.practice.PracticeExercise

private val primaryPads = listOf(Drum.KICK, Drum.SNARE, Drum.CLOSED_HI_HAT)
private val otherPads = Drum.entries - primaryPads.toSet()

@Composable
fun PracticeScreen(model: PracticeViewModel) {
    val state by model.practice.collectAsStateWithLifecycle()
    val midi by model.connection.collectAsStateWithLifecycle()
    val audio by model.audio.snapshot.collectAsStateWithLifecycle()
    val rhythm by model.rhythm.snapshot.collectAsStateWithLifecycle()
    val inputLoss by model.inputLoss.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(0) }
    var tabBeforeLesson by rememberSaveable { mutableStateOf(0) }
    var libraryVisible by rememberSaveable { mutableStateOf(true) }
    var category by rememberSaveable { mutableStateOf(ExerciseCategory.GROOVES) }
    var difficultySort by rememberSaveable { mutableStateOf(ExerciseDifficultySort.INTERMEDIATE_FIRST) }
    var libraryCategoryOpen by rememberSaveable { mutableStateOf(false) }
    var recentExercises by rememberSaveable { mutableStateOf(hashMapOf<String, String>()) }
    var openingLibrary by rememberSaveable { mutableStateOf(false) }
    var playbackSettings by rememberSaveable { mutableStateOf(false) }
    var detailedDiagnostics by rememberSaveable { mutableStateOf(false) }
    var pendingExercise by rememberSaveable { mutableStateOf<String?>(null) }
    val configuration = LocalConfiguration.current
    val landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        configuration.screenWidthDp > configuration.screenHeightDp
    val wideLandscape = landscape && configuration.screenWidthDp >= 600
    val listState = key(tab, landscape, libraryVisible, libraryCategoryOpen, detailedDiagnostics) {
        rememberLazyListState()
    }
    var preferredOutput by rememberSaveable { mutableStateOf<Int?>(null) }
    var editing by rememberSaveable { mutableStateOf<Drum?>(null) }
    var bpmText by rememberSaveable { mutableStateOf("120") }
    var pattern by rememberSaveable { mutableStateOf(MockPattern.ON_BEAT) }

    fun openExercise(exercise: PracticeExercise) {
        pendingExercise = exercise.id
        model.selectExercise(exercise)
    }

    LaunchedEffect(openingLibrary) {
        if (openingLibrary) {
            model.rhythm.stopForNavigation()
            libraryVisible = true
            openingLibrary = false
        }
    }
    LaunchedEffect(pendingExercise, rhythm.exercise.id) {
        if (pendingExercise != null && pendingExercise == rhythm.exercise.id) {
            recentExercises = HashMap(recentExercises).apply {
                put(rhythm.exercise.category.name, rhythm.exercise.id)
            }
            libraryVisible = false
            pendingExercise = null
        }
    }
    BackHandler(enabled = tab == 3) {
        when {
            openingLibrary || pendingExercise != null -> Unit
            !libraryVisible -> openingLibrary = true
            else -> tab = tabBeforeLesson
        }
    }
    BackHandler(enabled = wideLandscape && tab == 0 && detailedDiagnostics) {
        detailedDiagnostics = false
    }

    val currentTab = tab
    val showingLibrary = libraryVisible
    val compactLesson = currentTab == 3 && !showingLibrary && landscape
    val landscapeRail = wideLandscape && !compactLesson
    LaunchedEffect(currentTab, landscapeRail, detailedDiagnostics) {
        if (currentTab == 0 && landscapeRail) listState.scrollToItem(0)
    }
    fun selectTab(index: Int) {
        if (index != 3 && tab == 3) model.rhythm.stop()
        if (index == 3 && tab != 3) {
            tabBeforeLesson = tab
            model.audio.stop()
        }
        if (index == 0) detailedDiagnostics = false
        tab = index
    }

    PracticeScaffold(currentTab, showingLibrary) { insets ->
        Row(Modifier.fillMaxSize().padding(insets)) {
            if (landscapeRail) {
                PracticeLandscapeRail(currentTab, midi.active?.name) { selectTab(it) }
            }
            Column(
                Modifier.fillMaxHeight().weight(1f)
                    .padding(horizontal = if (compactLesson) 20.dp else 16.dp),
            ) {
                if (!compactLesson && !landscapeRail) {
                    Text("Drum Practice", Modifier.padding(top = 12.dp), style = MaterialTheme.typography.headlineMedium)
                    Text(midi.active?.name?.let { "MIDI 연결 · $it" } ?: midi.status)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("연결 진단", "자유 연주", "매핑", "레슨").forEachIndexed { index, title ->
                            FilterChip(currentTab == index, { selectTab(index) }, label = { Text(title) })
                        }
                    }
                }
                if (compactLesson) {
                    LandscapeLessonHeader(rhythm, midi.active != null, openingLibrary,
                        openLibrary = { openingLibrary = true }, openSettings = { playbackSettings = true })
                }
                if (landscapeRail && currentTab == 0 && detailedDiagnostics) {
                    TextButton({ detailedDiagnostics = false }) { Text("장비로") }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 20.dp),
                ) {
                    when (currentTab) {
                        0 -> {
                            if (landscapeRail && !detailedDiagnostics) {
                                item {
                                    LandscapeDevicePanel(
                                        state = state,
                                        midi = midi,
                                        audio = audio,
                                        preferredOutput = preferredOutput,
                                        onOutputSelected = { preferredOutput = it },
                                        onConnect = model::connect,
                                        onRefresh = model::refresh,
                                        onDisconnect = model::disconnect,
                                        onToggleAudio = {
                                            if (audio.playing) model.audio.stop() else model.playAudioProbe(preferredOutput)
                                        },
                                        onEditMapping = { editing = it },
                                        onOpenMapping = { selectTab(2) },
                                        onOpenDiagnostics = { detailedDiagnostics = true },
                                    )
                                }
                            } else {
                                item {
                                    Panel("USB MIDI") {
                                        Text("USB 호스트 ${support(model.hostSupported)} · Android MIDI ${support(model.midiSupported)}")
                                        Text(state.usbDevices.joinToString("\n").ifBlank { "USB 장치 없음" })
                                        midi.ports.forEach { port ->
                                            OutlinedButton({ model.connect(port) }, enabled = port != midi.active) { Text(port.name) }
                                        }
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(model::refresh) { Text("다시 검색") }
                                            if (midi.hasSelection) {
                                                OutlinedButton(model::disconnect) { Text("연결 해제") }
                                            }
                                        }
                                    }
                                }
                                item {
                                    Panel("오디오 출력") {
                                        Text("사용 가능한 출력")
                                        Text(audio.outputs.joinToString("\n").ifBlank { "출력 장치 없음" })
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilterChip(preferredOutput == null, { preferredOutput = null }, label = { Text("시스템 기본") })
                                            audio.usbOutputs.forEach {
                                                FilterChip(preferredOutput == it.id, { preferredOutput = it.id },
                                                    label = { Text(it.label) })
                                            }
                                        }
                                        Text(audio.status)
                                        Text("실제 출력 · ${audio.actualRoute ?: "재생 중에 확인"}")
                                        Text("USB 오디오 출력 중 감지한 실제 Note On · ${state.simultaneousCount}회")
                                        if (audio.playing) {
                                            OutlinedButton({ model.audio.stop() }) { Text("테스트음 중지") }
                                        } else {
                                            Button({ model.playAudioProbe(preferredOutput) }) { Text("12초 테스트음 재생") }
                                        }
                                        Text("헤드폰은 모듈 PHONES/OUTPUT에 꽂고 테스트음을 들으며 드럼을 치세요.")
                                        Text("USB 오디오를 사용할 수 없으면 MIDI는 USB에 두고 별도 아날로그 출력을 AUX IN에 연결하세요.")
                                    }
                                }
                                item {
                                    Panel("MIDI 진단 로그") {
                                        Text("MIDI 시각 → 앱 수신 · ${describe(state.usbTimestampSamplesMs, state)}")
                                        Text("앱 수신 → 처리 · ${describe(state.usbProcessingSamplesMs, state)}")
                                        Text("최근 100개 패킷 기준. 로그의 시각은 단조 증가 시간(ns)입니다.")
                                        Text("큐 포화 누락 · 패킷 ${inputLoss.packets}개 · Note On 타격 ${inputLoss.noteOns}개")
                                        OutlinedButton(model::clearSession) { Text("세션 초기화") }
                                    }
                                }
                                items(state.logs) { row ->
                                    SelectionContainer {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("${if (row.mock) "Mock" else "USB"} · ${row.hex}", fontFamily = FontFamily.Monospace)
                                            row.messages.forEach { message ->
                                                val number = if (message.kind == MidiKind.CONTROL_CHANGE) "CC" else "Note"
                                                Text("${message.kind} · Ch ${message.channel} · $number ${message.number} · 값 ${message.value}")
                                                Text("원본 ${message.sourceTimestampNanos} · 사용 ${message.timestampNanos}\n수신 ${message.receivedAtNanos} · 처리 ${row.handledAtNanos}",
                                                    style = MaterialTheme.typography.bodySmall)
                                            }
                                            HorizontalDivider()
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            item {
                                Panel("드럼 세트") {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        primaryPads.forEach { drum ->
                                            DrumPad(drum, state, model::mockHit, Modifier.weight(1f))
                                        }
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        otherPads.forEach { drum -> DrumPad(drum, state, model::mockHit) }
                                    }
                                    Text("패드를 누르면 Mock 타격을 보냅니다.")
                                }
                            }
                            item {
                                Panel("타격 요약") {
                                    HitDisplay("USB", state.usbHits)
                                    HorizontalDivider()
                                    HitDisplay("Mock", state.mockHits)
                                    DrumHitCounts(state.usbHits, state.mockHits)
                                    OutlinedButton(model::clearSession) { Text("세션 초기화") }
                                }
                            }
                            item {
                                Panel("Mock 패턴") {
                                    OutlinedTextField(bpmText, { bpmText = it.filter(Char::isDigit).take(3) },
                                        label = { Text("BPM (40–240)") }, singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MockPattern.entries.forEach {
                                            FilterChip(pattern == it, { pattern = it }, label = { Text(it.label) })
                                        }
                                    }
                                    val bpm = bpmText.toIntOrNull()?.takeIf { it in 40..240 }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            { bpm?.let { model.startMock(it, pattern) } },
                                            enabled = bpm != null && state.mappingReady && state.mockConnected && !state.mockRunning,
                                        ) { Text("패턴 시작") }
                                        if (state.mockRunning) {
                                            OutlinedButton({ model.stopMock() }) { Text("중지") }
                                        }
                                        OutlinedButton({ model.setMockConnected(!state.mockConnected) }) {
                                            Text(if (state.mockConnected) "Mock 연결 해제" else "Mock 다시 연결")
                                        }
                                    }
                                    Text(state.mockStatus)
                                }
                            }
                        }

                        2 -> {
                            item {
                                Panel("MIDI Learn") {
                                    Text("기본값은 General MIDI 예시입니다.")
                                    if (midi.active == null) {
                                        Text("MIDI Learn을 사용하려면 USB MIDI 포트를 먼저 연결하세요. Note 번호는 직접 수정할 수 있습니다.")
                                        OutlinedButton({
                                            selectTab(0)
                                            detailedDiagnostics = true
                                            model.refresh()
                                        }) { Text("연결 진단 열기") }
                                    } else {
                                        Text("Learn을 누른 뒤 모듈 패드를 한 번 치세요.")
                                    }
                                    Text("한 Note 번호는 한 드럼에 배정됩니다.")
                                    if (state.noteStatus.isNotBlank()) Text(state.noteStatus)
                                    if (state.learning != null) {
                                        OutlinedButton({ model.cancelLearn() }) { Text("Learn 취소") }
                                    }
                                }
                            }
                            items(Drum.entries) { drum ->
                                Panel(drum.label) {
                                    Text(state.mapping[drum]?.let { "Note $it" } ?: "미지정")
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button({ model.learn(drum) }, enabled = state.mappingReady && midi.active != null) { Text("Learn") }
                                        OutlinedButton({ editing = drum }, enabled = state.mappingReady) { Text("수정") }
                                    }
                                }
                            }
                        }

                        3 -> {
                            if (showingLibrary) {
                                if (landscapeRail) {
                                    val recent = practiceLibrary.find { it.id == recentExercises[category.name] }
                                    item {
                                        LandscapeExercisePicker(
                                            category = category,
                                            recent = recent,
                                            enabled = pendingExercise == null,
                                            difficultySort = difficultySort,
                                            onDifficultySort = { difficultySort = it },
                                            onCategory = {
                                                category = it
                                                libraryCategoryOpen = true
                                            },
                                            onExercise = {
                                                libraryCategoryOpen = true
                                                openExercise(it)
                                            },
                                        )
                                    }
                                } else if (libraryCategoryOpen) {
                                    val exercises = difficultySort.order(practiceLibrary.filter { it.category == category })
                                    val recent = exercises.find { it.id == recentExercises[category.name] }
                                    item {
                                        Column {
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                TextButton({ libraryCategoryOpen = false }) { Text("카테고리") }
                                                ExerciseDifficultyMenu(
                                                    difficultySort, pendingExercise == null,
                                                    onSort = { difficultySort = it },
                                                )
                                                if (recent != null) {
                                                    TextButton({ openExercise(recent) }, enabled = pendingExercise == null) {
                                                        Text("이어하기 · ${recent.pattern.title}")
                                                    }
                                                }
                                            }
                                            Text(category.label, style = MaterialTheme.typography.titleLarge)
                                        }
                                    }
                                    items(exercises, key = { it.id }) { exercise ->
                                        ExerciseCard(
                                            exercise, exercise.id == recent?.id,
                                            enabled = pendingExercise == null,
                                        ) {
                                            openExercise(exercise)
                                        }
                                    }
                                } else {
                                    item {
                                        ExerciseCategoryPicker(
                                            enabled = pendingExercise == null,
                                            onSelect = {
                                                category = it
                                                libraryCategoryOpen = true
                                            },
                                            onInputSettings = { tab = 2 },
                                        )
                                    }
                                }
                            } else {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(if (compactLesson) 6.dp else 8.dp)) {
                                        if (!compactLesson) {
                                            Text(rhythm.plan.pattern.title, style = MaterialTheme.typography.headlineSmall)
                                            LessonPlayback(
                                                rhythm, { model.startRhythm(preferredOutput) }, model.rhythm::stop,
                                                togglePause = model.rhythm::togglePause,
                                                openLibrary = { openingLibrary = true },
                                                navigationPending = openingLibrary,
                                            )
                                        }
                                        ExerciseScoreAndKit(rhythm, landscape = compactLesson) {
                                            if (compactLesson) LandscapeLessonStatus(rhythm, midi.active != null)
                                        }
                                        if (compactLesson) {
                                            ExerciseGuide(rhythm.exercise, compact = true)
                                        }
                                    }
                                }
                                if (!compactLesson) item {
                                    Panel("재생 설정") {
                                        LessonRangeSettings(rhythm, model.rhythm)
                                        MetronomeSettings(rhythm, model.rhythm)
                                    }
                                }
                                item {
                                    Panel("Mock 패드") {
                                        PracticeMockPads(
                                            rhythm.exercise.drums, state.mockConnected && state.mappingReady,
                                            model::mockHit,
                                        )
                                    }
                                }
                                item {
                                    val scoreTitle = if (rhythm.inputLoss.packets > 0) "채점 · 신뢰도 저하" else "채점"
                                    Panel(scoreTitle) { PracticeScores(rhythm.scores) }
                                }
                            }
                        }
                    }
                }
                if (compactLesson) {
                    LandscapeLessonControls(rhythm, model.rhythm::adjustBpm,
                        start = { model.startRhythm(preferredOutput) }, stop = model.rhythm::stop,
                        togglePause = model.rhythm::togglePause,
                        openSettings = { playbackSettings = true }, navigationPending = openingLibrary)
                }
            }
        }
    }

    if (playbackSettings && tab == 3 && !libraryVisible) {
        AlertDialog(
            onDismissRequest = { playbackSettings = false },
            title = { Text("재생 설정") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(rhythm.exercise.objective)
                    LessonRangeSettings(rhythm, model.rhythm)
                    MetronomeSettings(rhythm, model.rhythm)
                }
            },
            confirmButton = { TextButton({ playbackSettings = false }) { Text("닫기") } },
        )
    }

    editing?.let { drum ->
        var value by rememberSaveable(drum) { mutableStateOf(state.mapping[drum]?.toString().orEmpty()) }
        val note = value.toIntOrNull()?.takeIf { it in 0..127 }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("${drum.label} MIDI Note") },
            text = {
                OutlinedTextField(value, { value = it.filter(Char::isDigit).take(3) },
                    label = { Text("0–127 · 비우면 매핑 해제") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            },
            confirmButton = {
                TextButton({ model.saveMapping(drum, note); editing = null }, enabled = value.isEmpty() || note != null) { Text("저장") }
            },
            dismissButton = { TextButton({ editing = null }) { Text("취소") } },
        )
    }
}

@Composable
private fun PracticeLandscapeRail(tab: Int, deviceName: String?, onSelect: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Column(
        Modifier.width(128.dp).fillMaxHeight().background(colors.surfaceContainerLow)
            .padding(horizontal = 10.dp, vertical = 12.dp),
    ) {
        Text("DRUM", Modifier.padding(horizontal = 8.dp), style = type.titleMedium, fontWeight = FontWeight.Bold)
        Text("PRACTICE", Modifier.padding(start = 8.dp, bottom = 12.dp), color = colors.onSurfaceVariant,
            style = type.labelSmall)
        val destinations = listOf(
            Triple(3, "레슨", R.drawable.figma_nav_lessons),
            Triple(1, "자유 연주", R.drawable.figma_nav_free_play),
            Triple(0, "장비", R.drawable.figma_nav_devices),
            Triple(2, "매핑", R.drawable.figma_nav_settings),
        )
        LazyColumn(
            Modifier.weight(1f).selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(destinations, key = { it.first }) { (index, label, icon) ->
                val selected = tab == index
                val tint = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant
                Row(
                    Modifier.fillMaxWidth()
                        .background(if (selected) colors.secondaryContainer else colors.surfaceContainerLow,
                            RoundedCornerShape(8.dp))
                        .selectable(selected, role = Role.Tab, onClick = { onSelect(index) })
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(18.dp), tint = tint)
                    Text(label, color = tint, style = type.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp)) {
            Text(if (deviceName != null) "USB MIDI 연결됨" else "USB 미연결",
                color = colors.onSurfaceVariant, style = type.labelSmall)
            if (deviceName != null) {
                Text(deviceName, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = colors.onSurfaceVariant, style = type.labelSmall)
            }
        }
    }
}

@Composable
private fun PracticeScaffold(
    destination: Int,
    showingLibrary: Boolean,
    content: @Composable (PaddingValues) -> Unit,
) {
    val view = LocalView.current
    val lightBars = !isSystemInDarkTheme()
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = lightBars
            isAppearanceLightNavigationBars = lightBars
        }
    }
    key(destination, showingLibrary) {
        Scaffold(content = content)
    }
}

private fun support(available: Boolean) = if (available) "지원" else "미지원"

@Composable
private fun DrumPad(drum: Drum, state: PracticeState, onHit: (Drum) -> Unit, modifier: Modifier = Modifier) {
    val mapped = drum in state.mapping
    val padModifier = if (state.mappingReady && !mapped) {
        modifier.semantics { stateDescription = "미지정" }
    } else modifier
    FilterChip(
        selected = drum in state.activePads,
        onClick = { onHit(drum) },
        enabled = state.mockConnected && state.mappingReady && mapped,
        modifier = padModifier,
        label = { Text(drum.label) },
    )
}

@Composable
private fun DrumHitCounts(usb: HitSummary, mock: HitSummary) {
    if (usb.counts.isEmpty() && mock.counts.isEmpty()) return
    HorizontalDivider()
    Text("패드별 횟수", style = MaterialTheme.typography.titleMedium)
    Drum.entries.forEach { drum ->
        val usbCount = usb.counts.getOrDefault(drum, 0)
        val mockCount = mock.counts.getOrDefault(drum, 0)
        if (usbCount != 0L || mockCount != 0L) {
            Text("${drum.label} · USB $usbCount / Mock $mockCount")
        }
    }
}

@Composable
private fun HitDisplay(source: String, summary: HitSummary) {
    Text("$source · ${summary.total}회", style = MaterialTheme.typography.titleMedium)
    if (summary.latestHits.isEmpty()) Text("타격 대기 중")
    summary.latestHits.forEach { hit ->
        Text(hit.drumType?.label ?: "매핑되지 않은 드럼", style = MaterialTheme.typography.headlineSmall)
        Text("Note ${hit.noteNumber} · Velocity ${hit.velocity}")
        LinearProgressIndicator(progress = { hit.velocity / 127f }, modifier = Modifier.fillMaxWidth())
    }
}

private fun describe(samples: List<Double>, state: PracticeState) =
    if (samples.isEmpty()) "측정값 없음"
    else "평균 %.2f ms · 표준편차 %.2f ms (n=%d)".format(samples.average(), state.spread(samples), samples.size)

@Composable
private fun Panel(title: String?, compact: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(if (compact) 10.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
        ) {
            if (title != null) Text(title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}
