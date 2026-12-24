package com.example.heavyduty.core.domain.usecase

import com.example.heavyduty.core.domain.model.Clock
import com.example.heavyduty.core.domain.model.UpdateCheck
import com.example.heavyduty.core.domain.model.noticeToShow
import com.example.heavyduty.core.domain.model.shouldCheckNow
import com.example.heavyduty.core.domain.repository.UpdateRepository
import javax.inject.Inject

/**
 * Checks for a newer version and remembers what it found. [invoke]'s manual check (from Profile)
 * asks right now, whatever the daily limit or a skipped version; the automatic one (Home) respects
 * both and keeps quiet when it can't check.
 */
class CheckForUpdateUseCase @Inject constructor(private val updates: UpdateRepository, private val clock: Clock) {

    suspend operator fun invoke(manual: Boolean): UpdateCheck {
        val now = clock.nowMillis()
        val installed = updates.installedApp()
        val state = updates.noticeState()
        if (!manual && !shouldCheckNow(now, state, installed)) {
            return noticeToShow(state, installed, now)?.let { UpdateCheck.Found(it) } ?: UpdateCheck.UpToDate
        }
        val latest = updates.latestRelease() ?: return UpdateCheck.Unavailable
        updates.saveNoticeState(state.copy(lastCheckAt = now, lastFound = latest))
        val current = installed.version ?: return UpdateCheck.Unavailable
        return when {
            latest.version <= current -> UpdateCheck.UpToDate
            manual -> UpdateCheck.Found(latest)
            else -> noticeToShow(state.copy(lastFound = latest), installed, now)?.let { UpdateCheck.Found(it) } ?: UpdateCheck.UpToDate
        }
    }
}
