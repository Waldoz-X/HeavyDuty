package com.example.heavyduty.core.domain.repository

import com.example.heavyduty.core.domain.model.AppInfo
import com.example.heavyduty.core.domain.model.CrashReport

/**
 * The last crash, kept on the phone until the user sends or discards it — nothing leaves the phone
 * on its own — and the app/phone details a comment carries.
 */
interface CrashReportRepository {
    suspend fun pending(): CrashReport?

    suspend fun discard()

    fun appInfo(): AppInfo
}
