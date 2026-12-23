package com.example.heavyduty.feature.dashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.heavyduty.core.domain.model.BackupAttention
import com.example.heavyduty.core.domain.model.BackupFolderException
import com.example.heavyduty.core.domain.repository.AutoBackupRepository
import com.example.heavyduty.core.domain.usecase.EnableAutoBackupUseCase
import com.example.heavyduty.core.domain.usecase.ObserveBackupAttentionUseCase
import com.example.heavyduty.core.domain.usecase.RunAutoBackupUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Home's word about the automatic backup: a copy that failed or is overdue, or — once — a nudge to turn it on. */
@HiltViewModel
class AutoBackupNoticeViewModel @Inject constructor(
    private val autoBackups: AutoBackupRepository,
    observeBackupAttention: ObserveBackupAttentionUseCase,
    private val enableAutoBackup: EnableAutoBackupUseCase,
    private val runAutoBackup: RunAutoBackupUseCase
) : ViewModel() {

    /** What to show; null shows nothing. Recomputed whenever Home comes back into view. */
    val notice: StateFlow<BackupAttention?> =
        observeBackupAttention().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** A folder from the picker ("Activar" or "Elegir carpeta"); null = backed out. */
    fun onFolderChosen(folderUri: String?) {
        folderUri ?: return
        viewModelScope.launch {
            try {
                enableAutoBackup(folderUri)
            } catch (_: BackupFolderException) {
                // Nothing changed: the card stays, so they can pick another folder.
            }
        }
    }

    /** An overdue copy, made now from the card. */
    fun onBackupNow() = viewModelScope.launch { runAutoBackup(force = true) }

    fun onCloseProblem() = viewModelScope.launch { autoBackups.update { it.copy(failureNoticeDismissed = true) } }

    fun onNotNow() = viewModelScope.launch { autoBackups.update { it.copy(suggestionDismissed = true) } }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
