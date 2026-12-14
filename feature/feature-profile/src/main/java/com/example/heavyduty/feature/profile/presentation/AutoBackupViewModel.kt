package com.example.heavyduty.feature.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.heavyduty.core.domain.model.AutoBackupState
import com.example.heavyduty.core.domain.model.BackupFailureReason
import com.example.heavyduty.core.domain.model.BackupFolderException
import com.example.heavyduty.core.domain.model.Clock
import com.example.heavyduty.core.domain.model.disableAutoBackup
import com.example.heavyduty.core.domain.model.enableAutoBackup
import com.example.heavyduty.core.domain.model.overdueDays
import com.example.heavyduty.core.domain.model.runAutoBackup
import com.example.heavyduty.core.domain.repository.AutoBackupRepository
import com.example.heavyduty.core.domain.repository.BackupFolder
import com.example.heavyduty.core.domain.repository.BackupRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Profile's "Copia automática": turn it on with a folder, back up now, change folder, turn off. */
@HiltViewModel
class AutoBackupViewModel @Inject constructor(
    private val autoBackups: AutoBackupRepository,
    private val folder: BackupFolder,
    private val backups: BackupRepository,
    private val clock: Clock
) : ViewModel() {

    private val working = MutableStateFlow(false)

    /** A folder that couldn't be used right when it was chosen (nothing was changed then). */
    private val pickFailure = MutableStateFlow<BackupFailureReason?>(null)

    val uiState: StateFlow<AutoBackupUiState> = combine(autoBackups.state, working, pickFailure) { state, busy, failure ->
        AutoBackupUiState(state = state, isWorking = busy, pickFailure = failure, overdueDays = overdueDays(clock.nowMillis(), state))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AutoBackupUiState())

    /** The folder picker's answer; null when the user backed out — then nothing changes. */
    fun onFolderChosen(folderUri: String?) {
        folderUri ?: return
        work {
            try {
                enableAutoBackup(folderUri, backups, folder, autoBackups, clock, ZoneId.systemDefault())
            } catch (e: BackupFolderException) {
                pickFailure.value = e.reason
            }
        }
    }

    fun onBackupNow() = work { runAutoBackup(backups, folder, autoBackups, clock, ZoneId.systemDefault(), force = true) }

    fun onDisable() = work { disableAutoBackup(folder, autoBackups) }

    private fun work(block: suspend () -> Unit) {
        if (working.value) return
        working.value = true
        pickFailure.value = null
        viewModelScope.launch {
            try {
                block()
            } finally {
                working.value = false
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

data class AutoBackupUiState(
    val state: AutoBackupState = AutoBackupState(),
    val isWorking: Boolean = false,
    val pickFailure: BackupFailureReason? = null,
    /** Days without a good copy once it's overdue (see overdueDays); null when it's fine. */
    val overdueDays: Int? = null
)
