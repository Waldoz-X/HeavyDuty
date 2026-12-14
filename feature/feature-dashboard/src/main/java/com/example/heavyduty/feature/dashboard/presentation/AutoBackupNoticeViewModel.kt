package com.example.heavyduty.feature.dashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.heavyduty.core.domain.model.BackupAttention
import com.example.heavyduty.core.domain.model.BackupFolderException
import com.example.heavyduty.core.domain.model.Clock
import com.example.heavyduty.core.domain.model.WorkoutStatus
import com.example.heavyduty.core.domain.model.backupAttention
import com.example.heavyduty.core.domain.model.enableAutoBackup
import com.example.heavyduty.core.domain.model.runAutoBackup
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

/** Home's word about the automatic backup: a copy that failed or is overdue, or — once — a nudge to turn it on. */
@HiltViewModel
class AutoBackupNoticeViewModel @Inject constructor(
    private val autoBackups: AutoBackupRepository,
    private val folder: BackupFolder,
    private val backups: BackupRepository,
    history: TrainingHistoryRepository,
    private val clock: Clock
) : ViewModel() {

    private val finishedWorkouts = history.getAllSessions().map { sessions -> sessions.count { it.status == WorkoutStatus.COMPLETED } }

    /** What to show (see backupAttention); null shows nothing. */
    val notice: StateFlow<BackupAttention?> = combine(autoBackups.state, finishedWorkouts) { state, workouts ->
        backupAttention(clock.nowMillis(), state, workouts)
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

    /** An overdue copy, made now from the card. */
    fun onBackupNow() = viewModelScope.launch {
        runAutoBackup(backups, folder, autoBackups, clock, ZoneId.systemDefault(), force = true)
    }

    fun onCloseProblem() = viewModelScope.launch { autoBackups.update { it.copy(failureNoticeDismissed = true) } }

    fun onNotNow() = viewModelScope.launch { autoBackups.update { it.copy(suggestionDismissed = true) } }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
