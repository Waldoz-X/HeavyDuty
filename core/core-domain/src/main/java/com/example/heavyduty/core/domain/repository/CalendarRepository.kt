package com.example.heavyduty.core.domain.repository

import com.example.heavyduty.core.domain.model.CalendarEntry
import com.example.heavyduty.core.domain.model.DatePlanChange
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/**
 * The weekly plan (which routines each weekday plans) and its exceptions on single dates.
 */
interface CalendarRepository {
    fun getAllEntries(): Flow<List<CalendarEntry>>
    fun getWeekSchedule(): Flow<Map<Int, List<CalendarEntry>>>
    suspend fun hasRoutineOnDay(routineId: Long, dayOfWeek: Int): Boolean
    suspend fun insertEntry(entry: CalendarEntry): Long
    suspend fun deleteEntry(entry: CalendarEntry)

    /** The weekly plan's exceptions on dates [from]..[to], kept up to date. */
    fun getDateChanges(from: LocalDate, to: LocalDate): Flow<List<DatePlanChange>>

    /** Plans [routineId] on [date] only; the weekly plan stays as it is. Repeating it changes nothing. */
    suspend fun addRoutineOnDate(date: LocalDate, routineId: Long)

    /** Takes [routineId] off [date] only; the weekly plan stays as it is. Repeating it changes nothing. */
    suspend fun removeRoutineOnDate(date: LocalDate, routineId: Long)

    /** Drops every change of [date]: it follows the weekly plan again. */
    suspend fun resetDate(date: LocalDate)
}
