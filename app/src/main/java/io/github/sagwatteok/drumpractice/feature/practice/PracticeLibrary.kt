package io.github.sagwatteok.drumpractice.feature.practice

import io.github.sagwatteok.drumpractice.core.midi.Drum
import io.github.sagwatteok.drumpractice.core.notation.SCORE_BAR_TICKS
import io.github.sagwatteok.drumpractice.core.notation.SCORE_PPQ
import io.github.sagwatteok.drumpractice.core.notation.ScoreBar
import io.github.sagwatteok.drumpractice.core.notation.ScoreNote
import io.github.sagwatteok.drumpractice.core.notation.ScoreRest
import io.github.sagwatteok.drumpractice.core.notation.ScoreValue
import io.github.sagwatteok.drumpractice.core.notation.TickScore
import io.github.sagwatteok.drumpractice.core.timing.PracticePattern
import io.github.sagwatteok.drumpractice.core.timing.STEPS_PER_BAR

enum class ExerciseCategory(val label: String) {
    GROOVES("리듬"),
    SNARE("파라디들·스네어"),
    FILLS("필인"),
}

enum class ExerciseDifficulty(val label: String) {
    BEGINNER("초급"),
    INTERMEDIATE("중급"),
    UPPER_INTERMEDIATE("중상급"),
    ADVANCED("고급"),
}

enum class ExerciseNotation {
    GROOVE, HI_HAT_QUARTERS, KICK_EIGHTHS, SNARE_EIGHTHS, FILL,
    SIXTEENTH_GROOVE, GHOST_GROOVE, SHUFFLE_GROOVE, SIXTEENTH_FILL, FILL_TO_GROOVE,
}

data class PracticeExercise(
    val score: TickScore,
    val category: ExerciseCategory,
    val objective: String,
    val startBpm: Int,
    val notation: ExerciseNotation = ExerciseNotation.GROOVE,
    val sticking: String? = null,
    val difficulty: ExerciseDifficulty = ExerciseDifficulty.BEGINNER,
) {
    val id: String get() = score.id
    val pattern = PracticePattern.fromScore(score)
    val drums: List<Drum> = Drum.entries.filter { drum -> score.bars.any { bar -> bar.notes.any { it.drum == drum } } }

    init {
        require(startBpm in 40..240 && score.bars.size == 2 && drums.isNotEmpty())
        require(sticking == null || sticking.length == pattern.stepsPerBar &&
            sticking.all { it == 'R' || it == 'L' } &&
            pattern.bars.flatten().all { it == setOf(Drum.SNARE) })
    }

    fun showsFillLabels(bar: Int): Boolean = notation == ExerciseNotation.FILL && bar == 1

    fun showsRest(bar: Int, step: Int): Boolean =
        pattern.restAt(bar, step)?.durationTicks == ScoreValue.EIGHTH.ticks

    fun showsQuarterRest(bar: Int, step: Int): Boolean =
        pattern.restAt(bar, step)?.durationTicks == ScoreValue.QUARTER.ticks

    fun isGhostSnare(bar: Int, step: Int): Boolean =
        pattern.notesAt(bar, step).any { it.drum == Drum.SNARE && it.ghost }

    fun isSixteenth(bar: Int, step: Int, drum: Drum): Boolean =
        pattern.notesAt(bar, step).any { it.drum == drum && it.durationTicks == ScoreValue.SIXTEENTH.ticks }

    fun isEighth(bar: Int, step: Int, drum: Drum): Boolean =
        pattern.notesAt(bar, step).any {
            it.drum == drum && (it.durationTicks == ScoreValue.EIGHTH.ticks ||
                it.durationTicks == ScoreValue.TRIPLET_EIGHTH.ticks)
        }
}

private fun builtInExercise(
    id: String,
    category: ExerciseCategory,
    arrangement: PracticePattern,
    objective: String,
    startBpm: Int,
    notation: ExerciseNotation = ExerciseNotation.GROOVE,
    sticking: String? = null,
    difficulty: ExerciseDifficulty = ExerciseDifficulty.BEGINNER,
    ghostSnareSteps: List<Set<Int>> = emptyList(),
): PracticeExercise {
    require(ghostSnareSteps.isEmpty() || ghostSnareSteps.size == arrangement.bars.size &&
        ghostSnareSteps.withIndex().all { (bar, steps) ->
            steps.all { it in arrangement.bars[bar].indices && Drum.SNARE in arrangement.bars[bar][it] }
        })
    val ticksPerStep = SCORE_PPQ / arrangement.stepsPerBeat
    val bars = arrangement.bars.mapIndexed { index, cells ->
        val start = index.toLong() * SCORE_BAR_TICKS
        val notes = mutableListOf<ScoreNote>()
        val rests = mutableListOf<ScoreRest>()
        cells.forEachIndexed { step, drums ->
            val tick = start + step * ticksPerStep
            if (notation == ExerciseNotation.FILL && index == 1 && step >= 4 && drums.isEmpty()) {
                rests += ScoreRest(tick, ScoreValue.EIGHTH.ticks)
            }
            if (notation == ExerciseNotation.SIXTEENTH_FILL && index == 0 && step == 2 * arrangement.stepsPerBeat) {
                rests += ScoreRest(tick, ScoreValue.QUARTER.ticks)
            }
            for (drum in drums) {
                val ghost = drum == Drum.SNARE && ghostSnareSteps.getOrNull(index)?.contains(step) == true
                val value = builtInNoteValue(notation, index, step, drum, ghost)
                notes += ScoreNote("$id/$index/$step/${drum.name.lowercase()}", tick, value.ticks, drum, ghost)
            }
        }
        ScoreBar(index, start, SCORE_BAR_TICKS, notes, rests)
    }
    return PracticeExercise(
        TickScore.create(id, arrangement.title, arrangement.stepsPerBeat, bars),
        category, objective, startBpm, notation, sticking, difficulty,
    )
}

private fun builtInNoteValue(
    notation: ExerciseNotation,
    bar: Int,
    step: Int,
    drum: Drum,
    ghost: Boolean,
): ScoreValue = when {
    notation == ExerciseNotation.SIXTEENTH_FILL && bar == 0 -> ScoreValue.SIXTEENTH
    notation == ExerciseNotation.SIXTEENTH_GROOVE && drum == Drum.CLOSED_HI_HAT -> ScoreValue.SIXTEENTH
    notation == ExerciseNotation.SHUFFLE_GROOVE && (drum == Drum.CLOSED_HI_HAT || drum == Drum.KICK && step == 10) ->
        ScoreValue.TRIPLET_EIGHTH
    drum == Drum.CLOSED_HI_HAT && notation != ExerciseNotation.HI_HAT_QUARTERS -> ScoreValue.EIGHTH
    notation == ExerciseNotation.KICK_EIGHTHS && drum == Drum.KICK ||
        notation == ExerciseNotation.SNARE_EIGHTHS ||
        notation == ExerciseNotation.FILL && bar == 1 && step >= 4 ||
        notation == ExerciseNotation.FILL_TO_GROOVE && bar == 0 ||
        notation == ExerciseNotation.GHOST_GROOVE && (ghost || drum == Drum.KICK && step == 14) -> ScoreValue.EIGHTH
    else -> ScoreValue.QUARTER
}

val defaultExercise = builtInExercise(
    "basic-eight-beat",
    ExerciseCategory.GROOVES,
    PracticePattern("기본 8비트", listOf(basicBeat, basicBeat)),
    "닫힌 하이햇 8분음표에 킥 1·3박과 스네어 2·4박을 맞춥니다.",
    startBpm = 60,
)

private val kickAndBar = basicBeat.mapIndexed { step, drums ->
    if (step == 3) drums + Drum.KICK else drums
}
private val hiHatQuarterBar = basicBeat.mapIndexed { step, drums ->
    if (step % 2 == 0) drums else emptySet()
}
private val snareEighths = List(STEPS_PER_BAR) { setOf(Drum.SNARE) }

private fun fillPattern(name: String, ending: List<Set<Drum>>): PracticePattern {
    val groove = basicBeat
    return PracticePattern(name, listOf(groove, groove.take(4) + ending))
}

private fun drumBar(stepCount: Int, vararg voices: Pair<Drum, Iterable<Int>>): List<Set<Drum>> =
    List(stepCount) { step -> voices.filter { step in it.second }.mapTo(mutableSetOf()) { it.first } }

private val syncopationBar = drumBar(
    16, Drum.CLOSED_HI_HAT to 0..15, Drum.SNARE to listOf(4, 12), Drum.KICK to listOf(0, 6, 11),
)
private val ghostSnareSteps = setOf(2, 10)
private fun ghostGrooveBar(kicks: List<Int>) = drumBar(
    16, Drum.CLOSED_HI_HAT to (0..14 step 2), Drum.SNARE to (ghostSnareSteps + setOf(4, 12)), Drum.KICK to kicks,
)
private fun shuffleBar(kicks: List<Int>) = drumBar(
    12, Drum.CLOSED_HI_HAT to listOf(0, 2, 3, 5, 6, 8, 9, 11), Drum.SNARE to listOf(6), Drum.KICK to kicks,
)
private val restFillBar = drumBar(
    16, Drum.SNARE to (0..7).toList().plus(14), Drum.TOM_1 to listOf(12),
    Drum.TOM_2 to listOf(13), Drum.FLOOR_TOM to listOf(15),
)
private val grooveAfterRest = basicBeat.flatMap { listOf(it, emptySet()) }
private val snareTomTravelBar = drumBar(
    8, Drum.SNARE to listOf(0, 1, 2, 3, 6), Drum.TOM_1 to listOf(4),
    Drum.TOM_2 to listOf(5), Drum.FLOOR_TOM to listOf(7),
)
private val fillBeforeCrash = drumBar(
    8, Drum.SNARE to listOf(0, 1, 4), Drum.TOM_1 to listOf(2, 5),
    Drum.TOM_2 to listOf(3, 6), Drum.FLOOR_TOM to listOf(7),
)
private val grooveAfterCrash = listOf(setOf(Drum.CRASH, Drum.KICK)) + basicBeat.drop(1)

val practiceLibrary: List<PracticeExercise> = listOf(
    defaultExercise,
    builtInExercise(
        "sixteenth-syncopation",
        ExerciseCategory.GROOVES,
        PracticePattern("16분 싱코페이션", listOf(syncopationBar, syncopationBar), stepsPerBeat = 4),
        "하이햇 16분음표를 유지하고 킥을 1, 2&, 3a에 맞춥니다.",
        startBpm = 84,
        notation = ExerciseNotation.SIXTEENTH_GROOVE,
        difficulty = ExerciseDifficulty.INTERMEDIATE,
    ),
    builtInExercise(
        "ghost-note-groove",
        ExerciseCategory.GROOVES,
        PracticePattern("고스트 노트 그루브", listOf(ghostGrooveBar(listOf(0, 8)),
            ghostGrooveBar(listOf(0, 6, 8, 14))), stepsPerBeat = 4),
        "괄호 속 스네어는 가볍게, 2·4박 스네어는 선명하게 칩니다.",
        startBpm = 76,
        notation = ExerciseNotation.GHOST_GROOVE,
        difficulty = ExerciseDifficulty.UPPER_INTERMEDIATE,
        ghostSnareSteps = listOf(ghostSnareSteps, ghostSnareSteps),
    ),
    builtInExercise(
        "half-time-shuffle",
        ExerciseCategory.GROOVES,
        PracticePattern("하프타임 셔플", listOf(shuffleBar(listOf(0, 4, 8)),
            shuffleBar(listOf(0, 2, 7, 10))), stepsPerBeat = 3),
        "셋잇단 하이햇과 3박 스네어를 유지하며 사이에 킥을 넣습니다.",
        startBpm = 72,
        notation = ExerciseNotation.SHUFFLE_GROOVE,
        difficulty = ExerciseDifficulty.UPPER_INTERMEDIATE,
    ),
    builtInExercise(
        "kick-on-the-and",
        ExerciseCategory.GROOVES,
        PracticePattern("킥 앤드", listOf(kickAndBar, kickAndBar)),
        "2박의 앤드에 킥을 한 번 더 넣고 하이햇을 고르게 유지합니다.",
        startBpm = 55,
        notation = ExerciseNotation.KICK_EIGHTHS,
    ),
    builtInExercise(
        "hi-hat-quarter-notes",
        ExerciseCategory.GROOVES,
        PracticePattern("하이햇 4분", listOf(hiHatQuarterBar, hiHatQuarterBar)),
        "정박마다 닫힌 하이햇을 치며 킥과 스네어의 기본 위치를 익힙니다.",
        startBpm = 55,
        notation = ExerciseNotation.HI_HAT_QUARTERS,
    ),
    builtInExercise(
        "snare-single-strokes",
        ExerciseCategory.SNARE,
        PracticePattern("스네어 싱글 스트로크 · 8분 연습", listOf(snareEighths, snareEighths)),
        "오른손과 왼손을 번갈아 사용해 스트로크 간격을 고르게 맞춥니다.",
        startBpm = 50,
        notation = ExerciseNotation.SNARE_EIGHTHS,
        sticking = "RLRLRLRL",
    ),
    builtInExercise(
        "single-paradiddle",
        ExerciseCategory.SNARE,
        PracticePattern("싱글 파라디들 · 8분 연습", listOf(snareEighths, snareEighths)),
        "RLRR LRLL 순서로 두 번 이어 치는 손을 번갈아 봅니다.",
        startBpm = 50,
        notation = ExerciseNotation.SNARE_EIGHTHS,
        sticking = "RLRRLRLL",
    ),
    builtInExercise(
        "sixteenth-rest-fill",
        ExerciseCategory.FILLS,
        PracticePattern("쉼표가 있는 필인", listOf(restFillBar, grooveAfterRest), stepsPerBeat = 4),
        "3박을 통째로 쉬고 4박에 탐과 스네어를 옮겨 치며 그루브로 돌아갑니다.",
        startBpm = 80,
        notation = ExerciseNotation.SIXTEENTH_FILL,
        difficulty = ExerciseDifficulty.INTERMEDIATE,
    ),
    builtInExercise(
        "snare-tom-travel",
        ExerciseCategory.FILLS,
        PracticePattern("스네어 → 탐 이동", listOf(snareTomTravelBar, snareTomTravelBar)),
        "8분음표를 고르게 유지하며 스네어와 세 탐 사이를 이동합니다.",
        startBpm = 88,
        notation = ExerciseNotation.SNARE_EIGHTHS,
        difficulty = ExerciseDifficulty.INTERMEDIATE,
    ),
    builtInExercise(
        "fill-to-groove",
        ExerciseCategory.FILLS,
        PracticePattern("필인에서 그루브로", listOf(fillBeforeCrash, grooveAfterCrash)),
        "첫 마디 필인 뒤 둘째 마디 첫 박에 크래시와 킥을 함께 칩니다.",
        startBpm = 92,
        notation = ExerciseNotation.FILL_TO_GROOVE,
        difficulty = ExerciseDifficulty.UPPER_INTERMEDIATE,
    ),
    builtInExercise(
        "snare-to-high-tom",
        ExerciseCategory.FILLS,
        fillPattern("스네어에서 높은 탐", listOf(setOf(Drum.SNARE), setOf(Drum.SNARE), setOf(Drum.TOM_1), setOf(Drum.TOM_1))),
        "2마디 후반의 스네어 두 타격을 이어 높은 탐으로 옮깁니다.",
        startBpm = 55,
        notation = ExerciseNotation.FILL,
    ),
    builtInExercise(
        "snare-to-floor-tom",
        ExerciseCategory.FILLS,
        fillPattern("스네어에서 낮은 탐까지", listOf(setOf(Drum.SNARE), setOf(Drum.TOM_1), setOf(Drum.TOM_2), setOf(Drum.FLOOR_TOM))),
        "2마디 3박부터 스네어와 세 탐을 차례로 치고 첫 박으로 돌아옵니다.",
        startBpm = 50,
        notation = ExerciseNotation.FILL,
    ),
    builtInExercise(
        "fill-with-rests",
        ExerciseCategory.FILLS,
        fillPattern("사이에 쉬는 탐 필인", listOf(setOf(Drum.SNARE), emptySet(), setOf(Drum.TOM_1), emptySet())),
        "2마디 3·4박의 앤드에서 쉬며 다음 마디의 첫 킥을 준비합니다.",
        startBpm = 50,
        notation = ExerciseNotation.FILL,
    ),
)

internal fun Drum.staffOffset(): Float? = when (this) {
    Drum.CRASH -> -0.9f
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
