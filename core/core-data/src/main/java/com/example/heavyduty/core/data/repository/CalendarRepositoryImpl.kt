package com.example.heavyduty.core.data.repository

import com.example.heavyduty.core.data.database.dao.CalendarDao
import com.example.heavyduty.core.data.database.mapper.toDomain
import com.example.heavyduty.core.data.database.mapper.toEntity
import com.example.heavyduty.core.domain.model.CalendarEntry
import com.example.heavyduty.core.domain.model.DatePlanChange
import com.example.heavyduty.core.domain.repository.CalendarRepository
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class CalendarRepositoryImpl @Inject constructor(private val calendarDao: CalendarDao) : CalendarRepository {

    override fun getAllEntries(): Flow<List<CalendarEntry>> = calendarDao.getAllEntries().map { list -> list.map { it.toDomain() } }

    override fun getWeekSchedule(): Flow<Map<Int, List<CalendarEntry>>> = calendarDao.getAllEntries().map { list ->
        list.map { it.toDomain() }.groupBy { it.dayOfWeek }
    }

    override suspend fun hasRoutineOnDay(routineId: Long, dayOfWeek: Int): Boolean = calendarDao.hasRoutineOnDay(routineId, dayOfWeek)

    override suspend fun insertEntry(entry: CalendarEntry): Long = calendarDao.insertEntry(entry.toEntity())

    override suspend fun deleteEntry(entry: CalendarEntry) = calendarDao.deleteEntry(entry.toEntity())

    override fun getDateChanges(from: LocalDate, to: LocalDate): Flow<List<DatePlanChange>> =
        calendarDao.getDateChanges(from.toEpochDay(), to.toEpochDay()).map { list -> list.mapNotNull { it.toDomain() } }

    override suspend fun addRoutineOnDate(date: LocalDate, routineId: Long) =
        calendarDao.addRoutineOnDate(date.toEpochDay(), date.dayOfWeek.value, routineId)

    override suspend fun removeRoutineOnDate(date: LocalDate, routineId: Long) =
        calendarDao.removeRoutineOnDate(date.toEpochDay(), date.dayOfWeek.value, routineId)

    override suspend fun resetDate(date: LocalDate) = calendarDao.deleteDateChanges(date.toEpochDay())
}
