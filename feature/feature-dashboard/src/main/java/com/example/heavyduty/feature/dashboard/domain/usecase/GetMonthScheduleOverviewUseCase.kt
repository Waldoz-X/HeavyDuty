package com.example.heavyduty.feature.dashboard.domain.usecase

import com.example.heavyduty.core.domain.model.Clock
import com.example.heavyduty.core.domain.model.observeMonthPlan
import com.example.heavyduty.core.domain.repository.CalendarRepository
import com.example.heavyduty.core.domain.repository.RoutineRepository
import com.example.heavyduty.core.domain.repository.TrainingHistoryRepository
import com.example.heavyduty.feature.dashboard.domain.model.MonthOverview
import com.example.heavyduty.feature.dashboard.domain.model.toUi
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The home screen's month: every date a month view of [month] shows — with the same rules as the
 * week strip (core-domain's observeMonthPlan) — and the workouts finished on each.
 */
class GetMonthScheduleOverviewUseCase @Inject constructor(
    private val calendarRepository: CalendarRepository,
    private val routineRepository: RoutineRepository,
    private val trainingHistoryRepository: TrainingHistoryRepository,
    private val clock: Clock
) {
    operator fun invoke(month: YearMonth, zone: ZoneId = ZoneId.systemDefault()): Flow<MonthOverview> =
        observeMonthPlan(month, calendarRepository, routineRepository, trainingHistoryRepository, clock, zone).map { plan ->
            val locale = Locale.getDefault()
            MonthOverview(
                month = plan.month,
                today = plan.today,
                days = plan.days.mapValues { (date, day) -> day.toUi(date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale).take(2)) },
                workoutsByDate = plan.workoutsByDate
            )
        }
}
