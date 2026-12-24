package com.example.heavyduty.feature.dashboard.presentation

import com.example.heavyduty.core.domain.model.CrashReport
import com.example.heavyduty.core.testing.FakeCrashReportRepository
import com.example.heavyduty.core.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/** Home after a crash: the report shows until it's sent or discarded, then it's gone for good. */
class CrashNoticeTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun aSavedReportShowsUntilDealtWith() {
        val report = CrashReport(at = 1L, text = "HeavyDuty crash report")
        val reports = FakeCrashReportRepository(report)
        val viewModel = CrashNoticeViewModel(reports)

        assertEquals(report, viewModel.report.value)
        viewModel.onDone()

        assertNull(viewModel.report.value)
        assertNull(reports.report)
    }

    @Test
    fun withoutACrashThereIsNoCard() {
        assertNull(CrashNoticeViewModel(FakeCrashReportRepository()).report.value)
    }
}
