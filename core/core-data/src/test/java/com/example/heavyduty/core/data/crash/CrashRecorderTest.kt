package com.example.heavyduty.core.data.crash

import com.example.heavyduty.core.domain.model.AppInfo
import com.example.heavyduty.core.domain.model.Clock
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** A crash leaves a report on the phone and still goes on to Android's own handler. */
class CrashRecorderTest {

    private val app = AppInfo("0.2.4", 216, "15", 35, "HONOR", "LGN-LX3")
    private val store = FileCrashReportStore(Files.createTempDirectory("crash").toFile(), { app }, Clock { 1_800_000_000_000 })

    @Test
    fun aCrashIsSavedThenHandedOnAsBefore() {
        var handedOn: Throwable? = null
        val error = IllegalStateException("boom")

        CrashRecorder(store).handlerBefore { _, e -> handedOn = e }.uncaughtException(Thread.currentThread(), error)

        assertSame(error, handedOn)
        val report = runBlocking { store.pending() }!!
        assertTrue("IllegalStateException: boom" in report.text)
        assertTrue(app.summary in report.text)
    }

    @Test
    fun discardingTheReportLeavesNothingWaiting() {
        store.record("main", RuntimeException("x"))

        runBlocking { store.discard() }

        assertNull(runBlocking { store.pending() })
    }

    @Test
    fun aStoreThatCantWriteNeverHidesTheCrash() {
        val broken = FileCrashReportStore(Files.createTempFile("not-a-dir", ".txt").toFile(), { app }, Clock { 0 })

        broken.record("main", RuntimeException("x"))

        assertNull(runBlocking { broken.pending() })
    }
}
