package com.example.heavyduty.feature.dashboard.domain.usecase

import com.example.heavyduty.core.domain.model.Clock
import com.example.heavyduty.core.domain.model.WorkoutStatus
import com.example.heavyduty.core.domain.model.calendarWeeks
import com.example.heavyduty.core.domain.model.planDays
import com.example.heavyduty.core.domain.repository.CalendarRepository
import com.example.heavyduty.core.domain.repository.RoutineRepository
import com.example.heavyduty.core.domain.repository.TrainingHistoryRepository
import com.example.heavyduty.feature.dashboard.domain.model.MonthOverview
import com.example.heavyduty.feature.dashboard.domain.model.toUi
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Every date a month view of [month] shows — with the same plan, completion and status rules as
 * the week strip (core-domain's planDays) — and the workouts finished on each. Reads only that
 * stretch of the history.
 */
class GetMonthScheduleOverviewUseCase @Inject constructor(
    private val calendarRepository: CalendarRepository,
    private val routineRepository: RoutineRepository,
    private val trainingHistoryRepository: TrainingHistoryRepository,
    private val clock: Clock
) {
    operator fun invoke(month: YearMonth, zone: ZoneId = ZoneId.systemDefault()): Flow<MonthOverview> {
        val dates = month.calendarWeeks().flatten()
        val from = dates.first().atStartOfDay(zone).toInstant().toEpochMilli()
        val until = dates.last().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
        return combine(
            calendarRepository.getWeekSchedule(),
            routineRepository.getAllRoutines(),
            trainingHistoryRepository.getSessionsByDateRange(from, until)
        ) { schedule, routines, sessions ->
            // Read on every update, so "today" moves on at midnight.
            val today = Instant.ofEpochMilli(clock.nowMillis()).atZone(zone).toLocalDate()
            val locale = Locale.getDefault()
            MonthOverview(
                month = month,
                today = today,
                days = planDays(dates, today, schedule, changes = emptyList(), routines = routines, sessions = sessions, zone = zone)
                    .associate { day ->
                        day.date to day.toUi(day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale).take(2))
                    },
                workoutsByDate = sessions
                    .filter { it.status == WorkoutStatus.COMPLETED }
                    .sortedBy { it.startTime }
                    .groupBy { Instant.ofEpochMilli(it.startTime).atZone(zone).toLocalDate() }
            )
        }
    }
}
