package io.github.sagwatteok.drumpractice.feature.practice

import io.github.sagwatteok.drumpractice.core.midi.Drum
import io.github.sagwatteok.drumpractice.core.timing.PracticePattern
import io.github.sagwatteok.drumpractice.core.timing.STEPS_PER_BAR

enum class ExerciseCategory(val label: String) {
    GROOVES("기본 리듬"),
    SNARE("파라디들·스네어"),
    FILLS("필인"),
}

enum class ExerciseNotation { GROOVE, HI_HAT_QUARTERS, KICK_EIGHTHS, SNARE_EIGHTHS, FILL }

data class PracticeExercise(
    val id: String,
    val category: ExerciseCategory,
    val pattern: PracticePattern,
    val objective: String,
    val startBpm: Int,
    val notation: ExerciseNotation = ExerciseNotation.GROOVE,
    val sticking: String? = null,
) {
    val drums: List<Drum> = Drum.entries.filter { drum -> pattern.bars.any { bar -> bar.any { drum in it } } }

    init {
        require(startBpm in 40..240 && pattern.bars.size == 2)
        require(drums.isNotEmpty() && drums.all { it.staffOffset() != null })
        require(sticking == null || sticking.length == STEPS_PER_BAR &&
            sticking.all { it == 'R' || it == 'L' } &&
            pattern.bars.flatten().all { it == setOf(Drum.SNARE) })
    }

    fun showsFillLabels(bar: Int): Boolean = notation == ExerciseNotation.FILL && bar == 1

    fun showsRest(bar: Int, step: Int): Boolean =
        showsFillLabels(bar) && step >= 4 && pattern.bars[bar][step].isEmpty()

    fun isEighth(bar: Int, step: Int, drum: Drum): Boolean =
        if (drum == Drum.CLOSED_HI_HAT) notation != ExerciseNotation.HI_HAT_QUARTERS
        else when (notation) {
            ExerciseNotation.GROOVE, ExerciseNotation.HI_HAT_QUARTERS -> false
            ExerciseNotation.KICK_EIGHTHS -> drum == Drum.KICK
            ExerciseNotation.SNARE_EIGHTHS -> true
            ExerciseNotation.FILL -> showsFillLabels(bar) && step >= 4
        }
}

val defaultExercise = PracticeExercise(
    "basic-eight-beat",
    ExerciseCategory.GROOVES,
    introLesson,
    "닫힌 하이햇 8분음표에 킥 1·3박과 스네어 2·4박을 맞춥니다.",
    startBpm = 60,
)

private val kickAndBar = introLesson.bars.first().mapIndexed { step, drums ->
    if (step == 3) drums + Drum.KICK else drums
}
private val hiHatQuarterBar = introLesson.bars.first().mapIndexed { step, drums ->
    if (step % 2 == 0) drums else emptySet()
}
private val snareEighths = List(STEPS_PER_BAR) { setOf(Drum.SNARE) }

private fun fillPattern(name: String, ending: List<Set<Drum>>): PracticePattern {
    val groove = introLesson.bars.first()
    return PracticePattern(name, listOf(groove, groove.take(4) + ending))
}

val practiceLibrary: List<PracticeExercise> = listOf(
    defaultExercise,
    PracticeExercise(
        "kick-on-the-and",
        ExerciseCategory.GROOVES,
        PracticePattern("킥 앤드", listOf(kickAndBar, kickAndBar)),
        "2박의 앤드에 킥을 한 번 더 넣고 하이햇을 고르게 유지합니다.",
        startBpm = 55,
        notation = ExerciseNotation.KICK_EIGHTHS,
    ),
    PracticeExercise(
        "hi-hat-quarter-notes",
        ExerciseCategory.GROOVES,
        PracticePattern("하이햇 4분", listOf(hiHatQuarterBar, hiHatQuarterBar)),
        "정박마다 닫힌 하이햇을 치며 킥과 스네어의 기본 위치를 익힙니다.",
        startBpm = 55,
        notation = ExerciseNotation.HI_HAT_QUARTERS,
    ),
    PracticeExercise(
        "snare-single-strokes",
        ExerciseCategory.SNARE,
        PracticePattern("스네어 싱글 스트로크 · 8분 연습", listOf(snareEighths, snareEighths)),
        "오른손과 왼손을 번갈아 사용해 스트로크 간격을 고르게 맞춥니다.",
        startBpm = 50,
        notation = ExerciseNotation.SNARE_EIGHTHS,
        sticking = "RLRLRLRL",
    ),
    PracticeExercise(
        "single-paradiddle",
        ExerciseCategory.SNARE,
        PracticePattern("싱글 파라디들 · 8분 연습", listOf(snareEighths, snareEighths)),
        "RLRR LRLL 순서로 두 번 이어 치는 손을 번갈아 봅니다.",
        startBpm = 50,
        notation = ExerciseNotation.SNARE_EIGHTHS,
        sticking = "RLRRLRLL",
    ),
    PracticeExercise(
        "snare-to-high-tom",
        ExerciseCategory.FILLS,
        fillPattern("스네어에서 높은 탐", listOf(setOf(Drum.SNARE), setOf(Drum.SNARE), setOf(Drum.TOM_1), setOf(Drum.TOM_1))),
        "2마디 후반의 스네어 두 타격을 이어 높은 탐으로 옮깁니다.",
        startBpm = 55,
        notation = ExerciseNotation.FILL,
    ),
    PracticeExercise(
        "snare-to-floor-tom",
        ExerciseCategory.FILLS,
        fillPattern("스네어에서 낮은 탐까지", listOf(setOf(Drum.SNARE), setOf(Drum.TOM_1), setOf(Drum.TOM_2), setOf(Drum.FLOOR_TOM))),
        "2마디 3박부터 스네어와 세 탐을 차례로 치고 첫 박으로 돌아옵니다.",
        startBpm = 50,
        notation = ExerciseNotation.FILL,
    ),
    PracticeExercise(
        "fill-with-rests",
        ExerciseCategory.FILLS,
        fillPattern("사이에 쉬는 탐 필인", listOf(setOf(Drum.SNARE), emptySet(), setOf(Drum.TOM_1), emptySet())),
        "2마디 3·4박의 앤드에서 쉬며 다음 마디의 첫 킥을 준비합니다.",
        startBpm = 50,
        notation = ExerciseNotation.FILL,
    ),
)

internal fun Drum.staffOffset(): Float? = when (this) {
    Drum.CLOSED_HI_HAT -> -0.55f
    Drum.TOM_1 -> 0.5f
    Drum.SNARE -> 1.5f
    Drum.TOM_2 -> 2.5f
    Drum.FLOOR_TOM -> 3f
    Drum.KICK -> 3.5f
    else -> null
}

internal fun Drum.fillLabel(): String = when (this) {
    Drum.SNARE -> "S"
    Drum.TOM_1 -> "T1"
    Drum.TOM_2 -> "T2"
    Drum.FLOOR_TOM -> "F"
    else -> label
}
