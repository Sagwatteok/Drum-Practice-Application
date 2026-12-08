package io.github.sagwatteok.drumpractice.core.timing

import io.github.sagwatteok.drumpractice.core.midi.Drum

const val PRACTICE_SAMPLE_RATE = 48_000
const val STEPS_PER_BEAT = 2
private const val BEATS_PER_BAR = 4
const val STEPS_PER_BAR = BEATS_PER_BAR * STEPS_PER_BEAT
private const val NANOS_PER_SECOND = 1_000_000_000.0

data class PracticePattern(
    val title: String,
    val bars: List<List<Set<Drum>>>,
    val stepsPerBeat: Int = STEPS_PER_BEAT,
) {
    val stepsPerBar: Int get() = BEATS_PER_BAR * stepsPerBeat

    init {
        require(stepsPerBeat in 2..4)
        require(bars.isNotEmpty() && bars.all { it.size == stepsPerBar })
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
        val bar = position.bar ?: return emptySet()
        return pattern.bars[bar][position.stepInBar]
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
