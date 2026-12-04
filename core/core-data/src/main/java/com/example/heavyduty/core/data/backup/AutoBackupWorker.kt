package com.example.heavyduty.core.data.backup

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.heavyduty.core.domain.model.Clock
import com.example.heavyduty.core.domain.model.runAutoBackup
import com.example.heavyduty.core.domain.repository.AutoBackupRepository
import com.example.heavyduty.core.domain.repository.BackupFolder
import com.example.heavyduty.core.domain.repository.BackupRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Once a day, while the battery isn't low, checks whether a copy is due (weekly) and makes it.
 * WorkManager runs it without the app open, after a restart too, and catches up when the phone was
 * off on the day; daily checks also retry a failed copy the next day instead of a week later.
 */
class AutoBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val deps = EntryPointAccessors.fromApplication(applicationContext, AutoBackupDependencies::class.java)
        // A folder problem is remembered (and shown); success either way, so WorkManager doesn't
        // retry on its own — tomorrow's check does.
        runAutoBackup(deps.backups(), deps.folder(), deps.autoBackups(), deps.clock(), ZoneId.systemDefault(), force = false)
        return Result.success()
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AutoBackupDependencies {
    fun backups(): BackupRepository
    fun folder(): BackupFolder
    fun autoBackups(): AutoBackupRepository
    fun clock(): Clock
}

/** Starts and stops the daily check; starting again keeps the existing schedule. */
@Singleton
class AutoBackupSchedule @Inject constructor(@param:ApplicationContext private val context: Context) {

    fun start() {
        // The first check a day from now: turning the backup on already made a copy, and a
        // periodic job otherwise runs at once, racing it.
        val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(1, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun stop() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    private companion object {
        const val WORK_NAME = "auto_backup"
    }
}
