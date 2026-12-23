package com.example.heavyduty.core.domain.model

import java.time.Instant

/** The app and the phone it runs on: what a crash report or a comment needs to be useful. */
data class AppInfo(
    val versionName: String,
    val versionCode: Long,
    val androidRelease: String,
    val sdk: Int,
    val manufacturer: String,
    val model: String
) {
    /** "HeavyDuty 0.2.4 (216) · Android 15 (API 35) · HONOR LGN-LX3" */
    val summary: String get() = "HeavyDuty $versionName ($versionCode) · Android $androidRelease (API $sdk) · $manufacturer $model"
}

/** A crash saved on the phone, waiting for the user to send or discard it. */
data class CrashReport(val at: Long, val text: String)

/**
 * The report for an app crash: the app, the phone, when, and where in the code — technical text for
 * whoever fixes it. Nothing of the user's data: their workouts never reach a stack trace. Release
 * builds are obfuscated; the build's mapping file turns the names back (tools/release.py keeps it).
 */
fun formatCrashReport(app: AppInfo, at: Long, threadName: String, error: Throwable): String {
    val trace = error.stackTraceToString().let { if (it.length > TRACE_MAX_CHARS) it.take(TRACE_MAX_CHARS) + "\n…" else it }
    return buildString {
        appendLine("HeavyDuty crash report")
        appendLine(app.summary)
        appendLine("Time: ${Instant.ofEpochMilli(at)}")
        appendLine("Thread: $threadName")
        appendLine()
        append(trace)
    }
}

private const val TRACE_MAX_CHARS = 12_000
