package com.example.heavyduty.core.domain.repository

import com.example.heavyduty.core.domain.model.AppRelease
import com.example.heavyduty.core.domain.model.InstalledApp
import com.example.heavyduty.core.domain.model.UpdateNoticeState

/**
 * Where new versions are published, and what the update notice remembers on the phone. Asking
 * sends nothing about the user: it reads public release information only.
 */
interface UpdateRepository {
    /** The latest published version right now; null when it can't be known (offline, odd answer, unofficial link). Never throws. */
    suspend fun latestRelease(): AppRelease?

    fun installedApp(): InstalledApp

    fun noticeState(): UpdateNoticeState

    fun saveNoticeState(state: UpdateNoticeState)
}
