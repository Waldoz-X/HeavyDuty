package com.example.heavyduty.core.domain.model

import com.example.heavyduty.core.domain.repository.UpdateRepository
import com.example.heavyduty.core.domain.usecase.CheckForUpdateUseCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateTest {

    private val official = "https://github.com/Waldoz-X/HeavyDuty/releases/download/v0.2.2/HeavyDuty.apk"

    @Test
    fun `versions are read from tags and compared number by number`() {
        assertEquals(AppVersion(0, 2, 1), AppVersion.parse("v0.2.1"))
        assertEquals(AppVersion(1, 0, 0), AppVersion.parse("1.0.0-beta"))
        assertNull(AppVersion.parse("HeavyDuty 0.2.1"))
        assertNull(AppVersion.parse("v0.2"))
        assertNull(AppVersion.parse(null))
        assertTrue(AppVersion(0, 10, 0) > AppVersion(0, 9, 9))
        assertTrue(AppVersion(1, 0, 0) > AppVersion(0, 99, 99))
    }

    @Test
    fun `only downloads from the app's own repository are accepted`() {
        assertEquals(official, safeDownloadUrl(official))
        assertNull(safeDownloadUrl("http://github.com/Waldoz-X/HeavyDuty/releases/download/v0.2.2/HeavyDuty.apk"))
        assertNull(safeDownloadUrl("https://github.com.evil.example/Waldoz-X/HeavyDuty/releases/download/v1/HeavyDuty.apk"))
        assertNull(safeDownloadUrl("https://github.com/someone-else/HeavyDuty/releases/download/v1/HeavyDuty.apk"))
        assertNull(safeDownloadUrl("https://evil.example/HeavyDuty.apk"))
        assertNull(safeDownloadUrl("https://github.com:8443/Waldoz-X/HeavyDuty/releases/download/v1/HeavyDuty.apk"))
        assertNull(safeDownloadUrl("not a url"))
        assertNull(safeDownloadUrl(null))
    }

    @Test
    fun `notes become plain text, links keep only their words`() {
        val notes = plainNotes("**Arreglos**\n- **Pesos:** ahora exactos\n- Ver [la guía](https://evil.example)\n\n# Fin")

        assertEquals("Arreglos\nPesos: ahora exactos\nVer la guía\nFin", notes)
        assertTrue(plainNotes("x".repeat(1_000)).length <= 400)
        assertTrue(plainNotes("x".repeat(1_000)).endsWith("…"))
    }

    private val now = 1_800_000_000_000
    private val installed = InstalledApp(AppVersion(0, 2, 1), isDebugBuild = false)
    private val newer = AppRelease(AppVersion(0, 2, 2), "Novedades", official)

    @Test
    fun `the automatic check runs at most once a day, never on the debug build`() {
        assertTrue(shouldCheckNow(now, UpdateNoticeState(), installed))
        assertTrue(!shouldCheckNow(now, UpdateNoticeState(lastCheckAt = now - 60_000), installed))
        assertTrue(shouldCheckNow(now, UpdateNoticeState(lastCheckAt = now - CHECK_INTERVAL_MS), installed))
        assertTrue(!shouldCheckNow(now, UpdateNoticeState(), installed.copy(isDebugBuild = true)))
    }

    @Test
    fun `a newer version is told about unless it was snoozed or skipped`() {
        val found = UpdateNoticeState(lastFound = newer)

        assertEquals(newer, noticeToShow(found, installed, now))
        assertNull(noticeToShow(found.snoozed(now), installed, now + SNOOZE_MS - 1))
        assertEquals(newer, noticeToShow(found.snoozed(now), installed, now + SNOOZE_MS))
        assertNull(noticeToShow(found.skipping(newer.version), installed, now))
        val evenNewer = newer.copy(version = AppVersion(0, 3, 0))
        assertEquals(evenNewer, noticeToShow(found.skipping(newer.version).copy(lastFound = evenNewer), installed, now))
        assertNull(noticeToShow(UpdateNoticeState(lastFound = newer.copy(version = AppVersion(0, 2, 1))), installed, now))
    }

    private class Releases(var latest: AppRelease?, var installed: InstalledApp, var state: UpdateNoticeState = UpdateNoticeState()) :
        UpdateRepository {
        var requests = 0
        override suspend fun latestRelease(): AppRelease? {
            requests++
            return latest
        }
        override fun installedApp() = installed
        override fun noticeState() = state
        override fun saveNoticeState(state: UpdateNoticeState) {
            this.state = state
        }
    }

    @Test
    fun `the daily check asks once and keeps the notice for the rest of the day`() = runBlocking {
        val releases = Releases(newer, installed)

        assertEquals(UpdateCheck.Found(newer), CheckForUpdateUseCase(releases, Clock { now })(manual = false))
        assertEquals(UpdateCheck.Found(newer), CheckForUpdateUseCase(releases, Clock { now + 3_600_000 })(manual = false))
        assertEquals(1, releases.requests)
    }

    @Test
    fun `offline the automatic check says nothing, the manual one says it couldn't`() = runBlocking {
        val releases = Releases(latest = null, installed = installed)

        assertEquals(UpdateCheck.Unavailable, CheckForUpdateUseCase(releases, Clock { now })(manual = false))
        assertEquals(UpdateCheck.Unavailable, CheckForUpdateUseCase(releases, Clock { now })(manual = true))
    }

    @Test
    fun `the manual check ignores the daily limit and a skipped version`() = runBlocking {
        val releases = Releases(newer, installed, UpdateNoticeState(lastCheckAt = now, skippedVersion = newer.version))

        assertEquals(UpdateCheck.UpToDate, CheckForUpdateUseCase(releases, Clock { now })(manual = false))
        assertEquals(UpdateCheck.Found(newer), CheckForUpdateUseCase(releases, Clock { now })(manual = true))
        releases.latest = newer.copy(version = installed.version!!)
        assertEquals(UpdateCheck.UpToDate, CheckForUpdateUseCase(releases, Clock { now })(manual = true))
    }
}
