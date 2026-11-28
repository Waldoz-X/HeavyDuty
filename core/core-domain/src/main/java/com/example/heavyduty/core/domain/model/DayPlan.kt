package com.example.heavyduty.core.domain.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** How a day of the calendar went, or is going to go. */
enum class DayStatus { COMPLETED, MISSED, REST, UPCOMING, TODAY_PENDING }

/** A routine planned for a day, and whether it was trained that day. */
data class PlannedRoutine(
    val routineId: Long,
    val routineName: String,
    val isCompleted: Boolean,
    /** Planned for this date only, not by the weekly plan. */
    val isAddedForDate: Boolean = false
)

/**
 * One calendar date: what's planned on it (the weekly plan with that date's own changes), how
 * many workouts were finished on it, and the [status] that follows.
 */
data class PlanDay(
    val date: LocalDate,
    val routines: List<PlannedRoutine>,
    val trainedSessions: Int,
    val hasDateChanges: Boolean,
    val isToday: Boolean,
    val status: DayStatus
)

/**
 * The routines planned for [date]: those of its weekday in [weekSchedule] (Monday = 1 … Sunday
 * = 7) minus the ones taken off that date, plus the ones added to it — weekly ones first, no
 * duplicates. The one rule every screen and the reminder follow for "what's on today".
 */
fun effectiveRoutineIds(date: LocalDate, weekSchedule: Map<Int, List<CalendarEntry>>, changes: List<DatePlanChange>): List<Long> {
    val onDate = changes.filter { it.date == date }
    val removed = onDate.filter { it.kind == DatePlanChangeKind.REMOVED }.mapTo(HashSet()) { it.routineId }
    val weekly = weekSchedule[date.dayOfWeek.value].orEmpty().filter { it.isActive }.map { it.routineId }
    val added = onDate.filter { it.kind == DatePlanChangeKind.ADDED }.map { it.routineId }
    return (weekly.filterNot { it in removed } + added).distinct()
}

/**
 * Each of [dates] as the calendar shows it. A workout counts on the day it started; a routine is
 * done when a finished workout of it started that day; a routine that no longer exists is left
 * out. The rules the week strip has always used, now shared by every calendar view.
 */
@Suppress("LongParameterList") // Everything a day's state depends on; grouping it would only hide that.
fun planDays(
    dates: List<LocalDate>,
    today: LocalDate,
    weekSchedule: Map<Int, List<CalendarEntry>>,
    changes: List<DatePlanChange>,
    routines: List<Routine>,
    sessions: List<WorkoutSession>,
    zone: ZoneId = ZoneId.systemDefault()
): List<PlanDay> {
    val routineById = routines.associateBy { it.id }
    val finishedByDate = sessions
        .filter { it.status == WorkoutStatus.COMPLETED }
        .groupBy { Instant.ofEpochMilli(it.startTime).atZone(zone).toLocalDate() }
    val changedDates = changes.mapTo(HashSet()) { it.date }
    val addedOnDate = changes.filter { it.kind == DatePlanChangeKind.ADDED }.mapTo(HashSet()) { it.date to it.routineId }
    val weeklyIds = { date: LocalDate ->
        weekSchedule[date.dayOfWeek.value].orEmpty().filter { it.isActive }.mapTo(HashSet()) { it.routineId }
    }

    return dates.map { date ->
        val finished = finishedByDate[date].orEmpty()
        val trainedRoutineIds = finished.mapNotNullTo(HashSet()) { it.routineId }
        val weekly = weeklyIds(date)
        val planned = effectiveRoutineIds(date, weekSchedule, changes).mapNotNull { id ->
            val routine = routineById[id] ?: return@mapNotNull null
            PlannedRoutine(
                routineId = id,
                routineName = routine.name,
                isCompleted = id in trainedRoutineIds,
                isAddedForDate = (date to id) in addedOnDate && id !in weekly
            )
        }
        PlanDay(
            date = date,
            routines = planned,
            trainedSessions = finished.size,
            hasDateChanges = date in changedDates,
            isToday = date == today,
            status = statusOf(date, today, planned, trainedAnything = finished.isNotEmpty())
        )
    }
}

private fun statusOf(date: LocalDate, today: LocalDate, planned: List<PlannedRoutine>, trainedAnything: Boolean): DayStatus = when {
    planned.isEmpty() && !trainedAnything -> DayStatus.REST

    // Trained on a day with nothing planned, or did everything that was.
    planned.isEmpty() || planned.all { it.isCompleted } -> DayStatus.COMPLETED

    date.isBefore(today) -> DayStatus.MISSED

    date == today -> DayStatus.TODAY_PENDING

    else -> DayStatus.UPCOMING
}

/**
 * The weeks a month view shows for this month: 4 to 6 rows of 7 dates, Monday first, from the
 * Monday on or before its first day to the Sunday on or after its last.
 */
fun YearMonth.calendarWeeks(): List<List<LocalDate>> {
    val first = atDay(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val last = atEndOfMonth().with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
    return generateSequence(first) { it.plusDays(1) }
        .takeWhile { !it.isAfter(last) }
        .chunked(DAYS_PER_WEEK)
        .toList()
}

private const val DAYS_PER_WEEK = 7
