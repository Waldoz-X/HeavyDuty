package com.example.heavyduty.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashReportTest {

    private val app = AppInfo("0.2.4", 216, "15", 35, "HONOR", "LGN-LX3")

    @Test
    fun `the summary names the app version and the phone`() {
        assertEquals("HeavyDuty 0.2.4 (216) · Android 15 (API 35) · HONOR LGN-LX3", app.summary)
    }

    @Test
    fun `a report has the app, when, the thread and where it failed`() {
        val report = formatCrashReport(app, at = 0, threadName = "main", error = IllegalStateException("boom"))

        assertTrue(report.startsWith("HeavyDuty crash report\n${app.summary}\nTime: 1970-01-01T00:00:00Z\nThread: main\n"))
        assertTrue("java.lang.IllegalStateException: boom" in report)
        assertTrue("CrashReportTest" in report)
    }

    @Test
    fun `a huge stack trace is cut short`() {
        val deep = generateSequence(Throwable("root")) {
            if (it.message!!.length <
                3_000
            ) {
                Throwable(it.message + "x".repeat(500), it)
            } else {
                null
            }
        }.last()

        assertTrue(formatCrashReport(app, 0, "main", deep).length < 13_000)
    }
}
