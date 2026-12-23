package com.example.heavyduty.core.domain.usecase

import com.example.heavyduty.core.domain.model.BackupAttention
import com.example.heavyduty.core.domain.model.Clock
import com.example.heavyduty.core.domain.model.WorkoutStatus
import com.example.heavyduty.core.domain.model.backupAttention
import com.example.heavyduty.core.domain.repository.AutoBackupRepository
import com.example.heavyduty.core.domain.repository.TrainingHistoryRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** What the backup has to say on Home right now (see backupAttention); null says nothing. */
class ObserveBackupAttentionUseCase @Inject constructor(
    private val autoBackups: AutoBackupRepository,
    private val history: TrainingHistoryRepository,
    private val clock: Clock
) {
    operator fun invoke(): Flow<BackupAttention?> {
        val finishedWorkouts = history.getAllSessions().map { sessions -> sessions.count { it.status == WorkoutStatus.COMPLETED } }
        return combine(autoBackups.state, finishedWorkouts) { state, workouts -> backupAttention(clock.nowMillis(), state, workouts) }
    }
}
