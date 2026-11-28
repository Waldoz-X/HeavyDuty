package com.example.heavyduty.feature.dashboard.domain.usecase

import com.example.heavyduty.core.domain.model.CalendarEntry
import com.example.heavyduty.core.domain.model.DayStatus
import com.example.heavyduty.core.domain.model.Routine
import com.example.heavyduty.core.domain.model.WorkoutSession
import com.example.heavyduty.core.domain.model.WorkoutStatus
import com.example.heavyduty.core.testing.FakeCalendarRepository
import com.example.heavyduty.core.testing.FakeClock
import com.example.heavyduty.core.testing.FakeRoutineRepository
import com.example.heavyduty.core.testing.FakeTrainingHistoryRepository
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The home screen's month: the same days the week strip shows, for a whole month. */
class GetMonthScheduleOverviewUseCaseTest {

    private val zone = ZoneId.systemDefault()
    private val thursday = LocalDate.of(2026, 10, 8)
    private fun millis(date: LocalDate, hour: Int = 18) = date.atTime(LocalTime.of(hour, 0)).atZone(zone).toInstant().toEpochMilli()

    private val torso = Routine(id = 10, name = "Torso")
    private val legs = Routine(id = 11, name = "Pierna")
    private val calendar = FakeCalendarRepository(
        listOf(
            CalendarEntry(id = 1, routineId = 10, dayOfWeek = 1),
            CalendarEntry(id = 2, routineId = 11, dayOfWeek = 2),
            CalendarEntry(id = 3, routineId = 10, dayOfWeek = 4),
            CalendarEntry(id = 4, routineId = 11, dayOfWeek = 4)
        )
    )
    private val history = FakeTrainingHistoryRepository(
        listOf(
            WorkoutSession(
                id = 1,
                sessionName = "Torso",
                routineId = 10,
                startTime = millis(thursday.minusDays(3)),
                status = WorkoutStatus.COMPLETED
            ),
            WorkoutSession(id = 2, routineId = 10, startTime = millis(thursday, hour = 7), status = WorkoutStatus.COMPLETED),
            WorkoutSession(id = 3, routineId = null, startTime = millis(thursday.minusDays(1)), status = WorkoutStatus.COMPLETED),
            WorkoutSession(id = 4, routineId = 11, startTime = millis(thursday.minusDays(2)), status = WorkoutStatus.IN_PROGRESS),
            // Another month: not read for October.
            WorkoutSession(id = 5, routineId = 10, startTime = millis(LocalDate.of(2026, 7, 6)), status = WorkoutStatus.COMPLETED)
        )
    )
    private val routines = FakeRoutineRepository(listOf(torso, legs))
    private val clock = FakeClock(millis(thursday, hour = 12))

    private fun month(month: YearMonth) = runBlocking {
        GetMonthScheduleOverviewUseCase(calendar, routines, history, clock)(month, zone).first()
    }

    @Test
    fun `every day of the month reads the same as in the week strip`() = runBlocking {
        val week = GetWeeklyScheduleOverviewUseCase(calendar, routines, history, clock)(0).first()
        val october = month(YearMonth.of(2026, 10))

        week.forEach { day ->
            val inMonth = october.days.getValue(day.date)
            assertEquals(day.date.toString(), day.status, inMonth.status)
            assertEquals(day.routines, inMonth.routines)
            assertEquals(day.isToday, inMonth.isToday)
        }
    }

    @Test
    fun `the month view covers whole weeks, Monday to Sunday`() {
        val october = month(YearMonth.of(2026, 10))

        // October 2026 runs Thursday 1 → Saturday 31: shown from Monday Sep 28 to Sunday Nov 1.
        assertEquals(35, october.days.size)
        assertTrue(LocalDate.of(2026, 9, 28) in october.days)
        assertTrue(LocalDate.of(2026, 11, 1) in october.days)
        assertEquals(thursday, october.today)
    }

    @Test
    fun `each day lists the workouts finished on it, unfinished ones left out`() {
        val october = month(YearMonth.of(2026, 10))

        assertEquals(listOf("Torso"), october.workoutsByDate[thursday.minusDays(3)]?.map { it.sessionName })
        assertEquals(null, october.workoutsByDate[thursday.minusDays(2)])
        // Oct 5, 7 and 8 — July's workout is outside the month, the unfinished one doesn't count.
        assertEquals(3, october.workoutsByDate.values.sumOf { it.size })
    }

    @Test
    fun `a future month shows the plan as upcoming, never missed`() {
        val december = month(YearMonth.of(2026, 12))

        assertEquals(DayStatus.UPCOMING, december.days.getValue(LocalDate.of(2026, 12, 7)).status)
        assertTrue(december.days.values.none { it.status == DayStatus.MISSED })
    }
}
