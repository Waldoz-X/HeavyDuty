package com.example.heavyduty.feature.profile.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.example.heavyduty.core.common.R
import com.example.heavyduty.core.ui.components.HdExerciseMediaCredit

private const val CATALOG_URL = "https://github.com/hasaneyldrm/exercises-dataset"
private const val BODY_MAP_URL = "https://github.com/melihcolpan/MuscleMap"

/** Third-party content the app shows, with the credit each one's terms ask for (see NOTICE.md). */
@Composable
internal fun CreditsCard(modifier: Modifier = Modifier) {
    SettingCard(stringResource(R.string.profile_credits), stringResource(R.string.profile_credits_hint), modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column {
                Text(
                    text = stringResource(R.string.profile_credits_media),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                HdExerciseMediaCredit()
            }
            CreditLine(label = stringResource(R.string.profile_credits_catalog), linkText = "exercises-dataset", url = CATALOG_URL)
            CreditLine(label = stringResource(R.string.profile_credits_body_map), linkText = "MuscleMap", url = BODY_MAP_URL)
        }
    }
}

/** "label: linkText", the link opening [url]. */
@Composable
private fun CreditLine(label: String, linkText: String, url: String, modifier: Modifier = Modifier) {
    val linkColor = MaterialTheme.colorScheme.primary
    val text = remember(label, linkText, url, linkColor) {
        buildAnnotatedString {
            append(label)
            append(": ")
            withLink(LinkAnnotation.Url(url, TextLinkStyles(SpanStyle(color = linkColor)))) { append(linkText) }
            append(" (MIT)")
        }
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
    )
}
