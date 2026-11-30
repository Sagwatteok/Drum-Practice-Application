package io.github.sagwatteok.drumpractice.core.practice

import io.github.sagwatteok.drumpractice.core.midi.Drum
import io.github.sagwatteok.drumpractice.core.timing.PracticePlan
import io.github.sagwatteok.drumpractice.core.timing.STEPS_PER_BAR
import io.github.sagwatteok.drumpractice.feature.practice.ExerciseCategory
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
                    assertEquals(notes, plan.expectedAt(plan.firstPlayingStep + bar * STEPS_PER_BAR + step))
                }
            }
            assertEquals(exercise.pattern.bars[0][0], plan.expectedAt(plan.firstPlayingStep + 2 * STEPS_PER_BAR))
        }
    }

    private fun exercise(id: String) = practiceLibrary.single { it.id == id }
}
