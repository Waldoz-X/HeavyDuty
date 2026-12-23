package com.example.heavyduty.core.testing

import com.example.heavyduty.core.domain.model.AppInfo
import com.example.heavyduty.core.domain.model.CrashReport
import com.example.heavyduty.core.domain.repository.CrashReportRepository

/** A saved crash report (or none), and the app details a comment carries. */
class FakeCrashReportRepository(var report: CrashReport? = null) : CrashReportRepository {
    override suspend fun pending() = report

    override suspend fun discard() {
        report = null
    }

    override fun appInfo() = AppInfo("0.2.4", VERSION_CODE, "15", SDK, "HONOR", "LGN-LX3")

    private companion object {
        const val VERSION_CODE = 216L
        const val SDK = 35
    }
}
