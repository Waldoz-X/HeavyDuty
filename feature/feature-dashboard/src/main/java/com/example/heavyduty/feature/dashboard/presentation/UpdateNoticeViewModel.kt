package com.example.heavyduty.feature.dashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.heavyduty.core.domain.model.AppRelease
import com.example.heavyduty.core.domain.model.Clock
import com.example.heavyduty.core.domain.model.UpdateCheck
import com.example.heavyduty.core.domain.model.UpdateNoticeState
import com.example.heavyduty.core.domain.model.skipping
import com.example.heavyduty.core.domain.model.snoozed
import com.example.heavyduty.core.domain.repository.UpdateRepository
import com.example.heavyduty.core.domain.usecase.CheckForUpdateUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The home screen's "new version" card: checks in the background once the screen is up (at most
 * once a day — see CheckForUpdateUseCase), shows nothing while it does or when it can't, and remembers
 * "Later" and "Skip this version".
 */
@HiltViewModel
class UpdateNoticeViewModel @Inject constructor(
    private val updates: UpdateRepository,
    private val checkForUpdate: CheckForUpdateUseCase,
    private val clock: Clock
) : ViewModel() {

    private val _release = MutableStateFlow<AppRelease?>(null)

    /** The version to tell about; null shows no card. */
    val release: StateFlow<AppRelease?> = _release.asStateFlow()

    init {
        viewModelScope.launch {
            _release.value = (checkForUpdate(manual = false) as? UpdateCheck.Found)?.release
        }
    }

    fun onLater() = dismiss { snoozed(clock.nowMillis()) }

    fun onSkip() {
        val version = _release.value?.version ?: return
        dismiss { skipping(version) }
    }

    private fun dismiss(change: UpdateNoticeState.() -> UpdateNoticeState) {
        updates.saveNoticeState(updates.noticeState().change())
        _release.value = null
    }
}
