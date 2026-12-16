package io.github.sagwatteok.drumpractice.feature.practice

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.sagwatteok.drumpractice.core.midi.Drum
import io.github.sagwatteok.drumpractice.core.midi.DrumHitEvent
import io.github.sagwatteok.drumpractice.core.scoring.HitSource
import io.github.sagwatteok.drumpractice.core.timing.PRACTICE_SAMPLE_RATE
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PracticePauseTest {
    @Test fun pauseKeepsTheAudioPositionAndScoreUntilTheSameAttemptResumes() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val events = PracticeEventQueue(scope)
        lateinit var transport: PracticeTransport

        fun sendMock(drums: List<Drum>, timestamp: Long) {
            val reading = transport.capturedReading()
            val receivedAt = System.nanoTime()
            events.post {
                drums.forEach { drum ->
                    val event = DrumHitEvent(
                        checkNotNull(drum.defaultNote), 100, 10, timestamp, drum, drum.articulation, receivedAt,
                    )
                    transport.hit(HitSource.MOCK, event, null, reading)
                }
                transport.publishInput()
            }
        }

        transport = PracticeTransport(context, scope, events, { UsbObservation(null, System.nanoTime()) }, ::sendMock)
        try {
            transport.setBpm(120)
            transport.setAutoMock(true)
            transport.start(null)
            withTimeout(10_000) {
                transport.snapshot.first { (it.scores[HitSource.MOCK]?.points ?: 0) > 0 }
            }
            val before = checkNotNull(transport.capturedReading())
            transport.togglePause()
            val paused = withTimeout(2_000) { transport.snapshot.first { it.paused } }
            assertTrue(paused.running)
            assertNotNull(paused.position)
            sendMock(listOf(Drum.SNARE), System.nanoTime())
            delay(850)
            assertEquals(paused, transport.snapshot.value)
            assertNull(transport.capturedReading())

            transport.togglePause()
            val resumed = withTimeout(5_000) {
                var reading = transport.capturedReading()
                while (reading == null) {
                    delay(5)
                    reading = transport.capturedReading()
                }
                reading
            }
            assertEquals(before.id, resumed.id)
            assertTrue(resumed.sample.playedFrame >= before.sample.playedFrame)
            assertTrue(resumed.sample.playedFrame - before.sample.playedFrame < PRACTICE_SAMPLE_RATE / 2)
            val previousPoints = checkNotNull(paused.scores[HitSource.MOCK]).points
            val playing = withTimeout(5_000) {
                transport.snapshot.first { (it.scores[HitSource.MOCK]?.points ?: 0) > previousPoints }
            }
            assertFalse(playing.paused)

            transport.togglePause()
            withTimeout(2_000) { transport.snapshot.first { it.paused } }
            transport.stop()
            val stopped = withTimeout(2_000) { transport.snapshot.first { !it.running } }
            assertFalse(stopped.paused)
            assertNull(stopped.position)
            assertTrue(checkNotNull(stopped.scores[HitSource.MOCK]).points >= previousPoints)
        } finally {
            events.close()
            scope.cancel()
        }
    }
}
