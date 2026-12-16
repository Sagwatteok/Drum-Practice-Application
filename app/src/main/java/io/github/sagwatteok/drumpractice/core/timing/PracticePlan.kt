package io.github.sagwatteok.drumpractice.core.timing

import io.github.sagwatteok.drumpractice.core.midi.Drum
import io.github.sagwatteok.drumpractice.core.notation.ScoreNote
import io.github.sagwatteok.drumpractice.core.notation.ScoreRest
import io.github.sagwatteok.drumpractice.core.notation.TickScore
import java.util.Collections

const val PRACTICE_SAMPLE_RATE = 48_000
const val STEPS_PER_BEAT = 2
private const val BEATS_PER_BAR = 4
const val STEPS_PER_BAR = BEATS_PER_BAR * STEPS_PER_BEAT
private const val NANOS_PER_SECOND = 1_000_000_000.0

class PracticePattern private constructor(
    val title: String,
    val bars: List<List<Set<Drum>>>,
    val stepsPerBeat: Int,
    val score: TickScore?,
    private val notesByStep: List<Map<Int, List<ScoreNote>>>,
    private val restsByStep: List<Map<Int, ScoreRest>>,
) {
    constructor(title: String, bars: List<List<Set<Drum>>>, stepsPerBeat: Int = STEPS_PER_BEAT) :
        this(title, freezeBars(bars), stepsPerBeat, null, emptyList(), emptyList())

    val stepsPerBar: Int get() = BEATS_PER_BAR * stepsPerBeat

    init {
        require(stepsPerBeat in 2..4)
        require(bars.isNotEmpty() && bars.all { it.size == stepsPerBar })
    }

    fun notesAt(bar: Int, step: Int): List<ScoreNote> = notesByStep.getOrNull(bar)?.get(step).orEmpty()

    fun restAt(bar: Int, step: Int): ScoreRest? = restsByStep.getOrNull(bar)?.get(step)

    fun isRestingAt(bar: Int, step: Int): Boolean {
        val ticksPerStep = score?.ticksPerStep ?: return false
        return restsByStep[bar].any { (start, rest) -> step in start until start + rest.durationTicks / ticksPerStep }
    }

    companion object {
        fun fromScore(score: TickScore): PracticePattern {
            val notes = score.bars.map { bar ->
                bar.notes.groupBy { score.stepInBar(bar.index, it.tick) }
                    .mapValues { Collections.unmodifiableList(it.value) }
            }
            val rests = score.bars.map { bar ->
                bar.rests.associateBy { score.stepInBar(bar.index, it.tick) }
            }
            val bars = notes.map { bar ->
                List(score.stepsPerBar) { step -> bar[step].orEmpty().mapTo(linkedSetOf()) { it.drum } }
            }
            return PracticePattern(score.title, freezeBars(bars), score.stepsPerBeat, score, notes, rests)
        }

        private fun freezeBars(bars: List<List<Set<Drum>>>): List<List<Set<Drum>>> =
            Collections.unmodifiableList(bars.map { bar ->
                Collections.unmodifiableList(bar.map { Collections.unmodifiableSet(LinkedHashSet(it)) })
            })
    }
}

data class PracticePlan(
    val bpm: Int,
    val pattern: PracticePattern,
    val bars: IntRange = pattern.bars.indices,
    val firstBar: Int = bars.first,
    val repeat: Boolean = true,
) {
    init {
        require(bpm in 40..240)
        require(!bars.isEmpty() && bars.first >= 0 && bars.last in pattern.bars.indices)
        require(firstBar in bars)
    }

    private val stepsPerMinute = bpm.toLong() * pattern.stepsPerBeat
    private val framesPerMinute = PRACTICE_SAMPLE_RATE * 60L

    val firstPlayingStep = pattern.stepsPerBar.toLong()
    val endStep: Long? = if (repeat) null else firstPlayingStep + (bars.last - firstBar + 1L) * pattern.stepsPerBar
    val endFrame: Long? get() = endStep?.let(::frameAtStep)

    fun frameAtStep(step: Long): Long = Math.floorDiv(step * framesPerMinute, stepsPerMinute)

    fun stepAtFrame(frame: Long): Long =
        Math.floorDiv((frame + 1) * stepsPerMinute - 1, framesPerMinute)

    fun positionAtStep(step: Long): PracticePosition? {
        if (step < 0 || endStep?.let { step >= it } == true) return null
        val stepInBar = (step % pattern.stepsPerBar).toInt()
        if (step < firstPlayingStep) return PracticePosition(null, stepInBar, pattern.stepsPerBeat)
        val elapsedBars = (step - firstPlayingStep) / pattern.stepsPerBar
        val barsBeforeWrap = bars.last - firstBar + 1
        val bar = if (elapsedBars < barsBeforeWrap) firstBar + elapsedBars.toInt()
        else bars.first + ((elapsedBars - barsBeforeWrap) % (bars.last - bars.first + 1)).toInt()
        return PracticePosition(bar, stepInBar, pattern.stepsPerBeat)
    }

    fun expectedAt(step: Long): Set<Drum> {
        val position = positionAtStep(step) ?: return emptySet()
        return expectedAt(position)
    }

    fun expectedAt(position: PracticePosition): Set<Drum> =
        position.bar?.let { pattern.bars[it][position.stepInBar] }.orEmpty()

    fun scoreNotesAt(step: Long): List<ScoreNote> {
        val position = positionAtStep(step) ?: return emptyList()
        val bar = position.bar ?: return emptyList()
        return pattern.notesAt(bar, position.stepInBar)
    }
}

data class PracticePosition(val bar: Int?, val stepInBar: Int, val stepsPerBeat: Int = STEPS_PER_BEAT) {
    val beat: Int get() = stepInBar / stepsPerBeat + 1
    val subdivision: String? get() = when (stepsPerBeat) {
        3 -> when (stepInBar % stepsPerBeat) {
            1 -> "trip"
            2 -> "let"
            else -> null
        }
        4 -> when (stepInBar % stepsPerBeat) {
            1 -> "e"
            2 -> "&"
            3 -> "a"
            else -> null
        }
        else -> "&".takeIf { stepInBar % stepsPerBeat == 1 }
    }
}

enum class ClockSource(val label: String) {
    AUDIO_TIMESTAMP("AudioTrack 타임스탬프"),
    PLAYBACK_HEAD("AudioTrack 재생 헤드"),
}

/** Audio frame and timestamp refer to the same sample on the monotonic timebase. */
data class AudioFrameAnchor(
    val frame: Long,
    val timestampNanos: Long,
    val writtenThrough: Long,
    val source: ClockSource,
) {
    fun frameAt(eventNanos: Long): Long {
        val offset = (eventNanos - timestampNanos) * (PRACTICE_SAMPLE_RATE / NANOS_PER_SECOND)
        return (frame + kotlin.math.floor(offset).toLong()).coerceAtMost(writtenThrough)
    }

    fun nanoTimeAt(targetFrame: Long): Long =
        timestampNanos + kotlin.math.ceil((targetFrame - frame) * (NANOS_PER_SECOND / PRACTICE_SAMPLE_RATE)).toLong()
}
