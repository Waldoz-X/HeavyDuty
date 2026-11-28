package com.example.heavyduty.core.data.repository

import com.example.heavyduty.core.data.database.dao.CalendarDao
import com.example.heavyduty.core.data.database.dao.RoutineDao
import com.example.heavyduty.core.data.database.entity.CalendarDateChangeEntity
import com.example.heavyduty.core.data.database.entity.CalendarEntryEntity
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/**
 * The calendar's part of a backup: the weekly plan and its date changes. Routines are referred to
 * by name and creation time — the key the import already uses to recognise a routine — since
 * their ids differ from one install to another. Import only adds, never twice.
 */
internal class CalendarBackup(private val calendarDao: CalendarDao, private val routineDao: RoutineDao) {

    suspend fun export(): Pair<List<WeeklyPlanDto>, List<DateChangeDto>> {
        val routineById = routineDao.getAllRoutines().first().associate { it.routine.id to it.routine }
        val weekly = calendarDao.getAllEntries().first().mapNotNull { entry ->
            val routine = routineById[entry.routineId] ?: return@mapNotNull null
            WeeklyPlanDto(entry.dayOfWeek, routine.name, routine.createdAt)
        }
        val changes = calendarDao.getAllDateChanges().mapNotNull { change ->
            val routine = routineById[change.routineId] ?: return@mapNotNull null
            DateChangeDto(LocalDate.ofEpochDay(change.epochDay).toString(), routine.name, routine.createdAt, change.kind)
        }
        return weekly to changes
    }

    /** Adds what isn't here yet; returns how many rows it added. Call after the routines are imported. */
    suspend fun import(weekly: List<WeeklyPlanDto>, changes: List<DateChangeDto>, tally: BackupRepositoryImpl.ImportTally): Int {
        val routineIdByKey = routineDao.getAllRoutines().first().associate { (it.routine.name to it.routine.createdAt) to it.routine.id }
        var imported = 0
        for (dto in weekly) {
            val routineId = routineIdByKey[dto.routineName to dto.routineCreatedAt]
            if (routineId == null) {
                tally.skipped++
                continue
            }
            val day = requireNotNull(dto.dayOfWeek)
            if (calendarDao.hasRoutineOnDay(routineId, day)) {
                tally.alreadyPresent++
            } else {
                calendarDao.insertEntry(CalendarEntryEntity(routineId = routineId, dayOfWeek = day))
                imported++
            }
        }
        for (dto in changes) {
            val routineId = routineIdByKey[dto.routineName to dto.routineCreatedAt]
            if (routineId == null) {
                tally.skipped++
                continue
            }
            val epochDay = LocalDate.parse(dto.date).toEpochDay()
            if (calendarDao.getDateChanges(epochDay, epochDay).first().any { it.routineId == routineId }) {
                tally.alreadyPresent++
            } else {
                calendarDao.putDateChange(
                    CalendarDateChangeEntity(epochDay = epochDay, routineId = routineId, kind = requireNotNull(dto.kind))
                )
                imported++
            }
        }
        return imported
    }
}
