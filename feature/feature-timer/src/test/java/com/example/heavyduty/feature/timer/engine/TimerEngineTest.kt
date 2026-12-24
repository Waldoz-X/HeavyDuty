package com.example.heavyduty.feature.timer.engine

import com.example.heavyduty.feature.timer.domain.model.TimerMode
import com.example.heavyduty.feature.timer.presentation.TimerUiEffect
import com.example.heavyduty.feature.timer.presentation.TimerUiEvent
import com.example.heavyduty.feature.timer.service.TimerNotifications
import io.mockk.mockk
import io.mockk.verify
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [device] is a relaxed mock: starting the service and vibrating on completion
 * aren't what this test is about — it verifies the countdown state machine itself, driven
 * purely by virtual time via [StandardTestDispatcher].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TimerEngineTest {

    private val device: TimerDevice = mockk(relaxed = true)
    private val notifications: TimerNotifications = mockk(relaxed = true)

    /** Time the phone spent asleep: it counts on the clock, but no delay wakes up for it. */
    private var sleptMillis = 0L

    private fun TestScope.engine(notifications: TimerNotifications = this@TimerEngineTest.notifications) = TimerEngine(
        StandardTestDispatcher(testScheduler),
        device,
        notifications,
        TimerClock { testScheduler.currentTime + sleptMillis },
        store,
        sound
    )

    /** "Sonido al terminar", on unless a test turns it off. */
    private val sound = object : TimerSoundSetting {
        override val enabled = MutableStateFlow(true)
        override fun setEnabled(enabled: Boolean) {
            this.enabled.value = enabled
        }
    }

    /** What survives the app being closed: the store, not the engine. */
    private val store = object : TimerStateStore {
        var saved: SavedTimer? = null
        override fun save(timer: SavedTimer) {
            saved = timer
        }
        override fun load() = saved
    }

    @Test
    fun `counts down every second while running`() = runTest {
        val engine = engine()
        engine.onEvent(TimerUiEvent.OnModeSelect(TimerMode.REST))
        engine.onEvent(TimerUiEvent.OnDurationChange(10))

        engine.onEvent(TimerUiEvent.OnStartPause)
        advanceTimeBy(3.seconds)
        runCurrent()

        assertEquals(7, engine.state.value.remainingSeconds)
        assertTrue(engine.state.value.isRunning)
    }

    @Test
    fun `pausing stops the countdown without resetting remaining time`() = runTest {
        val engine = engine()
        engine.onEvent(TimerUiEvent.OnModeSelect(TimerMode.REST))
        engine.onEvent(TimerUiEvent.OnDurationChange(10))
        engine.onEvent(TimerUiEvent.OnStartPause)
        advanceTimeBy(3.seconds)
        runCurrent()

        engine.onEvent(TimerUiEvent.OnStartPause)
        val remainingAtPause = engine.state.value.remainingSeconds
        advanceTimeBy(5.seconds)
        runCurrent()

        assertEquals(remainingAtPause, engine.state.value.remainingSeconds)
        assertTrue(engine.state.value.isPaused)
        assertFalse(engine.state.value.isRunning)
    }

    @Test
    fun `reset returns to the configured duration`() = runTest {
        val engine = engine()
        engine.onEvent(TimerUiEvent.OnModeSelect(TimerMode.REST))
        engine.onEvent(TimerUiEvent.OnDurationChange(30))
        engine.onEvent(TimerUiEvent.OnStartPause)
        advanceTimeBy(10.seconds)
        runCurrent()

        engine.onEvent(TimerUiEvent.OnReset)

        val state = engine.state.value
        assertEquals(30, state.remainingSeconds)
        assertFalse(state.isRunning)
        assertFalse(state.isPaused)
    }

    @Test
    fun `finishing the only round emits TimerFinished and stops running`() = runTest {
        val engine = engine()
        val effects = mutableListOf<TimerUiEffect>()
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) {
            engine.effects.toList(effects)
        }

        engine.onEvent(TimerUiEvent.OnModeSelect(TimerMode.REST))
        engine.onEvent(TimerUiEvent.OnDurationChange(2))
        engine.onEvent(TimerUiEvent.OnStartPause)
        advanceUntilIdle()

        assertEquals(listOf(TimerUiEffect.TimerFinished), effects)
        assertFalse(engine.state.value.isRunning)
        verify(exactly = 1) { device.vibrateFinished() }
        verify(exactly = 1) { device.playFinishedSound() }
    }

    @Test
    fun `with the sound off a rest ends with the buzz only`() = runTest {
        sound.setEnabled(false)
        val engine = engine()

        engine.onEvent(TimerUiEvent.OnModeSelect(TimerMode.REST))
        engine.onEvent(TimerUiEvent.OnDurationChange(2))
        engine.onEvent(TimerUiEvent.OnStartPause)
        advanceUntilIdle()

        verify(exactly = 1) { device.vibrateFinished() }
        verify(exactly = 0) { device.playFinishedSound() }
    }

    @Test
    fun `a finished timer is back at its start and runs again`() = runTest {
        val engine = engine()
        engine.onEvent(TimerUiEvent.OnModeSelect(TimerMode.TABATA))
        engine.onEvent(TimerUiEvent.OnDurationChange(2))
        engine.onEvent(TimerUiEvent.OnRoundsChange(2))
        engine.onEvent(TimerUiEvent.OnStartPause)
        advanceUntilIdle()

        assertEquals(2, engine.state.value.remainingSeconds)
        assertEquals(1, engine.state.value.currentRound)
        assertFalse(engine.state.value.isPaused)

        engine.onEvent(TimerUiEvent.OnStartPause)
        advanceTimeBy(1.seconds)
        runCurrent()

        assertTrue(engine.state.value.isRunning)
        assertEquals(1, engine.state.value.remainingSeconds)
    }

    @Test
    fun `time the phone slept counts towards the rest`() = runTest {
        val engine = engine()
        engine.startRest(60)
        advanceTimeBy(5.seconds)
        runCurrent()

        sleptMillis = 30_000
        advanceTimeBy(1.seconds)
        runCurrent()

        assertEquals(24, engine.state.value.remainingSeconds)
    }

    @Test
    fun `a rest that ended during sleep alerts on the first wake up, once`() = runTest {
        val engine = engine()
        engine.startRest(60)
        runCurrent()

        sleptMillis = 120_000
        advanceUntilIdle()

        verify(exactly = 1) { notifications.notifyRestFinished() }
        verify(exactly = 1) { device.vibrateFinished() }
        assertFalse(engine.state.value.isRunning)
    }

    @Test
    fun `adding time to a rest moves its end`() = runTest {
        val engine = engine()
        engine.startRest(10)
        advanceTimeBy(4.seconds)
        runCurrent()

        engine.adjustRest(15)
        assertEquals(21, engine.state.value.remainingSeconds)
        advanceTimeBy(1.seconds)
        runCurrent()

        assertEquals(20, engine.state.value.remainingSeconds)
        advanceTimeBy(20.seconds)
        runCurrent()
        assertFalse(engine.state.value.isRunning)
    }

    @Test
    fun `a paused rest keeps its time however long the phone sleeps`() = runTest {
        val engine = engine()
        engine.startRest(30)
        advanceTimeBy(10.seconds)
        runCurrent()
        engine.onEvent(TimerUiEvent.OnStartPause)

        sleptMillis = 600_000
        advanceTimeBy(5.seconds)
        engine.onEvent(TimerUiEvent.OnStartPause)
        advanceTimeBy(1.seconds)
        runCurrent()

        assertEquals(19, engine.state.value.remainingSeconds)
    }

    @Test
    fun `the stopwatch counts time slept and resumes where it paused`() = runTest {
        val engine = engine()
        engine.onEvent(TimerUiEvent.OnModeSelect(TimerMode.STOPWATCH))
        engine.onEvent(TimerUiEvent.OnStartPause)
        advanceTimeBy(5.seconds)
        runCurrent()
        assertEquals(5, engine.state.value.elapsedSeconds)

        sleptMillis = 60_000
        advanceTimeBy(1.seconds)
        runCurrent()
        assertEquals(66, engine.state.value.elapsedSeconds)

        engine.onEvent(TimerUiEvent.OnStartPause)
        advanceTimeBy(30.seconds)
        engine.onEvent(TimerUiEvent.OnStartPause)
        advanceTimeBy(2.seconds)
        runCurrent()
        assertEquals(68, engine.state.value.elapsedSeconds)
        engine.onEvent(TimerUiEvent.OnReset)
    }

    @Test
    fun `advances to the next round instead of finishing when more rounds remain`() = runTest {
        val engine = engine()
        val effects = mutableListOf<TimerUiEffect>()
        backgroundScope.launch { engine.effects.toList(effects) }

        engine.onEvent(TimerUiEvent.OnModeSelect(TimerMode.TABATA))
        engine.onEvent(TimerUiEvent.OnDurationChange(2))
        engine.onEvent(TimerUiEvent.OnRoundsChange(2))
        engine.onEvent(TimerUiEvent.OnStartPause)
        advanceTimeBy(2.seconds)
        runCurrent()

        assertTrue(effects.isEmpty())
        assertEquals(2, engine.state.value.currentRound)
        assertTrue(engine.state.value.isRunning)
    }

    @Test
    fun `a rest that runs out alerts the lifter, a skipped one doesn't`() = runTest {
        val engine = engine()

        engine.startRest(2)
        advanceUntilIdle()
        verify(exactly = 1) { notifications.notifyRestFinished() }

        engine.startRest(30)
        runCurrent()
        engine.skipRest()
        advanceUntilIdle()
        verify(exactly = 1) { notifications.notifyRestFinished() }
        verify(exactly = 2) { notifications.cancelRestFinished() }
    }

    @Test
    fun `a skipped workout rest gives the timer tab its own setup back`() = runTest {
        val engine = engine()
        engine.onEvent(TimerUiEvent.OnModeSelect(TimerMode.TABATA))

        engine.startRest(60)
        engine.adjustRest(15)
        runCurrent()
        engine.skipRest()

        val state = engine.state.value
        assertEquals(TimerMode.TABATA, state.mode)
        assertEquals(20, state.totalSeconds)
        assertEquals(20, state.remainingSeconds)
        assertEquals(8, state.rounds)
        assertFalse(state.isRunning)
    }

    @Test
    fun `a workout rest that runs out also gives the setup back`() = runTest {
        val engine = engine()
        engine.onEvent(TimerUiEvent.OnModeSelect(TimerMode.AMRAP))

        engine.startRest(2)
        engine.startRest(3) // back-to-back rests keep the setup from before the first one
        advanceUntilIdle()

        assertEquals(TimerMode.AMRAP, engine.state.value.mode)
        assertEquals(600, engine.state.value.totalSeconds)
        assertFalse(engine.state.value.isRunning)
    }

    @Test
    fun `picking a mode during a workout rest keeps that choice`() = runTest {
        val engine = engine()
        engine.onEvent(TimerUiEvent.OnModeSelect(TimerMode.TABATA))
        engine.startRest(60)

        engine.onEvent(TimerUiEvent.OnModeSelect(TimerMode.EMOM))
        engine.onEvent(TimerUiEvent.OnReset)

        assertEquals(TimerMode.EMOM, engine.state.value.mode)
        assertEquals(60, engine.state.value.totalSeconds)
    }

    // ---------------------------------------------------------------- app closed by the system

    @Test
    fun `a rest under way carries on after the app is closed and opened again`() = runTest {
        val before = engine()
        before.startRest(90)
        advanceTimeBy(10.seconds)
        runCurrent()

        // The system closes the app; it's opened again 30 s later. (The old engine lingers in
        // this test's memory, so the new one gets its own notifications to count.)
        sleptMillis = 30_000
        val reopened: TimerNotifications = mockk(relaxed = true)
        val after = engine(reopened)
        runCurrent()

        assertTrue(after.state.value.isRunning)
        assertEquals(50, after.state.value.remainingSeconds)
        advanceUntilIdle()
        verify(exactly = 1) { reopened.notifyRestFinished() }
    }

    @Test
    fun `a rest that ran out while the app was closed comes back at its start, with no late alert`() = runTest {
        val before = engine()
        before.startRest(60)
        runCurrent()

        sleptMillis = 5 * 60_000
        val reopened: TimerNotifications = mockk(relaxed = true)
        val after = engine(reopened)
        runCurrent()

        assertFalse(after.state.value.isRunning)
        assertEquals(60, after.state.value.remainingSeconds)
        verify(exactly = 0) { reopened.notifyRestFinished() }
    }

    @Test
    fun `a paused timer and a stopwatch come back as they were`() = runTest {
        val paused = engine()
        paused.startRest(60)
        advanceTimeBy(15.seconds)
        runCurrent()
        paused.onEvent(TimerUiEvent.OnStartPause)
        runCurrent()
        sleptMillis = 600_000
        val pausedAgain = engine()
        assertTrue(pausedAgain.state.value.isPaused)
        assertEquals(45, pausedAgain.state.value.remainingSeconds)
        pausedAgain.onEvent(TimerUiEvent.OnReset)
        runCurrent()

        val stopwatch = engine()
        stopwatch.onEvent(TimerUiEvent.OnModeSelect(TimerMode.STOPWATCH))
        stopwatch.onEvent(TimerUiEvent.OnStartPause)
        advanceTimeBy(5.seconds)
        runCurrent()
        sleptMillis += 20_000
        val stopwatchAgain = engine()
        runCurrent()
        assertTrue(stopwatchAgain.state.value.isRunning)
        assertEquals(25, stopwatchAgain.state.value.elapsedSeconds)
        // Both copies stop: a stopwatch left running would tick forever in virtual time.
        stopwatch.onEvent(TimerUiEvent.OnReset)
        stopwatchAgain.onEvent(TimerUiEvent.OnReset)
    }
}
