package com.example.heavyduty.feature.profile.presentation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.heavyduty.core.common.R
import com.example.heavyduty.core.ui.components.HdTextButton
import com.example.heavyduty.core.ui.components.HdTonalButton
import com.example.heavyduty.core.ui.labelResId
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** "Copia automática" in Profile: the folder, the last copy, what went wrong, and the controls. */
@Composable
internal fun AutoBackupSection(modifier: Modifier = Modifier, viewModel: AutoBackupViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        viewModel.onFolderChosen(uri?.toString())
    }
    AutoBackupContent(
        uiState = uiState,
        onPickFolder = { pickFolder.launch(null) },
        onBackupNow = viewModel::onBackupNow,
        onDisable = viewModel::onDisable,
        modifier = modifier
    )
}

@Composable
internal fun AutoBackupContent(
    uiState: AutoBackupUiState,
    onPickFolder: () -> Unit,
    onBackupNow: () -> Unit,
    onDisable: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state = uiState.state
    SettingCard(stringResource(R.string.auto_backup_title), stringResource(R.string.auto_backup_hint), modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (!state.isEnabled) {
                HdTonalButton(
                    text = stringResource(R.string.auto_backup_enable),
                    onClick = onPickFolder,
                    icon = Icons.Default.Backup,
                    enabled = !uiState.isWorking
                )
            } else {
                Info(stringResource(R.string.auto_backup_folder, state.folderName.orEmpty()))
                Info(
                    state.lastSuccessAt?.let { stringResource(R.string.auto_backup_last, formatDateTime(it)) }
                        ?: stringResource(R.string.auto_backup_none)
                )
                uiState.overdueDays?.let { days ->
                    Text(
                        text = stringResource(R.string.auto_backup_overdue, days),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    HdTextButton(stringResource(R.string.auto_backup_now), onClick = onBackupNow, enabled = !uiState.isWorking)
                    HdTextButton(stringResource(R.string.auto_backup_change), onClick = onPickFolder, enabled = !uiState.isWorking)
                    HdTextButton(stringResource(R.string.auto_backup_disable), onClick = onDisable, enabled = !uiState.isWorking)
                }
            }
            (uiState.pickFailure ?: state.lastFailure?.reason)?.let { reason ->
                Text(
                    text = stringResource(R.string.auto_backup_failed, stringResource(reason.labelResId)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                if (state.isEnabled) HdTextButton(stringResource(R.string.auto_backup_choose), onClick = onPickFolder)
            }
            if (uiState.isWorking) Info(stringResource(R.string.profile_processing))
            Info(stringResource(R.string.auto_backup_unencrypted))
        }
    }
}

@Composable
private fun Info(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private fun formatDateTime(millis: Long): String = DateTimeFormatter.ofLocalizedDateTime(
    FormatStyle.MEDIUM,
    FormatStyle.SHORT
).format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
