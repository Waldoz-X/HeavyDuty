package com.example.heavyduty.feature.profile.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.heavyduty.core.common.R
import com.example.heavyduty.core.ui.components.HdTonalButton
import com.example.heavyduty.core.ui.share.shareText

/** "¿Algo no funciona o tienes una idea?" in Profile: a comment through the share sheet. */
@Composable
internal fun FeedbackSection(modifier: Modifier = Modifier, viewModel: FeedbackViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val chooserTitle = stringResource(R.string.share_with)
    val subject = stringResource(R.string.feedback_subject)
    val body = stringResource(R.string.feedback_body, viewModel.appSummary)
    SettingCard(stringResource(R.string.feedback_title), stringResource(R.string.feedback_hint), modifier) {
        HdTonalButton(
            text = stringResource(R.string.feedback_send),
            onClick = { context.shareText(chooserTitle, subject, body) },
            icon = Icons.AutoMirrored.Filled.Send
        )
    }
}
