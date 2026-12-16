package io.github.sagwatteok.drumpractice.core.notation

import io.github.sagwatteok.drumpractice.core.midi.Drum
import java.util.Collections

const val SCORE_PPQ = 480
const val SCORE_BAR_TICKS = 4 * SCORE_PPQ

enum class ScoreValue(val ticks: Int) { QUARTER(480), EIGHTH(240), TRIPLET_EIGHTH(160), SIXTEENTH(120) }

data class ScoreNote(
    val id: String,
    val tick: Long,
    val durationTicks: Int,
    val drum: Drum,
    val ghost: Boolean = false,
)

data class ScoreRest(val tick: Long, val durationTicks: Int)

data class ScoreBar(
    val index: Int,
    val startTick: Long,
    val lengthTicks: Int,
    val notes: List<ScoreNote>,
    val rests: List<ScoreRest> = emptyList(),
)

enum class ScoreIssueCode {
    SCORE_ID, TITLE, GRID, EMPTY_SCORE, BAR_BOUNDARY, NOTE_ID, DUPLICATE_NOTE_ID,
    EVENT_TICK, NOTE_LENGTH, REST_LENGTH, INSTRUMENT, GHOST_INSTRUMENT, DUPLICATE_TARGET, REST_OVERLAP,
}

data class ScoreIssue(
    val code: ScoreIssueCode,
    val bar: Int? = null,
    val tick: Long? = null,
    val noteId: String? = null,
)

class InvalidScore(val issues: List<ScoreIssue>) : IllegalArgumentException(issues.joinToString())

/** Validated 480 PPQ, 4/4 score with a single practice grid. BPM belongs to the practice plan. */
class TickScore private constructor(
    val id: String,
    val title: String,
    val stepsPerBeat: Int,
    val bars: List<ScoreBar>,
) {
    val ticksPerStep: Int = SCORE_PPQ / stepsPerBeat
    val stepsPerBar: Int = 4 * stepsPerBeat

    fun stepInBar(bar: Int, tick: Long): Int = ((tick - bars[bar].startTick) / ticksPerStep).toInt()

    companion object {
        val supportedDrums: Set<Drum> = Collections.unmodifiableSet(setOf(
            Drum.KICK, Drum.SNARE, Drum.CLOSED_HI_HAT, Drum.TOM_1, Drum.TOM_2, Drum.FLOOR_TOM, Drum.CRASH,
        ))

        fun create(id: String, title: String, stepsPerBeat: Int, bars: List<ScoreBar>): TickScore {
            val snapshot = bars.map { it.copy(notes = immutable(it.notes), rests = immutable(it.rests)) }
            val issues = buildList {
                if (id.isBlank()) add(ScoreIssue(ScoreIssueCode.SCORE_ID))
                if (title.isBlank()) add(ScoreIssue(ScoreIssueCode.TITLE))
                if (stepsPerBeat !in 2..4) add(ScoreIssue(ScoreIssueCode.GRID))
                if (snapshot.isEmpty()) add(ScoreIssue(ScoreIssueCode.EMPTY_SCORE))
                val ids = mutableSetOf<String>()
                for ((index, bar) in snapshot.withIndex()) {
                    val start = index.toLong() * SCORE_BAR_TICKS
                    val end = start + SCORE_BAR_TICKS
                    if (bar.index != index || bar.startTick != start || bar.lengthTicks != SCORE_BAR_TICKS) {
                        add(ScoreIssue(ScoreIssueCode.BAR_BOUNDARY, index, bar.startTick))
                    }
                    if (stepsPerBeat in 2..4) validateEvents(index, start, end, SCORE_PPQ / stepsPerBeat, bar, ids)
                }
            }
            if (issues.isNotEmpty()) throw InvalidScore(issues)
            return TickScore(id, title, stepsPerBeat, immutable(snapshot))
        }
    }
}

private fun <T> immutable(values: List<T>): List<T> = Collections.unmodifiableList(ArrayList(values))

private fun MutableList<ScoreIssue>.validateEvents(
    index: Int,
    start: Long,
    end: Long,
    gridTicks: Int,
    bar: ScoreBar,
    ids: MutableSet<String>,
) {
    fun onGrid(tick: Long) = tick in start until end && (tick - start) % gridTicks == 0L
    val targets = mutableSetOf<Pair<Long, Drum>>()
    for (note in bar.notes) {
        fun issue(code: ScoreIssueCode) = add(ScoreIssue(code, index, note.tick, note.id))
        if (note.id.isBlank()) issue(ScoreIssueCode.NOTE_ID)
        else if (!ids.add(note.id)) issue(ScoreIssueCode.DUPLICATE_NOTE_ID)
        if (!onGrid(note.tick)) issue(ScoreIssueCode.EVENT_TICK)
        if (ScoreValue.entries.none { it.ticks == note.durationTicks } ||
            note.durationTicks % gridTicks != 0 || (onGrid(note.tick) && note.durationTicks > end - note.tick)
        ) issue(ScoreIssueCode.NOTE_LENGTH)
        if (note.drum !in TickScore.supportedDrums) issue(ScoreIssueCode.INSTRUMENT)
        if (note.ghost && note.drum != Drum.SNARE) issue(ScoreIssueCode.GHOST_INSTRUMENT)
        if (!targets.add(note.tick to note.drum)) issue(ScoreIssueCode.DUPLICATE_TARGET)
    }
    var lastRestEnd = start
    for (rest in bar.rests.sortedBy { it.tick }) {
        val validTick = onGrid(rest.tick)
        if (!validTick) add(ScoreIssue(ScoreIssueCode.EVENT_TICK, index, rest.tick))
        if (rest.durationTicks !in listOf(ScoreValue.EIGHTH.ticks, ScoreValue.QUARTER.ticks) ||
            rest.durationTicks % gridTicks != 0 || (validTick && rest.durationTicks > end - rest.tick)
        ) {
            add(ScoreIssue(ScoreIssueCode.REST_LENGTH, index, rest.tick))
        } else if (validTick) {
            val restEnd = rest.tick + rest.durationTicks
            if (rest.tick < lastRestEnd || bar.notes.any {
                it.tick in start until restEnd && it.durationTicks > rest.tick - it.tick
            }) {
                add(ScoreIssue(ScoreIssueCode.REST_OVERLAP, index, rest.tick))
            }
            lastRestEnd = maxOf(lastRestEnd, restEnd)
        }
    }
}
