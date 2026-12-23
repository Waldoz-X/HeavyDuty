package com.example.heavyduty.feature.dashboard.presentation

import com.example.heavyduty.core.domain.model.AppRelease
import com.example.heavyduty.core.domain.model.AppVersion
import com.example.heavyduty.core.domain.model.InstalledApp
import com.example.heavyduty.core.domain.model.SNOOZE_MS
import com.example.heavyduty.core.domain.usecase.CheckForUpdateUseCase
import com.example.heavyduty.core.testing.FakeClock
import com.example.heavyduty.core.testing.FakeUpdateRepository
import com.example.heavyduty.core.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/** The home "new version" card: there when it should be, gone when asked, quiet otherwise. */
class UpdateNoticeTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val newer =
        AppRelease(AppVersion(0, 2, 2), "Novedades", "https://github.com/Waldoz-X/HeavyDuty/releases/download/v0.2.2/HeavyDuty.apk")
    private val clock = FakeClock(1_800_000_000_000)
    private val updates = FakeUpdateRepository(latest = newer)

    private fun viewModel() = UpdateNoticeViewModel(updates, CheckForUpdateUseCase(updates, clock), clock)

    @Test
    fun aNewerVersionShowsTheCard() {
        assertEquals(newer, viewModel().release.value)
    }

    @Test
    fun upToDateOfflineOrDebugShowsNothing() {
        updates.latest = newer.copy(version = AppVersion(0, 2, 1))
        assertNull(viewModel().release.value)

        updates.state = updates.state.copy(lastCheckAt = 0)
        updates.latest = null
        assertNull(viewModel().release.value)

        val debug = FakeUpdateRepository(latest = newer, installed = InstalledApp(AppVersion(0, 2, 1), isDebugBuild = true))
        assertNull(UpdateNoticeViewModel(debug, CheckForUpdateUseCase(debug, clock), clock).release.value)
        assertEquals(0, debug.requests)
    }

    @Test
    fun laterHidesItForThreeDaysWithoutAskingAgainToday() {
        viewModel().onLater()

        assertNull(viewModel().release.value)
        clock.advanceBy(SNOOZE_MS)
        assertEquals(newer, viewModel().release.value)
        assertEquals(2, updates.requests)
    }

    @Test
    fun skipHidesThatVersionUntilANewerOne() {
        viewModel().onSkip()
        clock.advanceBy(SNOOZE_MS)
        assertNull(viewModel().release.value)

        val evenNewer = newer.copy(version = AppVersion(0, 3, 0))
        updates.latest = evenNewer
        clock.advanceBy(SNOOZE_MS)
        assertEquals(evenNewer, viewModel().release.value)
    }
}
