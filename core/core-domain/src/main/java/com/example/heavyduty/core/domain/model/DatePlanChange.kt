package com.example.heavyduty.core.domain.model

import java.time.LocalDate

/**
 * An exception to the weekly plan on one [date]: [routineId] planned that day only
 * ([DatePlanChangeKind.ADDED]) or taken off it that day only ([DatePlanChangeKind.REMOVED]).
 * Every other date keeps following the weekly plan.
 */
data class DatePlanChange(val date: LocalDate, val routineId: Long, val kind: DatePlanChangeKind)

enum class DatePlanChangeKind { ADDED, REMOVED }
