package com.example.heavyduty.feature.calendar.domain.usecase

import com.example.heavyduty.core.domain.model.Clock
import com.example.heavyduty.core.domain.model.MonthPlan
import com.example.heavyduty.core.domain.model.observeMonthPlan
import com.example.heavyduty.core.domain.repository.CalendarRepository
import com.example.heavyduty.core.domain.repository.RoutineRepository
import com.example.heavyduty.core.domain.repository.TrainingHistoryRepository
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/** The Calendar screen's month: the weekly plan laid over [month]'s real dates, and what was trained. */
class GetMonthPlanUseCase @Inject constructor(
    private val calendarRepository: CalendarRepository,
    private val routineRepository: RoutineRepository,
    private val trainingHistoryRepository: TrainingHistoryRepository,
    private val clock: Clock
) {
    operator fun invoke(month: YearMonth): Flow<MonthPlan> =
        observeMonthPlan(month, calendarRepository, routineRepository, trainingHistoryRepository, clock)
}
