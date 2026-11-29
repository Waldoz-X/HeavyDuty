package com.example.heavyduty.core.domain.model

import com.example.heavyduty.core.domain.repository.UpdateRepository
import java.net.URI

/** A published version number, "vX.Y.Z": compared number by number, so 0.10.0 is newer than 0.9.0. */
data class AppVersion(val major: Int, val minor: Int, val patch: Int) : Comparable<AppVersion> {
    override fun compareTo(other: AppVersion): Int = compareValuesBy(this, other, { it.major }, { it.minor }, { it.patch })

    override fun toString() = "$major.$minor.$patch"

    companion object {
        /** "v0.2.1", "0.2.1" or "0.2.1-beta" → 0.2.1; anything else → null. */
        fun parse(text: String?): AppVersion? {
            val numbers = text?.trim()?.removePrefix("v")?.substringBefore('-')?.split('.') ?: return null
            if (numbers.size != VERSION_PARTS) return null
            val (major, minor, patch) = numbers.map { it.toIntOrNull()?.takeIf { n -> n >= 0 } ?: return null }
            return AppVersion(major, minor, patch)
        }
    }
}

/** A published version: its number, what it brings (plain text) and where to download it. */
data class AppRelease(val version: AppVersion, val notes: String, val downloadUrl: String)

/** The installed app: its version and whether it's the owner's debug build. */
data class InstalledApp(val version: AppVersion?, val isDebugBuild: Boolean)

/** What the notice remembers between checks; kept on the phone only. */
data class UpdateNoticeState(
    val lastCheckAt: Long = 0L,
    val snoozedUntil: Long = 0L,
    val skippedVersion: AppVersion? = null,
    val lastFound: AppRelease? = null
)

/** What a check found. */
sealed interface UpdateCheck {
    data class Found(val release: AppRelease) : UpdateCheck
    data object UpToDate : UpdateCheck
    data object Unavailable : UpdateCheck
}

/**
 * [url] when it's a download from the app's own repository on GitHub — https, github.com, under
 * /Waldoz-X/HeavyDuty/releases/download/ — else null. Whatever a tampered answer says, the app
 * never sends anyone to download an APK from anywhere else.
 */
fun safeDownloadUrl(url: String?): String? {
    val uri = runCatching { URI(url ?: return null) }.getOrNull() ?: return null
    val official = uri.scheme == "https" && uri.host == OFFICIAL_HOST && uri.port == -1 &&
        uri.rawPath?.startsWith(OFFICIAL_DOWNLOAD_PATH) == true && uri.rawQuery == null && uri.rawFragment == null
    return url.takeIf { official }
}

/**
 * A release's notes as plain text for the notice: markdown marks dropped, links shown as their
 * text, at most [maxLength] characters. Nothing in them is ever turned into a link or an action.
 */
fun plainNotes(markdown: String?, maxLength: Int = NOTES_MAX_LENGTH): String {
    val text = markdown.orEmpty()
        .replace(Regex("""\[([^\]]*)]\([^)]*\)"""), "$1")
        .replace(Regex("""[*_`#>]"""), "")
        .lines()
        .map { it.trim().removePrefix("- ").trim() }
        .filter { it.isNotEmpty() }
        .joinToString("\n")
    return if (text.length <= maxLength) text else text.take(maxLength - 1).trimEnd() + "…"
}

/** Whether the automatic check is due: never on the debug build, at most once every 24 h. */
fun shouldCheckNow(now: Long, state: UpdateNoticeState, installed: InstalledApp): Boolean =
    !installed.isDebugBuild && now - state.lastCheckAt >= CHECK_INTERVAL_MS

/** The release to tell about now: newer than the installed one, not snoozed, not skipped. */
fun noticeToShow(state: UpdateNoticeState, installed: InstalledApp, now: Long): AppRelease? {
    val found = state.lastFound ?: return null
    val current = installed.version ?: return null
    return found.takeIf { it.version > current && now >= state.snoozedUntil && it.version != state.skippedVersion }
}

/**
 * Checks for a newer version and remembers what it found. [manual] (from Profile) asks right now,
 * whatever the daily limit or a skipped version; the automatic one respects both and keeps quiet
 * when it can't check.
 */
suspend fun checkForUpdate(repository: UpdateRepository, now: Long, manual: Boolean): UpdateCheck {
    val installed = repository.installedApp()
    val state = repository.noticeState()
    if (!manual && !shouldCheckNow(now, state, installed)) {
        return noticeToShow(state, installed, now)?.let { UpdateCheck.Found(it) } ?: UpdateCheck.UpToDate
    }
    val latest = repository.latestRelease() ?: return UpdateCheck.Unavailable
    repository.saveNoticeState(state.copy(lastCheckAt = now, lastFound = latest))
    val current = installed.version ?: return UpdateCheck.Unavailable
    return when {
        latest.version <= current -> UpdateCheck.UpToDate
        manual -> UpdateCheck.Found(latest)
        else -> noticeToShow(state.copy(lastFound = latest), installed, now)?.let { UpdateCheck.Found(it) } ?: UpdateCheck.UpToDate
    }
}

/** "Later": the notice stays away for [SNOOZE_MS]. */
fun UpdateNoticeState.snoozed(now: Long) = copy(snoozedUntil = now + SNOOZE_MS)

/** "Skip this version": no notice for [version] — only for a newer one. */
fun UpdateNoticeState.skipping(version: AppVersion) = copy(skippedVersion = version)

private const val VERSION_PARTS = 3
private const val NOTES_MAX_LENGTH = 400
private const val OFFICIAL_HOST = "github.com"
private const val OFFICIAL_DOWNLOAD_PATH = "/Waldoz-X/HeavyDuty/releases/download/"
private const val HOURS_PER_DAY = 24L
private const val MS_PER_HOUR = 3_600_000L
private const val SNOOZE_DAYS = 3L
const val CHECK_INTERVAL_MS = HOURS_PER_DAY * MS_PER_HOUR
const val SNOOZE_MS = SNOOZE_DAYS * HOURS_PER_DAY * MS_PER_HOUR
