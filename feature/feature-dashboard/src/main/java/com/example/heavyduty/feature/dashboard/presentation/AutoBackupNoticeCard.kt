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
import com.example.heavyduty.core.ui.components.HdCard
import com.example.heavyduty.core.ui.components.HdTextButton
import com.example.heavyduty.core.ui.labelResId

/** A failed backup or the one-time suggestion, under the greeting; no room taken otherwise. */
@Composable
internal fun AutoBackupNoticeCard(modifier: Modifier = Modifier, viewModel: AutoBackupNoticeViewModel = hiltViewModel()) {
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        viewModel.onFolderChosen(uri?.toString())
    }
    notice?.let {
        AutoBackupNoticeContent(
            notice = it,
            onPickFolder = { pickFolder.launch(null) },
            onClose = { viewModel.onCloseFailure() },
            onNotNow = { viewModel.onNotNow() },
            modifier = modifier
        )
    }
}

@Composable
internal fun AutoBackupNoticeContent(
    notice: AutoBackupNotice,
    onPickFolder: () -> Unit,
    onClose: () -> Unit,
    onNotNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        HdCard(modifier = Modifier.fillMaxWidth()) {
            when (notice) {
                is AutoBackupNotice.Failed -> {
                    Text(
                        text = stringResource(R.string.auto_backup_notice_failed),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = stringResource(notice.reason.labelResId),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AutoBackupNotice.Suggest -> Text(
                    text = stringResource(R.string.auto_backup_suggest),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (notice is AutoBackupNotice.Failed) {
                    HdTextButton(stringResource(R.string.auto_backup_close), onClick = onClose)
                    HdTextButton(stringResource(R.string.auto_backup_choose), onClick = onPickFolder)
                } else {
                    HdTextButton(stringResource(R.string.auto_backup_not_now), onClick = onNotNow)
                    HdTextButton(stringResource(R.string.auto_backup_suggest_enable), onClick = onPickFolder)
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
