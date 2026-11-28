package com.example.heavyduty.core.domain.model

import com.example.heavyduty.core.domain.repository.CalendarRepository
import com.example.heavyduty.core.domain.repository.RoutineRepository
import com.example.heavyduty.core.domain.repository.TrainingHistoryRepository
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** A month as a calendar shows it: every date of its weeks, and the workouts finished on each. */
data class MonthPlan(
    val month: YearMonth,
    val today: LocalDate,
    val days: Map<LocalDate, PlanDay> = emptyMap(),
    val workoutsByDate: Map<LocalDate, List<WorkoutSession>> = emptyMap()
)

/**
 * [month] kept up to date, with the same day rules as every calendar view ([planDays]). Reads only
 * the history of the dates shown; "today" is read again on every update, so it moves at midnight.
 * Shared by the home screen and the Calendar screen so both months always agree.
 */
@Suppress("LongParameterList") // The repositories a day's state comes from, and the clock.
fun observeMonthPlan(
    month: YearMonth,
    calendarRepository: CalendarRepository,
    routineRepository: RoutineRepository,
    trainingHistoryRepository: TrainingHistoryRepository,
    clock: Clock,
    zone: ZoneId = ZoneId.systemDefault()
): Flow<MonthPlan> {
    val dates = month.calendarWeeks().flatten()
    val from = dates.first().atStartOfDay(zone).toInstant().toEpochMilli()
    val until = dates.last().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
    return combine(
        calendarRepository.getWeekSchedule(),
        calendarRepository.getDateChanges(dates.first(), dates.last()),
        routineRepository.getAllRoutines(),
        trainingHistoryRepository.getSessionsByDateRange(from, until)
    ) { schedule, changes, routines, sessions ->
        val today = Instant.ofEpochMilli(clock.nowMillis()).atZone(zone).toLocalDate()
        MonthPlan(
            month = month,
            today = today,
            days = planDays(dates, today, schedule, changes = changes, routines = routines, sessions = sessions, zone = zone)
                .associateBy { it.date },
            workoutsByDate = sessions
                .filter { it.status == WorkoutStatus.COMPLETED }
                .sortedBy { it.startTime }
                .groupBy { Instant.ofEpochMilli(it.startTime).atZone(zone).toLocalDate() }
        )
    }
}
