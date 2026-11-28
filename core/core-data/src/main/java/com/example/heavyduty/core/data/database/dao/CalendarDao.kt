package com.example.heavyduty.core.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.heavyduty.core.data.database.entity.CalendarDateChangeEntity
import com.example.heavyduty.core.data.database.entity.CalendarEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CalendarDao {

    @Query("SELECT * FROM calendar_entries WHERE isActive = 1 ORDER BY dayOfWeek ASC")
    fun getAllEntries(): Flow<List<CalendarEntryEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM calendar_entries WHERE routineId = :routineId AND dayOfWeek = :dayOfWeek AND isActive = 1)")
    suspend fun hasRoutineOnDay(routineId: Long, dayOfWeek: Int): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: CalendarEntryEntity): Long

    @Delete
    suspend fun deleteEntry(entry: CalendarEntryEntity)

    // Date changes (spec 001): exceptions to the weekly plan on one date.

    @Query("SELECT * FROM calendar_date_changes WHERE epochDay BETWEEN :fromEpochDay AND :toEpochDay ORDER BY epochDay, id")
    fun getDateChanges(fromEpochDay: Long, toEpochDay: Long): Flow<List<CalendarDateChangeEntity>>

    @Query("SELECT * FROM calendar_date_changes ORDER BY epochDay, id")
    suspend fun getAllDateChanges(): List<CalendarDateChangeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putDateChange(change: CalendarDateChangeEntity)

    @Query("DELETE FROM calendar_date_changes WHERE epochDay = :epochDay AND routineId = :routineId")
    suspend fun deleteDateChange(epochDay: Long, routineId: Long)

    @Query("DELETE FROM calendar_date_changes WHERE epochDay = :epochDay")
    suspend fun deleteDateChanges(epochDay: Long)

    /**
     * Plans [routineId] on that date only. Already in the weekly plan for that weekday: the date's
     * "removed" change (if any) goes, and nothing is added — so it's never there twice.
     */
    @Transaction
    suspend fun addRoutineOnDate(epochDay: Long, dayOfWeek: Int, routineId: Long) {
        if (hasRoutineOnDay(routineId, dayOfWeek)) {
            deleteDateChange(epochDay, routineId)
        } else {
            putDateChange(CalendarDateChangeEntity(epochDay = epochDay, routineId = routineId, kind = KIND_ADDED))
        }
    }

    /** Takes [routineId] off that date only: a weekly one is marked removed, one added to the date just goes. */
    @Transaction
    suspend fun removeRoutineOnDate(epochDay: Long, dayOfWeek: Int, routineId: Long) {
        if (hasRoutineOnDay(routineId, dayOfWeek)) {
            putDateChange(CalendarDateChangeEntity(epochDay = epochDay, routineId = routineId, kind = KIND_REMOVED))
        } else {
            deleteDateChange(epochDay, routineId)
        }
    }

    private companion object {
        const val KIND_ADDED = "ADDED"
        const val KIND_REMOVED = "REMOVED"
    }
}
