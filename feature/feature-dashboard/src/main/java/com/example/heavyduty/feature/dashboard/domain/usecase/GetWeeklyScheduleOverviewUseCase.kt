package com.example.heavyduty.feature.dashboard.domain.usecase

import com.example.heavyduty.core.domain.model.Clock
import com.example.heavyduty.core.domain.model.planDays
import com.example.heavyduty.core.domain.repository.CalendarRepository
import com.example.heavyduty.core.domain.repository.RoutineRepository
import com.example.heavyduty.core.domain.repository.TrainingHistoryRepository
import com.example.heavyduty.feature.dashboard.domain.model.DayPlanUi
import com.example.heavyduty.feature.dashboard.domain.model.toUi
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * The current (or offset) calendar week's day-by-day plan: which routines — a day can have
 * more than one [CalendarEntry][com.example.heavyduty.core.domain.model.CalendarEntry] (e.g.
 * an AM and a PM session) — are scheduled per that weekly template (Monday=1..Sunday=7), and
 * whether each one was completed.
 */
class GetWeeklyScheduleOverviewUseCase @Inject constructor(
    private val calendarRepository: CalendarRepository,
    private val routineRepository: RoutineRepository,
    private val trainingHistoryRepository: TrainingHistoryRepository,
    private val clock: Clock
) {
    operator fun invoke(weekOffset: Int = 0): Flow<List<DayPlanUi>> {
        // Changes are read a week either side, so the week can roll over at midnight on its own.
        val shownMonday = today().with(DayOfWeek.MONDAY).plusWeeks(weekOffset.toLong())
        return combine(
            calendarRepository.getWeekSchedule(),
            calendarRepository.getDateChanges(shownMonday.minusWeeks(1), shownMonday.plusWeeks(2)),
            routineRepository.getAllRoutines(),
            trainingHistoryRepository.getAllSessions()
        ) { schedule, changes, routines, sessions ->
            // Read on every update, so the plan rolls over at midnight.
            val todayDate = today()
            val monday = todayDate.with(DayOfWeek.MONDAY).plusWeeks(weekOffset.toLong())
            val dates = (0 until DAYS_PER_WEEK).map { monday.plusDays(it.toLong()) }
            planDays(dates, todayDate, schedule, changes = changes, routines = routines, sessions = sessions)
                .map { it.toUi(dayLetter(it.date.dayOfWeek)) }
        }
    }

    private fun today() = Instant.ofEpochMilli(clock.nowMillis()).atZone(ZoneId.systemDefault()).toLocalDate()

    /** Two-letter weekday in the device language ("Lu", "Ma"… / "Mo", "Tu"…). */
    private fun dayLetter(dayOfWeek: DayOfWeek): String {
        val locale = Locale.getDefault()
        return dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
            .take(2)
            .replaceFirstChar { it.titlecase(locale) }
    }
}

private const val DAYS_PER_WEEK = 7
