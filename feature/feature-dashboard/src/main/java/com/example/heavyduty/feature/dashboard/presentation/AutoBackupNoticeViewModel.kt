package com.example.heavyduty.feature.dashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.heavyduty.core.domain.model.BackupFailureReason
import com.example.heavyduty.core.domain.model.BackupFolderException
import com.example.heavyduty.core.domain.model.Clock
import com.example.heavyduty.core.domain.model.WorkoutStatus
import com.example.heavyduty.core.domain.model.enableAutoBackup
import com.example.heavyduty.core.domain.model.shouldSuggestAutoBackup
import com.example.heavyduty.core.domain.model.showBackupFailureNotice
import com.example.heavyduty.core.domain.repository.AutoBackupRepository
import com.example.heavyduty.core.domain.repository.BackupFolder
import com.example.heavyduty.core.domain.repository.BackupRepository
import com.example.heavyduty.core.domain.repository.TrainingHistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Home's word about the automatic backup: a copy that failed, or — once — a nudge to turn it on. */
@HiltViewModel
class AutoBackupNoticeViewModel @Inject constructor(
    private val autoBackups: AutoBackupRepository,
    private val folder: BackupFolder,
    private val backups: BackupRepository,
    history: TrainingHistoryRepository,
    private val clock: Clock
) : ViewModel() {

    private val finishedWorkouts = history.getAllSessions().map { sessions -> sessions.count { it.status == WorkoutStatus.COMPLETED } }

    /** What to show; null shows nothing. A failure comes before the suggestion. */
    val notice: StateFlow<AutoBackupNotice?> = combine(autoBackups.state, finishedWorkouts) { state, workouts ->
        when {
            showBackupFailureNotice(state) -> state.lastFailure?.let { AutoBackupNotice.Failed(it.reason) }
            shouldSuggestAutoBackup(workouts, state) -> AutoBackupNotice.Suggest
            else -> null
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** A folder from the picker ("Activar" or "Elegir carpeta"); null = backed out. */
    fun onFolderChosen(folderUri: String?) {
        folderUri ?: return
        viewModelScope.launch {
            try {
                enableAutoBackup(folderUri, backups, folder, autoBackups, clock, ZoneId.systemDefault())
            } catch (_: BackupFolderException) {
                // Nothing changed: the card stays, so they can pick another folder.
            }
        }
    }

    fun onCloseFailure() = viewModelScope.launch { autoBackups.update { it.copy(failureNoticeDismissed = true) } }

    fun onNotNow() = viewModelScope.launch { autoBackups.update { it.copy(suggestionDismissed = true) } }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

sealed interface AutoBackupNotice {
    data class Failed(val reason: BackupFailureReason) : AutoBackupNotice
    data object Suggest : AutoBackupNotice
}
