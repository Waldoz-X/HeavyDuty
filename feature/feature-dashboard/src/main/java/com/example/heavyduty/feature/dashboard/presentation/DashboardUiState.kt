package com.example.heavyduty.feature.dashboard.presentation

import com.example.heavyduty.core.domain.model.CalendarViewMode
import com.example.heavyduty.feature.dashboard.domain.model.BodyWeightSummaryUi
import com.example.heavyduty.feature.dashboard.domain.model.DayPlanUi
import com.example.heavyduty.feature.dashboard.domain.model.MonthOverview
import java.time.LocalDate
import java.time.YearMonth

/**
 * Immutable UI state for the dashboard screen.
 */
data class DashboardUiState(
    val isLoading: Boolean = true,
    /** The name from Profile (or the welcome); blank greets a generic "athlete". */
    val displayName: String = "",
    val weeklyWorkoutsCount: Int = 0,
    val totalTimeSeconds: Int = 0,
    val weeklyVolumeKg: Float = 0f,
    /** Name of the last finished workout; null when it has none (the screen shows a default). */
    val recentWorkoutName: String? = null,
    /** When the last finished workout ended; null when no workout has been completed yet. */
    val recentWorkoutEndTime: Long? = null,
    val weeklyMuscleVolume: Map<com.example.heavyduty.core.domain.model.MuscleGroup, Float> = emptyMap(),
    val weekPlan: List<DayPlanUi> = emptyList(),
    /** Today's plan, whichever week the strip is showing (the Today card follows it, not the strip). */
    val today: DayPlanUi? = null,
    val weekOffset: Int = 0,
    /** Week strip or whole month, as last chosen (see UserPreferencesRepository.dashboardCalendarView). */
    val calendarView: CalendarViewMode = CalendarViewMode.WEEK,
    /** The month shown in month view; null in week view. */
    val month: MonthOverview? = null,
    /** The date whose detail is open, in month view. */
    val selectedDate: LocalDate? = null,
    val plannedDaysThisWeek: Int = 0,
    val streakDays: Int = 0,
    val bodyWeightSummary: BodyWeightSummaryUi = BodyWeightSummaryUi(),
    val showLogWeightSheet: Boolean = false,
    val loadFailed: Boolean = false
)

/**
 * User-initiated events from the dashboard screen.
 */
sealed interface DashboardUiEvent {
    object OnStartFreeWorkout : DashboardUiEvent
    object OnChooseRoutine : DashboardUiEvent
    object OnWeekPrev : DashboardUiEvent
    object OnWeekNext : DashboardUiEvent
    data class OnStartTodayRoutine(val routineId: Long) : DashboardUiEvent
    object OnOpenLogWeight : DashboardUiEvent
    object OnDismissLogWeight : DashboardUiEvent
    data class OnLogWeight(val weightKg: Float) : DashboardUiEvent
    data class OnCalendarViewChange(val mode: CalendarViewMode) : DashboardUiEvent
    data class OnMonthChange(val month: YearMonth) : DashboardUiEvent
    data class OnDaySelect(val date: LocalDate) : DashboardUiEvent
    object OnDayDismiss : DashboardUiEvent
}

/**
 * One-shot effects emitted by the ViewModel.
 */
sealed interface DashboardUiEffect {
    object NavigateToActiveWorkout : DashboardUiEffect
    object NavigateToRoutines : DashboardUiEffect
    data class NavigateToRoutine(val routineId: Long) : DashboardUiEffect
}
