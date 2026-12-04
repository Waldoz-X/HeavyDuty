package com.example.heavyduty.feature.dashboard.presentation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.heavyduty.core.common.R
import com.example.heavyduty.core.domain.model.BackupAttention
import com.example.heavyduty.core.ui.components.HdCard
import com.example.heavyduty.core.ui.components.HdTextButton
import com.example.heavyduty.core.ui.labelResId

/** A failed or overdue backup, or the one-time suggestion, under the greeting; no room taken otherwise. */
@Composable
internal fun AutoBackupNoticeCard(modifier: Modifier = Modifier, viewModel: AutoBackupNoticeViewModel = hiltViewModel()) {
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        viewModel.onFolderChosen(uri?.toString())
    }
    notice?.let {
        AutoBackupNoticeContent(
            notice = it,
            actions = AutoBackupNoticeActions(
                pickFolder = { pickFolder.launch(null) },
                backupNow = { viewModel.onBackupNow() },
                close = { viewModel.onCloseProblem() },
                notNow = { viewModel.onNotNow() }
            ),
            modifier = modifier
        )
    }
}

/** What the card's buttons do. */
internal class AutoBackupNoticeActions(val pickFolder: () -> Unit, val backupNow: () -> Unit, val close: () -> Unit, val notNow: () -> Unit)

@Composable
internal fun AutoBackupNoticeContent(notice: BackupAttention, actions: AutoBackupNoticeActions, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        HdCard(modifier = Modifier.fillMaxWidth()) {
            when (notice) {
                is BackupAttention.Failed -> Problem(
                    title = stringResource(R.string.auto_backup_notice_failed),
                    detail = stringResource(notice.reason.labelResId)
                )

                is BackupAttention.Overdue -> Problem(
                    title = stringResource(R.string.auto_backup_overdue, notice.days),
                    detail = stringResource(R.string.auto_backup_overdue_hint)
                )

                BackupAttention.Suggest -> Text(
                    text = stringResource(R.string.auto_backup_suggest),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                when (notice) {
                    is BackupAttention.Failed -> {
                        HdTextButton(stringResource(R.string.auto_backup_close), onClick = actions.close)
                        HdTextButton(stringResource(R.string.auto_backup_choose), onClick = actions.pickFolder)
                    }

                    is BackupAttention.Overdue -> {
                        HdTextButton(stringResource(R.string.auto_backup_close), onClick = actions.close)
                        HdTextButton(stringResource(R.string.auto_backup_now), onClick = actions.backupNow)
                    }

                    BackupAttention.Suggest -> {
                        HdTextButton(stringResource(R.string.auto_backup_not_now), onClick = actions.notNow)
                        HdTextButton(stringResource(R.string.auto_backup_suggest_enable), onClick = actions.pickFolder)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun Problem(title: String, detail: String) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.error
        )
        Text(text = detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
