package io.github.sagwatteok.drumpractice.core.practice

import io.github.sagwatteok.drumpractice.core.midi.Drum
import io.github.sagwatteok.drumpractice.core.notation.InvalidScore
import io.github.sagwatteok.drumpractice.core.notation.SCORE_BAR_TICKS
import io.github.sagwatteok.drumpractice.core.notation.ScoreBar
import io.github.sagwatteok.drumpractice.core.notation.ScoreIssueCode
import io.github.sagwatteok.drumpractice.core.notation.ScoreNote
import io.github.sagwatteok.drumpractice.core.notation.ScoreRest
import io.github.sagwatteok.drumpractice.core.notation.TickScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TickScoreTest {
    @Test fun simultaneousNotesKeepTheirIdsAndTheValidatedScoreOwnsItsData() {
        val notes = mutableListOf(ScoreNote("kick", 0, 480, Drum.KICK), ScoreNote("hat", 0, 240, Drum.CLOSED_HI_HAT))
        val bars = mutableListOf(ScoreBar(0, 0, SCORE_BAR_TICKS, notes))
        val score = TickScore.create("groove", "Groove", 2, bars)
        notes.clear()
        bars.clear()

        assertEquals(listOf("kick", "hat"), score.bars.single().notes.map { it.id })
        assertEquals(0, score.stepInBar(0, score.bars.single().notes.last().tick))
    }

    @Test fun rejectsInvalidDataWithBarTickAndNoteId() {
        val first = ScoreBar(0, 0, SCORE_BAR_TICKS, listOf(ScoreNote("same", 0, 240, Drum.SNARE)))
        val second = ScoreBar(1, 1900, SCORE_BAR_TICKS, listOf(
            ScoreNote("same", 1920, 240, Drum.SNARE),
            ScoreNote("overlap", 1920, 240, Drum.SNARE),
            ScoreNote("off-grid", 1921, 200, Drum.RIDE, ghost = true),
            ScoreNote("crosses-bar", 3600, 480, Drum.KICK),
        ), rests = listOf(ScoreRest(1920, 480)))
        val issues = assertThrows(InvalidScore::class.java) {
            TickScore.create("invalid", "Invalid", 2, listOf(first, second))
        }.issues
        assertEquals(setOf(ScoreIssueCode.BAR_BOUNDARY, ScoreIssueCode.DUPLICATE_NOTE_ID,
            ScoreIssueCode.DUPLICATE_TARGET, ScoreIssueCode.EVENT_TICK, ScoreIssueCode.NOTE_LENGTH,
            ScoreIssueCode.INSTRUMENT, ScoreIssueCode.GHOST_INSTRUMENT, ScoreIssueCode.REST_OVERLAP),
            issues.map { it.code }.toSet())
        assertTrue(issues.any { it.bar == 1 && it.tick == 1921L && it.noteId == "off-grid" })
    }
}
