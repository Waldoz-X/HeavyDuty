package com.example.heavyduty.core.data.crash

import android.content.Context
import android.os.Build
import com.example.heavyduty.core.domain.model.AppInfo
import com.example.heavyduty.core.domain.model.Clock
import com.example.heavyduty.core.domain.model.CrashReport
import com.example.heavyduty.core.domain.model.formatCrashReport
import com.example.heavyduty.core.domain.repository.CrashReportRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The last crash as a text file in the app's private storage (no other app can read it, and it's
 * not in Android's backup). Only the latest is kept: one waiting report is enough to act on.
 */
@Singleton
class FileCrashReportStore internal constructor(private val directory: File, private val app: () -> AppInfo, private val clock: Clock) :
    CrashReportRepository {

    @Inject
    constructor(@ApplicationContext context: Context, clock: Clock) : this(File(context.filesDir, DIRECTORY), { context.appInfo() }, clock)

    private val file get() = File(directory, FILE_NAME)

    /**
     * Saves [error]'s report. Called by the crash handler while the app is going down: plain,
     * synchronous file writing, and never throws — a failure here must not hide the real crash.
     */
    fun record(threadName: String, error: Throwable) {
        runCatching {
            directory.mkdirs()
            file.writeText(formatCrashReport(app(), clock.nowMillis(), threadName, error))
        }
    }

    override suspend fun pending(): CrashReport? = withContext(Dispatchers.IO) {
        file.takeIf { it.exists() }?.let { CrashReport(at = it.lastModified(), text = it.readText()) }
    }

    override suspend fun discard() {
        withContext(Dispatchers.IO) { file.delete() }
    }

    override fun appInfo(): AppInfo = app()

    private companion object {
        const val DIRECTORY = "crash"
        const val FILE_NAME = "last-crash.txt"
    }
}

private fun Context.appInfo(): AppInfo {
    val info = runCatching { packageManager.getPackageInfo(packageName, 0) }.getOrNull()
    val code = when {
        info == null -> 0L

        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> info.longVersionCode

        else ->
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
    }
    return AppInfo(
        versionName = info?.versionName.orEmpty(),
        versionCode = code,
        androidRelease = Build.VERSION.RELEASE.orEmpty(),
        sdk = Build.VERSION.SDK_INT,
        manufacturer = Build.MANUFACTURER.orEmpty(),
        model = Build.MODEL.orEmpty()
    )
}
