package com.example.heavyduty.feature.dashboard.presentation

import com.example.heavyduty.core.domain.model.AutoBackupState
import com.example.heavyduty.core.domain.model.BackupAttention
import com.example.heavyduty.core.domain.model.BackupFailure
import com.example.heavyduty.core.domain.model.BackupFailureReason
import com.example.heavyduty.core.domain.model.WorkoutSession
import com.example.heavyduty.core.domain.model.WorkoutStatus
import com.example.heavyduty.core.domain.usecase.EnableAutoBackupUseCase
import com.example.heavyduty.core.domain.usecase.ObserveBackupAttentionUseCase
import com.example.heavyduty.core.domain.usecase.RunAutoBackupUseCase
import com.example.heavyduty.core.testing.FakeAutoBackupRepository
import com.example.heavyduty.core.testing.FakeBackupFolder
import com.example.heavyduty.core.testing.FakeBackupRepository
import com.example.heavyduty.core.testing.FakeClock
import com.example.heavyduty.core.testing.FakeTrainingHistoryRepository
import com.example.heavyduty.core.testing.MainDispatcherRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/** Home's backup card: the failure first, the suggestion once, both gone when dismissed. */
class AutoBackupNoticeTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val autoBackups = FakeAutoBackupRepository()
    private val clock = FakeClock(1_800_000_000_000)

    private fun workouts(n: Int) = (1..n).map {
        WorkoutSession(id = it.toLong(), startTime = it * 1_000L, status = WorkoutStatus.COMPLETED)
    }

    private fun notice(finished: Int, act: AutoBackupNoticeViewModel.() -> Unit = {}): BackupAttention? {
        val folder = FakeBackupFolder()
        val run = RunAutoBackupUseCase(FakeBackupRepository(), folder, autoBackups, clock)
        val viewModel = AutoBackupNoticeViewModel(
            autoBackups,
            ObserveBackupAttentionUseCase(autoBackups, FakeTrainingHistoryRepository(workouts(finished)), clock),
            EnableAutoBackupUseCase(folder, autoBackups, run),
            run
        )
        val screen = CoroutineScope(mainDispatcherRule.testDispatcher).launch { viewModel.notice.collect {} }
        viewModel.act()
        return viewModel.notice.value.also { screen.cancel() }
    }

    @Test
    fun theSuggestionWaitsForThreeWorkoutsAndGoesForGood() {
        assertNull(notice(2))
        assertEquals(BackupAttention.Suggest, notice(3))
        assertNull(notice(3) { onNotNow() })
        assertNull(notice(10))
    }

    @Test
    fun aFailureShowsBeforeTheSuggestionUntilClosed() {
        autoBackups.state.value = AutoBackupState(
            folderUri = "content://tree/Respaldos",
            lastFailure = BackupFailure(clock.now, BackupFailureReason.FOLDER_MISSING)
        )

        assertEquals(BackupAttention.Failed(BackupFailureReason.FOLDER_MISSING), notice(5))
        assertNull(notice(5) { onCloseProblem() })
    }

    @Test
    fun pickingAFolderFromHomeTurnsItOnAndClearsTheCard() {
        assertNull(notice(3) { onFolderChosen("content://tree/Respaldos") })
        assertEquals("content://tree/Respaldos", autoBackups.state.value.folderUri)
    }

    @Test
    fun anOverdueCopyShowsAndBackingUpNowClearsIt() {
        autoBackups.state.value = AutoBackupState(folderUri = "content://tree/Respaldos", lastSuccessAt = clock.now - 12 * 86_400_000L)

        assertEquals(BackupAttention.Overdue(12), notice(5))
        assertNull(notice(5) { onBackupNow() })
        assertEquals(clock.now, autoBackups.state.value.lastSuccessAt)
    }
}
