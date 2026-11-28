package com.example.heavyduty.core.data.database.mapper

import com.example.heavyduty.core.data.database.entity.CalendarDateChangeEntity
import com.example.heavyduty.core.data.database.entity.CalendarEntryEntity
import com.example.heavyduty.core.domain.model.CalendarEntry
import com.example.heavyduty.core.domain.model.DatePlanChange
import com.example.heavyduty.core.domain.model.DatePlanChangeKind
import com.example.heavyduty.core.domain.model.Recurrence
import java.time.LocalDate

fun CalendarEntryEntity.toDomain(): CalendarEntry = CalendarEntry(
    id = id,
    routineId = routineId,
    dayOfWeek = dayOfWeek,
    recurrence = recurrence.toEnumOr(Recurrence.WEEKLY),
    isActive = isActive
)

fun CalendarEntry.toEntity(): CalendarEntryEntity = CalendarEntryEntity(
    id = id,
    routineId = routineId,
    dayOfWeek = dayOfWeek,
    recurrence = recurrence.name,
    isActive = isActive
)

/** Null for a row with a kind this version doesn't know: it's left out rather than misread. */
fun CalendarDateChangeEntity.toDomain(): DatePlanChange? = runCatching { DatePlanChangeKind.valueOf(kind) }.getOrNull()
    ?.let { DatePlanChange(date = LocalDate.ofEpochDay(epochDay), routineId = routineId, kind = it) }
