package com.example.heavyduty.core.ui.share

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent

/**
 * Opens the share sheet with [text]: the user picks where it goes (WhatsApp to whoever shared the
 * app, an email…) and sees it before sending. False when no app can take it.
 */
fun Context.shareText(chooserTitle: String, subject: String, text: String): Boolean {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    return try {
        startActivity(Intent.createChooser(send, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
