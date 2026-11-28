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
}

sealed interface CalendarUiEffect {
    data class NavigateToRoutine(val routineId: Long) : CalendarUiEffect
    data class ShowMessage(@param:StringRes val messageResId: Int) : CalendarUiEffect
}
