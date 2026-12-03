package io.github.sagwatteok.drumpractice.core.practice

import io.github.sagwatteok.drumpractice.core.midi.Drum
import io.github.sagwatteok.drumpractice.core.timing.PracticePlan
import io.github.sagwatteok.drumpractice.feature.practice.TransportState
import io.github.sagwatteok.drumpractice.feature.practice.guideTargets
import io.github.sagwatteok.drumpractice.feature.practice.practiceLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PracticeKitTest {
    @Test
    fun showsAllInstrumentsAtTheCurrentSubdivisionWithoutMidi() {
        val state = TransportState(running = true)
        val first = state.plan.firstPlayingStep
        val next = state.copy(position = state.plan.positionAtStep(first + 1))
        assertEquals(setOf(Drum.KICK, Drum.CLOSED_HI_HAT),
            state.copy(position = state.plan.positionAtStep(first)).guideTargets())
        assertEquals(setOf(Drum.CLOSED_HI_HAT), next.guideTargets())
    }

    @Test
    fun clearsTheTargetsForRestCountInAndStop() {
        val fill = practiceLibrary.single { it.id == "fill-with-rests" }
        val plan = PracticePlan(50, fill.pattern, bars = 1..1)
        val state = TransportState(exercise = fill, plan = plan, running = true)
        val first = plan.firstPlayingStep
        val playing = state.copy(position = plan.positionAtStep(first + 4))
        assertEquals(setOf(Drum.SNARE), playing.guideTargets())
        assertTrue(playing.copy(running = false).guideTargets().isEmpty())
        assertTrue(state.copy(position = plan.positionAtStep(first - 1)).guideTargets().isEmpty())
        assertTrue(state.copy(position = plan.positionAtStep(first + 5)).guideTargets().isEmpty())
        assertEquals(setOf(Drum.TOM_1), state.copy(position = plan.positionAtStep(first + 6)).guideTargets())
    }
}
