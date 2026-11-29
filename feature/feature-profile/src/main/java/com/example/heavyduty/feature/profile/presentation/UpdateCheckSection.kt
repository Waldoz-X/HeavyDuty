package com.example.heavyduty.feature.profile.presentation

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.heavyduty.core.common.R
import com.example.heavyduty.core.domain.model.UpdateCheck
import com.example.heavyduty.core.ui.components.HdCard
import com.example.heavyduty.core.ui.components.HdReleaseNotice
import com.example.heavyduty.core.ui.components.HdTextButton
import com.example.heavyduty.core.ui.components.openReleaseDownload

/** "Check for updates" under the version footer, and what it found. */
@Composable
internal fun UpdateCheckSection(modifier: Modifier = Modifier, viewModel: UpdateCheckViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    UpdateCheckContent(state = state, onCheck = viewModel::onCheck, modifier = modifier)
}

@Composable
internal fun UpdateCheckContent(state: UpdateCheckUiState, onCheck: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HdTextButton(text = stringResource(R.string.update_check), onClick = onCheck, enabled = !state.isChecking)
        when (val result = state.result) {
            is UpdateCheck.Found -> {
                val context = LocalContext.current
                val noBrowser = stringResource(R.string.update_no_browser)
                HdCard(modifier = Modifier.fillMaxWidth()) {
                    HdReleaseNotice(release = result.release, onDownload = {
                        if (!context.openReleaseDownload(result.release)) Toast.makeText(context, noBrowser, Toast.LENGTH_SHORT).show()
                    })
                }
            }

            UpdateCheck.UpToDate -> CheckMessage(stringResource(R.string.update_up_to_date))

            UpdateCheck.Unavailable -> CheckMessage(stringResource(R.string.update_unavailable))

            null -> Unit
        }
    }
}

@Composable
private fun CheckMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}
