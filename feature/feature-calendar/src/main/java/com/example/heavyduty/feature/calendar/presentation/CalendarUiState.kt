package com.example.heavyduty.feature.calendar.presentation

import androidx.annotation.StringRes
import com.example.heavyduty.core.domain.model.CalendarEntry
import com.example.heavyduty.core.domain.model.CalendarViewMode
import com.example.heavyduty.core.domain.model.MonthPlan
import com.example.heavyduty.core.domain.model.Routine
import java.time.LocalDate
import java.time.YearMonth

data class CalendarUiState(
    val weekSchedule: Map<Int, List<CalendarEntry>> = emptyMap(),
    val routines: List<Routine> = emptyList(),
    val selectedDay: Int? = null,
    val isPickingRoutine: Boolean = false,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    /** The weekly plan, or the month (see UserPreferencesRepository.calendarScreenView). */
    val viewMode: CalendarViewMode = CalendarViewMode.WEEK,
    /** The month shown in month view; null in week view. */
    val month: MonthPlan? = null,
    /** The date tapped in month view. */
    val selectedDate: LocalDate? = null
)

sealed interface CalendarUiEvent {
    data class OnDaySelect(val dayOfWeek: Int) : CalendarUiEvent
    data class OnRoutineClick(val routineId: Long) : CalendarUiEvent
    data object OnToggleRoutinePicker : CalendarUiEvent
    data class OnAssignRoutine(val routineId: Long, val dayOfWeek: Int) : CalendarUiEvent
    data class OnRemoveEntry(val entry: CalendarEntry) : CalendarUiEvent
    data class OnViewModeChange(val mode: CalendarViewMode) : CalendarUiEvent
    data class OnMonthChange(val month: YearMonth) : CalendarUiEvent
    data class OnDateSelect(val date: LocalDate) : CalendarUiEvent

    /** A change to one date's plan only; the weekly plan stays as it is. */
    sealed interface DatePlanEvent : CalendarUiEvent

    /** Plans [routineId] on [date] only. */
    data class OnAddToDate(val date: LocalDate, val routineId: Long) : DatePlanEvent

    /** Takes [routineId] off [date] only. */
    data class OnRemoveFromDate(val date: LocalDate, val routineId: Long) : DatePlanEvent

    /** Undo for [OnRemoveFromDate]: the date gets the routine back. */
    data class OnUndoRemoveFromDate(val date: LocalDate, val routineId: Long) : DatePlanEvent

    /** [date] follows the weekly plan again. */
    data class OnResetDate(val date: LocalDate) : DatePlanEvent
}

sealed interface CalendarUiEffect {
    data class NavigateToRoutine(val routineId: Long) : CalendarUiEffect
    data class ShowMessage(@param:StringRes val messageResId: Int) : CalendarUiEffect

    /** A routine was taken off a date: offer to undo it. */
    data class RemovedFromDate(val date: LocalDate, val routineId: Long) : CalendarUiEffect
}
