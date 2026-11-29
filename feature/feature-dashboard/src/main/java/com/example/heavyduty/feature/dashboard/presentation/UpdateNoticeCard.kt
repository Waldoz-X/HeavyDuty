package com.example.heavyduty.feature.dashboard.presentation

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.heavyduty.core.common.R
import com.example.heavyduty.core.domain.model.AppRelease
import com.example.heavyduty.core.ui.components.HdCard
import com.example.heavyduty.core.ui.components.HdReleaseNotice
import com.example.heavyduty.core.ui.components.HdTextButton
import com.example.heavyduty.core.ui.components.openReleaseDownload

/** "A new version is out" under the greeting; takes no room when there's nothing to tell. */
@Composable
internal fun UpdateNoticeCard(modifier: Modifier = Modifier, viewModel: UpdateNoticeViewModel = hiltViewModel()) {
    val release by viewModel.release.collectAsStateWithLifecycle()
    release?.let { UpdateNoticeCardContent(it, onLater = viewModel::onLater, onSkip = viewModel::onSkip, modifier = modifier) }
}

@Composable
internal fun UpdateNoticeCardContent(release: AppRelease, onLater: () -> Unit, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val noBrowser = stringResource(R.string.update_no_browser)
    Column(modifier = modifier) {
        HdCard(modifier = Modifier.fillMaxWidth()) {
            HdReleaseNotice(release = release, onDownload = {
                if (!context.openReleaseDownload(release)) Toast.makeText(context, noBrowser, Toast.LENGTH_SHORT).show()
            })
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                HdTextButton(text = stringResource(R.string.update_later), onClick = onLater)
                HdTextButton(text = stringResource(R.string.update_skip), onClick = onSkip)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
