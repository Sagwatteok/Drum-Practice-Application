package io.github.sagwatteok.drumpractice.core.practice

import io.github.sagwatteok.drumpractice.core.midi.Drum
import io.github.sagwatteok.drumpractice.core.notation.SCORE_BAR_TICKS
import io.github.sagwatteok.drumpractice.core.notation.SCORE_PPQ
import io.github.sagwatteok.drumpractice.core.notation.ScoreValue
import io.github.sagwatteok.drumpractice.core.scoring.HitSource
import io.github.sagwatteok.drumpractice.core.scoring.Judgment
import io.github.sagwatteok.drumpractice.core.scoring.PracticeScorer
import io.github.sagwatteok.drumpractice.core.timing.PRACTICE_SAMPLE_RATE
import io.github.sagwatteok.drumpractice.core.timing.PracticePlan
import io.github.sagwatteok.drumpractice.feature.practice.ExerciseCategory
import io.github.sagwatteok.drumpractice.feature.practice.ExerciseDifficulty
import io.github.sagwatteok.drumpractice.feature.practice.defaultExercise
import io.github.sagwatteok.drumpractice.feature.practice.introLesson
import io.github.sagwatteok.drumpractice.feature.practice.practiceLibrary
import io.github.sagwatteok.drumpractice.feature.practice.staffOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PracticeLibraryTest {
    @Test fun entriesHaveUniqueIdsAndKeepTheExistingFirstLesson() {
        assertEquals(defaultExercise, practiceLibrary.first())
        assertEquals(introLesson, defaultExercise.pattern)
        assertEquals(60, defaultExercise.startBpm)
        assertEquals(practiceLibrary.size, practiceLibrary.map { it.id }.toSet().size)
        assertTrue(ExerciseCategory.entries.all { category -> practiceLibrary.count { it.category == category } >= 2 })
        assertEquals(setOf(Drum.CLOSED_HI_HAT, Drum.KICK), exercise("kick-on-the-and").pattern.bars[0][3])
    }

    @Test fun stickingGuidesAreDistinctWhileEveryTargetRemainsAnEighthNoteSnare() {
        val single = exercise("snare-single-strokes")
        val paradiddle = exercise("single-paradiddle")
        assertEquals("RLRLRLRL", single.sticking)
        assertEquals("RLRRLRLL", paradiddle.sticking)
        listOf(single, paradiddle).forEach { drill ->
            assertEquals(listOf(Drum.SNARE), drill.drums)
            for ((bar, steps) in drill.pattern.bars.withIndex()) {
                for ((step, notes) in steps.withIndex()) {
                    assertEquals(setOf(Drum.SNARE), notes)
                    assertTrue(drill.isEighth(bar, step, Drum.SNARE))
                }
            }
        }
    }

    @Test fun quarterHiHatDoesNotAddAndTargetsOrEighthRests() {
        val quarter = exercise("hi-hat-quarter-notes")
        for ((bar, steps) in quarter.pattern.bars.withIndex()) {
            for ((step, notes) in steps.withIndex()) {
                assertEquals(step % 2 == 0, Drum.CLOSED_HI_HAT in notes)
                assertFalse(quarter.isEighth(bar, step, Drum.CLOSED_HI_HAT))
                assertFalse(quarter.showsRest(bar, step))
            }
        }
    }

    @Test fun fillVoicesRestsAndRepeatAreRetainedInTheScoringPlan() {
        val high = exercise("snare-to-high-tom")
        val floor = exercise("snare-to-floor-tom")
        val rest = exercise("fill-with-rests")
        assertEquals(listOf(Drum.SNARE, Drum.SNARE, Drum.TOM_1, Drum.TOM_1),
            high.pattern.bars[1].drop(4).map { it.single() })
        assertEquals(listOf(Drum.SNARE, Drum.TOM_1, Drum.TOM_2, Drum.FLOOR_TOM),
            floor.pattern.bars[1].drop(4).map { it.single() })
        assertTrue(rest.pattern.bars[1][5].isEmpty())
        assertTrue(rest.pattern.bars[1][7].isEmpty())
        assertTrue(rest.showsRest(1, 5))
        assertTrue(rest.showsRest(1, 7))
        val drumRows = listOf(Drum.SNARE, Drum.TOM_1, Drum.TOM_2, Drum.FLOOR_TOM).map { it.staffOffset() }
        drumRows.forEach { assertNotNull(it) }
        assertEquals(4, drumRows.toSet().size)
        for (exercise in practiceLibrary) {
            val plan = PracticePlan(exercise.startBpm, exercise.pattern)
            for ((bar, steps) in exercise.pattern.bars.withIndex()) {
                for ((step, notes) in steps.withIndex()) {
                    assertEquals(notes, plan.expectedAt(plan.firstPlayingStep + bar * exercise.pattern.stepsPerBar + step))
                }
            }
            assertEquals(exercise.pattern.bars[0][0],
                plan.expectedAt(plan.firstPlayingStep + 2 * exercise.pattern.stepsPerBar))
        }
    }

    @Test fun tickNotesProvideTheSameRenderingLocationsAndScoringTargets() {
        val referenceCounts = mapOf(
            "sixteenth-syncopation" to 42, "half-time-shuffle" to 25,
            "sixteenth-rest-fill" to 24, "ghost-note-groove" to 30,
        )
        for (exercise in practiceLibrary) {
            assertEquals(exercise.id, exercise.score.id)
            assertEquals(3840, exercise.score.bars.sumOf { it.lengthTicks })
            val plan = PracticePlan(137, exercise.pattern, repeat = false)
            val scorer = PracticeScorer(plan)
            for (bar in exercise.score.bars) {
                for (note in bar.notes) {
                    val column = exercise.score.stepInBar(bar.index, note.tick)
                    val step = plan.firstPlayingStep + bar.index * exercise.pattern.stepsPerBar + column
                    val timelineTick = SCORE_BAR_TICKS + note.tick
                    val frame = timelineTick * PRACTICE_SAMPLE_RATE * 60 / (plan.bpm * SCORE_PPQ)
                    assertTrue(note in exercise.pattern.notesAt(bar.index, column))
                    assertTrue(note in plan.scoreNotesAt(step))
                    assertEquals(frame, plan.frameAtStep(step))
                    val hit = checkNotNull(scorer.hit(HitSource.MOCK, note.drum, frame))
                    assertEquals(note.id, hit.noteId)
                    assertEquals(Judgment.PERFECT, hit.judgment)
                }
            }
            scorer.advance(checkNotNull(plan.endFrame), finished = true)
            val scores = scorer.scores()
            val noteCount = referenceCounts[exercise.id] ?: exercise.score.bars.sumOf { it.notes.size }
            assertEquals(noteCount, scores.getValue(HitSource.MOCK).count(Judgment.PERFECT))
            assertEquals(0, scores.getValue(HitSource.MOCK).count(Judgment.MISS))
            assertTrue(scores.getValue(HitSource.USB).counts.isEmpty())
        }
    }

    @Test fun explicitRestAndEndOfBarNotesRetainTheirOriginalHitPositions() {
        val fill = exercise("sixteenth-rest-fill")
        val rest = fill.score.bars.first().rests.single()
        assertEquals(960L, rest.tick)
        assertEquals(480, rest.durationTicks)
        val plan = PracticePlan(fill.startBpm, fill.pattern)
        val first = plan.firstPlayingStep
        for (step in 8..11) {
            assertTrue(plan.scoreNotesAt(first + step).isEmpty())
            assertTrue(fill.pattern.isRestingAt(0, step))
        }
        assertFalse(fill.pattern.isRestingAt(0, 12))
        assertFalse(exercise("hi-hat-quarter-notes").pattern.isRestingAt(0, 1))
        assertEquals(setOf(Drum.CLOSED_HI_HAT, Drum.KICK), plan.expectedAt(first + 16))
        assertEquals(setOf(Drum.SNARE), plan.expectedAt(first + 32))

        val ghost = exercise("ghost-note-groove")
        assertTrue(ghost.score.bars.first().notes.single { it.tick == 240L && it.drum == Drum.SNARE }.ghost)
        val endKick = ghost.score.bars[1].notes.single { it.tick == 3600L && it.drum == Drum.KICK }
        assertEquals(ScoreValue.EIGHTH.ticks, endKick.durationTicks)
        val shuffle = exercise("half-time-shuffle")
        val shuffleKick = shuffle.score.bars[1].notes.single { it.tick == 3520L && it.drum == Drum.KICK }
        assertEquals(ScoreValue.TRIPLET_EIGHTH.ticks, shuffleKick.durationTicks)
    }

    @Test fun longRepeatsUseAbsoluteTicksAtEveryTempoAndSubdivision() {
        for (id in listOf("basic-eight-beat", "half-time-shuffle", "sixteenth-syncopation")) {
            val exercise = exercise(id)
            val plan = PracticePlan(137, exercise.pattern, firstBar = 1)
            assertTrue(plan.scoreNotesAt(plan.firstPlayingStep - 1).isEmpty())
            assertEquals(exercise.score.bars[1].notes.filter { it.tick == SCORE_BAR_TICKS.toLong() },
                plan.scoreNotesAt(plan.firstPlayingStep))
            val repeatedZero = plan.firstPlayingStep + exercise.pattern.stepsPerBar * 250_001L
            assertEquals(exercise.score.bars[0].notes.filter { it.tick == 0L }, plan.scoreNotesAt(repeatedZero))
            for (bpm in listOf(137, 50)) {
                val changed = plan.copy(bpm = bpm)
                for (step in repeatedZero - 1..repeatedZero + 1) {
                    val tick = step * exercise.score.ticksPerStep
                    val expected = tick * PRACTICE_SAMPLE_RATE * 60 / (bpm * SCORE_PPQ)
                    assertEquals(expected, changed.frameAtStep(step))
                    assertEquals(step, changed.stepAtFrame(expected))
                    assertEquals(step - 1, changed.stepAtFrame(expected - 1))
                }
            }
        }
    }

    @Test fun newRhythmsAndFillsCarryTheirActualSubdivisionsAndVoices() {
        val syncopation = exercise("sixteenth-syncopation")
        assertEquals(84, syncopation.startBpm)
        assertEquals(ExerciseDifficulty.INTERMEDIATE, syncopation.difficulty)
        assertEquals(4, syncopation.pattern.stepsPerBeat)
        assertEquals(listOf(0, 6, 11), syncopation.pattern.bars[0].indices
            .filter { Drum.KICK in syncopation.pattern.bars[0][it] })
        assertTrue(syncopation.pattern.bars[0].all { Drum.CLOSED_HI_HAT in it })

        val ghost = exercise("ghost-note-groove")
        assertTrue(ghost.isGhostSnare(0, 2))
        assertFalse(ghost.isGhostSnare(0, 4))
        assertTrue(Drum.SNARE in ghost.pattern.bars[1][10])

        val shuffle = exercise("half-time-shuffle")
        assertEquals(3, shuffle.pattern.stepsPerBeat)
        assertEquals(listOf(6), shuffle.pattern.bars[0].indices.filter { Drum.SNARE in shuffle.pattern.bars[0][it] })

        val rest = exercise("sixteenth-rest-fill")
        assertTrue(rest.showsQuarterRest(0, 8))
        assertTrue(rest.pattern.bars[0].subList(8, 12).all { it.isEmpty() })
        assertEquals(setOf(Drum.CRASH, Drum.KICK), exercise("fill-to-groove").pattern.bars[1][0])
    }

    private fun exercise(id: String) = practiceLibrary.single { it.id == id }
}
