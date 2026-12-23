package com.example.heavyduty.feature.profile.presentation

import com.example.heavyduty.core.domain.model.AppRelease
import com.example.heavyduty.core.domain.model.AppVersion
import com.example.heavyduty.core.domain.model.UpdateCheck
import com.example.heavyduty.core.domain.model.UpdateNoticeState
import com.example.heavyduty.core.domain.usecase.CheckForUpdateUseCase
import com.example.heavyduty.core.testing.FakeClock
import com.example.heavyduty.core.testing.FakeUpdateRepository
import com.example.heavyduty.core.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/** Profile's "Check for updates": the three answers, and it asks even after a skip. */
class ProfileUpdateCheckTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = 1_800_000_000_000
    private val newer =
        AppRelease(AppVersion(0, 2, 2), "Novedades", "https://github.com/Waldoz-X/HeavyDuty/releases/download/v0.2.2/HeavyDuty.apk")

    private fun check(updates: FakeUpdateRepository): UpdateCheck? =
        UpdateCheckViewModel(CheckForUpdateUseCase(updates, FakeClock(now))).apply { onCheck() }.state.value.result

    @Test
    fun nothingIsAskedUntilTheButtonIsTapped() {
        val updates = FakeUpdateRepository(latest = newer)

        assertNull(UpdateCheckViewModel(CheckForUpdateUseCase(updates, FakeClock(now))).state.value.result)
        assertEquals(0, updates.requests)
    }

    @Test
    fun aNewerVersionIsOfferedEvenIfSkippedOrCheckedToday() {
        val updates = FakeUpdateRepository(latest = newer, state = UpdateNoticeState(lastCheckAt = now, skippedVersion = newer.version))

        assertEquals(UpdateCheck.Found(newer), check(updates))
    }

    @Test
    fun upToDateAndOfflineSaySo() {
        assertEquals(UpdateCheck.UpToDate, check(FakeUpdateRepository(latest = newer.copy(version = AppVersion(0, 2, 1)))))
        assertEquals(UpdateCheck.Unavailable, check(FakeUpdateRepository(latest = null)))
    }
}
