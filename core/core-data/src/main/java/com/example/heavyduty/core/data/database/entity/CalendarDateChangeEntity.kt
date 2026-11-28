package com.example.heavyduty.core.data.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * An exception to the weekly plan on one date (see DatePlanChange): a routine planned that day
 * only, or taken off it that day only. Deleting the routine deletes its changes with it.
 */
@Entity(
    tableName = "calendar_date_changes",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    // One change per routine and date: adding or removing again replaces it, never stacks up.
    indices = [Index(value = ["epochDay", "routineId"], unique = true), Index(value = ["routineId"])]
)
data class CalendarDateChangeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    /** The local date as LocalDate.toEpochDay(): no time zone to drift with. */
    val epochDay: Long,
    val routineId: Long,
    /** "ADDED" or "REMOVED" — see DatePlanChangeKind. */
    val kind: String
)
