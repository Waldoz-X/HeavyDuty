package com.example.heavyduty.core.data.update

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.core.content.edit
import com.example.heavyduty.core.domain.model.AppRelease
import com.example.heavyduty.core.domain.model.AppVersion
import com.example.heavyduty.core.domain.model.InstalledApp
import com.example.heavyduty.core.domain.model.UpdateNoticeState
import com.example.heavyduty.core.domain.model.plainNotes
import com.example.heavyduty.core.domain.model.safeDownloadUrl
import com.example.heavyduty.core.domain.repository.UpdateRepository
import com.google.gson.JsonParser
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * New versions come from the app's public GitHub releases: one anonymous request — no token, no
 * cookies, no parameters — so nothing about the user travels. The notice's memory lives in plain
 * preferences on the phone, outside the backup.
 */
@Singleton
class GitHubUpdateRepository @Inject constructor(@param:ApplicationContext private val context: Context) : UpdateRepository {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override suspend fun latestRelease(): AppRelease? = withContext(Dispatchers.IO) {
        try {
            val connection = URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = CONNECT_TIMEOUT_MS
                connection.readTimeout = READ_TIMEOUT_MS
                connection.setRequestProperty("Accept", "application/vnd.github+json")
                connection.setRequestProperty("User-Agent", "HeavyDuty")
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
                parseLatestRelease(connection.inputStream.bufferedReader().use { it.readText() })
            } finally {
                connection.disconnect()
            }
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    override fun installedApp(): InstalledApp {
        val versionName = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
        val debuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        return InstalledApp(AppVersion.parse(versionName), isDebugBuild = debuggable)
    }

    override fun noticeState(): UpdateNoticeState {
        val found = AppVersion.parse(prefs.getString(KEY_FOUND_VERSION, null))?.let { version ->
            val url = safeDownloadUrl(prefs.getString(KEY_FOUND_URL, null)) ?: return@let null
            AppRelease(version, prefs.getString(KEY_FOUND_NOTES, null).orEmpty(), url)
        }
        return UpdateNoticeState(
            lastCheckAt = prefs.getLong(KEY_LAST_CHECK, 0L),
            snoozedUntil = prefs.getLong(KEY_SNOOZED_UNTIL, 0L),
            skippedVersion = AppVersion.parse(prefs.getString(KEY_SKIPPED, null)),
            lastFound = found
        )
    }

    override fun saveNoticeState(state: UpdateNoticeState) {
        prefs.edit {
            putLong(KEY_LAST_CHECK, state.lastCheckAt)
            putLong(KEY_SNOOZED_UNTIL, state.snoozedUntil)
            putString(KEY_SKIPPED, state.skippedVersion?.toString())
            putString(KEY_FOUND_VERSION, state.lastFound?.version?.toString())
            putString(KEY_FOUND_NOTES, state.lastFound?.notes)
            putString(KEY_FOUND_URL, state.lastFound?.downloadUrl)
        }
    }

    private companion object {
        const val LATEST_RELEASE_URL = "https://api.github.com/repos/Waldoz-X/HeavyDuty/releases/latest"
        const val CONNECT_TIMEOUT_MS = 5_000
        const val READ_TIMEOUT_MS = 10_000
        const val PREFS = "update_notice"
        const val KEY_LAST_CHECK = "lastCheckAt"
        const val KEY_SNOOZED_UNTIL = "snoozedUntil"
        const val KEY_SKIPPED = "skippedVersion"
        const val KEY_FOUND_VERSION = "foundVersion"
        const val KEY_FOUND_NOTES = "foundNotes"
        const val KEY_FOUND_URL = "foundUrl"
    }
}

/**
 * The release a GitHub "latest release" answer describes, or null when it isn't one the app can
 * offer: no readable vX.Y.Z tag, no HeavyDuty.apk, or a download outside the official repository.
 */
internal fun parseLatestRelease(json: String): AppRelease? = runCatching {
    val root = JsonParser.parseString(json).asJsonObject
    val version = AppVersion.parse(root.get("tag_name")?.takeIf { it.isJsonPrimitive }?.asString) ?: return null
    val apk = root.getAsJsonArray("assets")
        ?.map { it.asJsonObject }
        ?.firstOrNull { it.get("name")?.asString == APK_NAME }
        ?: return null
    val url = safeDownloadUrl(apk.get("browser_download_url")?.asString) ?: return null
    val notes = root.get("body")?.takeIf { it.isJsonPrimitive }?.asString
    AppRelease(version, plainNotes(notes), url)
}.getOrNull()

private const val APK_NAME = "HeavyDuty.apk"
