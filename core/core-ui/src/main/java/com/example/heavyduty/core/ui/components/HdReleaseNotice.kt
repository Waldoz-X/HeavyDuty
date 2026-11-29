package com.example.heavyduty.core.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.heavyduty.core.common.R
import com.example.heavyduty.core.domain.model.AppRelease
import com.example.heavyduty.core.domain.model.safeDownloadUrl

/**
 * A newer version: its number, what it brings — as plain text, never links — and "Download".
 * Home and Profile both show it the same way.
 */
@Composable
fun HdReleaseNotice(release: AppRelease, onDownload: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.update_available_title, release.version.toString()),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (release.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = release.notes,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = NOTES_MAX_LINES,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        HdButton(
            text = stringResource(R.string.update_download),
            onClick = onDownload,
            icon = Icons.Default.Download,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Opens [release]'s download in the browser — only when it's the app's own repository, checked
 * again here so nothing else can ever be opened. False when there's no browser to open it.
 */
fun Context.openReleaseDownload(release: AppRelease): Boolean {
    val url = safeDownloadUrl(release.downloadUrl) ?: return false
    return try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

private const val NOTES_MAX_LINES = 4
