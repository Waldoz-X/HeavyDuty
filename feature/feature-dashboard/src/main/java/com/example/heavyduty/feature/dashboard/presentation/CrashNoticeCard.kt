package com.example.heavyduty.feature.dashboard.presentation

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.heavyduty.core.common.R
import com.example.heavyduty.core.ui.components.HdCard
import com.example.heavyduty.core.ui.components.HdTextButton
import com.example.heavyduty.core.ui.share.shareText

/** After a crash: what happened and "Enviar reporte" through the share sheet; nothing otherwise. */
@Composable
internal fun CrashNoticeCard(modifier: Modifier = Modifier, viewModel: CrashNoticeViewModel = hiltViewModel()) {
    val report by viewModel.report.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val chooserTitle = stringResource(R.string.share_with)
    val subject = stringResource(R.string.crash_subject)
    report?.let {
        CrashNoticeContent(
            onSend = { if (context.shareText(chooserTitle, subject, it.text)) viewModel.onDone() },
            onDiscard = viewModel::onDone,
            modifier = modifier
        )
    }
}

@Composable
internal fun CrashNoticeContent(onSend: () -> Unit, onDiscard: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        HdCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.crash_notice_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )
            Text(
                text = stringResource(R.string.crash_notice_text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                HdTextButton(stringResource(R.string.crash_discard), onClick = onDiscard)
                HdTextButton(stringResource(R.string.crash_send), onClick = onSend)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
