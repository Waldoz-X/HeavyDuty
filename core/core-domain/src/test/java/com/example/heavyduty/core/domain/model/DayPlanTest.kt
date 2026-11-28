package com.example.heavyduty.core.domain.model

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DayPlanTest {

    private val zone = ZoneId.of("America/Mexico_City")
    private val monday = LocalDate.of(2026, 12, 7)
    private val chest = Routine(id = 1, name = "Pecho")
    private val back = Routine(id = 2, name = "Espalda")
    private val legs = Routine(id = 3, name = "Pierna")

    // Monday: chest AM + back PM; Wednesday: legs.
    private val week = mapOf(
        1 to listOf(CalendarEntry(id = 1, routineId = 1, dayOfWeek = 1), CalendarEntry(id = 2, routineId = 2, dayOfWeek = 1)),
        3 to listOf(CalendarEntry(id = 3, routineId = 3, dayOfWeek = 3))
    )

    private fun at(date: LocalDate, hour: Int = 18, minute: Int = 0) =
        date.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant().toEpochMilli()

    private fun session(routine: Routine?, date: LocalDate, hour: Int = 18, status: WorkoutStatus = WorkoutStatus.COMPLETED) =
        WorkoutSession(id = date.toEpochDay() * 10 + hour, routineId = routine?.id, startTime = at(date, hour), status = status)

    private fun days(
        dates: List<LocalDate>,
        today: LocalDate,
        changes: List<DatePlanChange> = emptyList(),
        sessions: List<WorkoutSession> = emptyList()
    ) = planDays(dates, today, week, changes, listOf(chest, back, legs), sessions, zone).associateBy { it.date }

    @Test
    fun `a date follows its weekday's plan`() {
        assertEquals(listOf(1L, 2L), effectiveRoutineIds(monday, week, emptyList()))
        assertEquals(listOf(1L, 2L), effectiveRoutineIds(monday.plusWeeks(5), week, emptyList()))
        assertEquals(emptyList<Long>(), effectiveRoutineIds(monday.plusDays(1), week, emptyList()))
    }

    @Test
    fun `changes apply to their date only, and an added routine already planned isn't doubled`() {
        val changes = listOf(
            DatePlanChange(monday, 1, DatePlanChangeKind.REMOVED),
            DatePlanChange(monday, 3, DatePlanChangeKind.ADDED),
            DatePlanChange(monday, 2, DatePlanChangeKind.ADDED)
        )

        assertEquals(listOf(2L, 3L), effectiveRoutineIds(monday, week, changes))
        assertEquals(listOf(1L, 2L), effectiveRoutineIds(monday.plusWeeks(1), week, changes))
    }

    @Test
    fun `statuses are the week strip's`() {
        val wednesday = monday.plusDays(2)
        val days = days(
            dates = (0L..6L).map { monday.plusDays(it) },
            today = wednesday,
            sessions = listOf(
                session(chest, monday, hour = 7),
                session(back, monday, hour = 19),
                session(null, monday.plusDays(1)), // trained on a rest day
                session(legs, wednesday, status = WorkoutStatus.IN_PROGRESS) // not finished: doesn't count
            )
        )

        assertEquals(DayStatus.COMPLETED, days.getValue(monday).status)
        assertEquals(DayStatus.COMPLETED, days.getValue(monday.plusDays(1)).status)
        assertEquals(DayStatus.TODAY_PENDING, days.getValue(wednesday).status)
        assertEquals(DayStatus.REST, days.getValue(monday.plusDays(3)).status)
        assertEquals(2, days.getValue(monday).trainedSessions)
        assertTrue(days.getValue(wednesday).isToday)
    }

    @Test
    fun `half done in the past is missed, planned in the future is upcoming`() {
        val days = days(
            dates = listOf(monday, monday.plusWeeks(1)),
            today = monday.plusDays(3),
            sessions = listOf(session(chest, monday))
        )

        assertEquals(DayStatus.MISSED, days.getValue(monday).status)
        assertEquals(listOf(true, false), days.getValue(monday).routines.map { it.isCompleted })
        assertEquals(DayStatus.UPCOMING, days.getValue(monday.plusWeeks(1)).status)
    }

    @Test
    fun `a workout counts on the day it started, even past midnight`() {
        val lateStart = WorkoutSession(id = 1, routineId = 3, startTime = at(monday.plusDays(2), 23, 50), status = WorkoutStatus.COMPLETED)

        val days = days(listOf(monday.plusDays(2), monday.plusDays(3)), today = monday.plusDays(4), sessions = listOf(lateStart))

        assertEquals(DayStatus.COMPLETED, days.getValue(monday.plusDays(2)).status)
        assertEquals(0, days.getValue(monday.plusDays(3)).trainedSessions)
    }

    @Test
    fun `a date with changes is flagged, a routine taken off leaves a rest day, an added one is marked`() {
        val wednesday = monday.plusDays(2)
        val saturday = monday.plusDays(5)
        val days = days(
            dates = listOf(wednesday, saturday, wednesday.plusWeeks(1)),
            today = monday,
            changes = listOf(
                DatePlanChange(wednesday, 3, DatePlanChangeKind.REMOVED),
                DatePlanChange(saturday, 1, DatePlanChangeKind.ADDED)
            )
        )

        assertEquals(DayStatus.REST, days.getValue(wednesday).status)
        assertTrue(days.getValue(wednesday).hasDateChanges)
        assertEquals(listOf(true), days.getValue(saturday).routines.map { it.isAddedForDate })
        assertEquals(DayStatus.UPCOMING, days.getValue(saturday).status)
        assertFalse(days.getValue(wednesday.plusWeeks(1)).hasDateChanges)
        assertEquals(listOf(3L), days.getValue(wednesday.plusWeeks(1)).routines.map { it.routineId })
    }

    @Test
    fun `a routine that no longer exists is left out`() {
        val withDeleted = week + (5 to listOf(CalendarEntry(id = 9, routineId = 99, dayOfWeek = 5)))

        val friday = planDays(listOf(monday.plusDays(4)), monday, withDeleted, emptyList(), listOf(chest), emptyList(), zone).single()

        assertEquals(DayStatus.REST, friday.status)
    }
}
