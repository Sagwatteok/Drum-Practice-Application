package io.github.sagwatteok.drumpractice.core.scoring

import io.github.sagwatteok.drumpractice.core.midi.Drum
import io.github.sagwatteok.drumpractice.core.timing.PRACTICE_SAMPLE_RATE
import io.github.sagwatteok.drumpractice.core.timing.PracticePlan
import kotlin.math.abs

private const val FRAMES_PER_MILLISECOND = PRACTICE_SAMPLE_RATE / 1_000
private const val WINDOW_FRAMES = 120L * FRAMES_PER_MILLISECOND
private const val PERFECT_FRAMES = 25L * FRAMES_PER_MILLISECOND
private const val DELIVERY_GRACE_FRAMES = 40L * FRAMES_PER_MILLISECOND

enum class HitSource(val label: String) { USB("USB"), MOCK("Mock") }
enum class Judgment(val label: String) {
    PERFECT("Perfect"), GREAT("Great"), GOOD("Good"), BAD("Bad"),
    MISS("Miss"), WRONG_DRUM("다른 드럼"), EXTRA("추가 타격"),
}
data class JudgedHit(
    val judgment: Judgment,
    val drum: Drum?,
    val offsetMs: Double? = null,
    val noteId: String? = null,
)
data class PracticeScore(val counts: Map<Judgment, Int> = emptyMap(), val last: JudgedHit? = null) {
    val points: Int get() = count(Judgment.PERFECT) * 100 + count(Judgment.GREAT) * 75 +
        count(Judgment.GOOD) * 50 + count(Judgment.BAD) * 25

    fun count(judgment: Judgment) = counts.getOrDefault(judgment, 0)
}

class PracticeScorer(private val plan: PracticePlan) {
    private data class Target(val step: Long, val drum: Drum, val noteId: String? = null)
    private class Ledger {
        var nextStep: Long? = null
        var acceptsFrom = 0L
        val matched = mutableMapOf<Target, Long>()
        var score = PracticeScore()
    }

    private val ledgers = HitSource.entries.associateWith { Ledger() }
    private val firstPlayingFrame = plan.frameAtStep(plan.firstPlayingStep)

    private fun targetsAt(step: Long): List<Target> =
        if (plan.pattern.score == null) plan.expectedAt(step).map { Target(step, it) }
        else plan.scoreNotesAt(step).map { Target(step, it.drum, it.id) }

    fun scores(): Map<HitSource, PracticeScore> = ledgers.mapValues { it.value.score }

    fun arm(source: HitSource, frame: Long) {
        val ledger = ledgers.getValue(source)
        if (ledger.nextStep == null) {
            ledger.nextStep = plan.stepAtFrame(frame - WINDOW_FRAMES).coerceAtLeast(plan.firstPlayingStep)
            ledger.acceptsFrom = firstPlayingFrame
        }
    }

    fun resume(source: HitSource, frame: Long) {
        val step = plan.stepAtFrame(frame)
        val first = if (plan.frameAtStep(step) < frame) step + 1 else step
        ledgers.getValue(source).apply {
            nextStep = maxOf(first, plan.firstPlayingStep)
            acceptsFrom = maxOf(frame, firstPlayingFrame)
        }
    }

    fun disarm(source: HitSource) {
        ledgers.getValue(source).apply {
            nextStep = null
            matched.clear()
        }
    }

    fun hit(source: HitSource, drum: Drum?, frame: Long): JudgedHit? {
        if (frame < firstPlayingFrame ||
            plan.endFrame?.let { frame >= it } == true) return null

        arm(source, frame)
        val ledger = ledgers.getValue(source)
        val nextStep = checkNotNull(ledger.nextStep)
        if (frame < ledger.acceptsFrom) return null
        val first = maxOf(plan.stepAtFrame(frame - WINDOW_FRAMES), nextStep)
        val last = plan.stepAtFrame(frame + WINDOW_FRAMES)
        val nearby = (first..last).filter { abs(frame - plan.frameAtStep(it)) <= WINDOW_FRAMES }
        val targets = nearby.flatMap(::targetsAt)
        val matchingTargets = targets.filter { it.drum == drum }
        if (matchingTargets.any { ledger.matched[it] == frame }) {
            return record(ledger, JudgedHit(Judgment.EXTRA, drum))
        }
        val eligible = matchingTargets.filterNot { it in ledger.matched }
        // At most one target can be Perfect at supported tempos. On finer grids, overlapping
        // windows cover more subdivisions, so favor the closest target after Perfect.
        val target = eligible.firstOrNull { abs(frame - plan.frameAtStep(it.step)) <= PERFECT_FRAMES }
            ?: eligible.takeIf { plan.pattern.stepsPerBeat > 2 }
                ?.minByOrNull { abs(frame - plan.frameAtStep(it.step)) }
            ?: eligible.firstOrNull()
        if (target != null) {
            val offset = frame - plan.frameAtStep(target.step)
            ledger.matched[target] = frame
            val magnitude = abs(offset)
            val judgment = when {
                magnitude <= PERFECT_FRAMES -> Judgment.PERFECT
                magnitude <= 50 * FRAMES_PER_MILLISECOND -> Judgment.GREAT
                magnitude <= 80 * FRAMES_PER_MILLISECOND -> Judgment.GOOD
                else -> Judgment.BAD
            }
            return record(ledger, JudgedHit(judgment, target.drum, offset.toDouble() / FRAMES_PER_MILLISECOND, target.noteId))
        }
        val hasUnplayed = targets.any { it !in ledger.matched }
        val judgment = if (matchingTargets.isEmpty() && hasUnplayed) Judgment.WRONG_DRUM else Judgment.EXTRA
        return record(ledger, JudgedHit(judgment, drum))
    }

    fun advance(playedFrame: Long, finished: Boolean = false) {
        val settledTime = if (finished) playedFrame else playedFrame - DELIVERY_GRACE_FRAMES
        for (ledger in ledgers.values) {
            var step = ledger.nextStep ?: continue
            while (plan.endStep?.let { step >= it } != true) {
                val frame = plan.frameAtStep(step)
                val deadline = if (finished) frame else frame + WINDOW_FRAMES
                if (deadline >= settledTime) break
                for (target in targetsAt(step)) {
                    if (ledger.matched.remove(target) == null) {
                        record(ledger, JudgedHit(Judgment.MISS, target.drum, noteId = target.noteId))
                    }
                }
                step++
            }
            ledger.nextStep = step
        }
    }

    private fun record(ledger: Ledger, hit: JudgedHit): JudgedHit {
        val counts = ledger.score.counts + (hit.judgment to (ledger.score.count(hit.judgment) + 1))
        ledger.score = PracticeScore(counts, hit)
        return hit
    }
}
