package com.example.heavyduty.core.domain.model

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoBackupTest {

    private val now = 1_800_000_000_000
    private val on = AutoBackupState(folderUri = "content://tree/Respaldos")

    @Test
    fun `a copy is due weekly, at once the first time, never without a folder`() {
        assertTrue(isBackupDue(now, on))
        assertFalse(isBackupDue(now, on.copy(lastSuccessAt = now - BACKUP_INTERVAL_MS + 1)))
        assertTrue(isBackupDue(now, on.copy(lastSuccessAt = now - BACKUP_INTERVAL_MS)))
        assertFalse(isBackupDue(now, AutoBackupState()))
    }

    @Test
    fun `file names carry the date and are recognised exactly`() {
        val name = backupFileName(LocalDateTime.of(2026, 12, 1, 9, 30, 15))

        assertEquals("HeavyDuty-respaldo-2026-12-01-093015.json", name)
        assertTrue(isAutoBackupFile(name))
        assertFalse(isAutoBackupFile("heavyduty_backup_2026-12-01.json"))
        assertTrue(isAutoBackupFile("HeavyDuty-respaldo-2026-12-01-093015 (1).json"))
        assertFalse(isAutoBackupFile("HeavyDuty-respaldo-2026-12-01-093015 copia.json"))
        assertFalse(isAutoBackupFile("mis-notas.txt"))
    }

    @Test
    fun `the cleanup keeps the five newest copies and never touches other files`() {
        val copies = (1..7).map { backupFileName(LocalDateTime.of(2026, 11, it, 8, 0)) }
        val others = listOf("heavyduty_backup_2026-11-01.json", "foto.jpg")

        val deleted = backupsToDelete((copies + others).shuffled())

        assertEquals(copies.take(2).toSet(), deleted.toSet())
        assertTrue(backupsToDelete(copies.take(5) + others).isEmpty())
    }

    @Test
    fun `home suggests the backup once, after three workouts, only while it's off`() {
        assertFalse(shouldSuggestAutoBackup(2, AutoBackupState()))
        assertTrue(shouldSuggestAutoBackup(3, AutoBackupState()))
        assertFalse(shouldSuggestAutoBackup(10, AutoBackupState(suggestionDismissed = true)))
        assertFalse(shouldSuggestAutoBackup(10, on))
    }

    @Test
    fun `home shows a failure, then an overdue copy, then the suggestion`() {
        val failed = on.copy(lastFailure = BackupFailure(now, BackupFailureReason.NO_PERMISSION), lastSuccessAt = now)

        assertEquals(BackupAttention.Failed(BackupFailureReason.NO_PERMISSION), backupAttention(now, failed, 0))
        assertEquals(null, backupAttention(now, failed.copy(failureNoticeDismissed = true), 0))
        assertEquals(null, backupAttention(now, on.copy(lastSuccessAt = now), 5))
        assertEquals(BackupAttention.Suggest, backupAttention(now, AutoBackupState(), 5))
    }

    @Test
    fun `a copy that hasn't happened in ten days is overdue`() {
        val nineDays = on.copy(lastSuccessAt = now - OVERDUE_AFTER_MS + 1)
        val twelveDays = on.copy(lastSuccessAt = now - 12 * 86_400_000L)

        assertEquals(null, overdueDays(now, nineDays))
        assertEquals(12, overdueDays(now, twelveDays))
        assertEquals(BackupAttention.Overdue(12), backupAttention(now, twelveDays, 0))
        assertEquals(null, overdueDays(now, twelveDays.copy(folderUri = null)))
        assertEquals(null, backupAttention(now, twelveDays.copy(failureNoticeDismissed = true), 0))
    }
}
