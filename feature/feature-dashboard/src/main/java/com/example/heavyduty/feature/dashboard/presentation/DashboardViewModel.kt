package com.example.heavyduty.feature.dashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.heavyduty.core.common.flow.whileSubscribed
import com.example.heavyduty.core.domain.model.CalendarViewMode
import com.example.heavyduty.core.domain.model.Clock
import com.example.heavyduty.core.domain.repository.BodyWeightRepository
import com.example.heavyduty.core.domain.repository.UserPreferencesRepository
import com.example.heavyduty.feature.dashboard.domain.model.currentWeekRanges
import com.example.heavyduty.feature.dashboard.domain.usecase.GetBodyWeightSummaryUseCase
import com.example.heavyduty.feature.dashboard.domain.usecase.GetCurrentStreakUseCase
import com.example.heavyduty.feature.dashboard.domain.usecase.GetMonthScheduleOverviewUseCase
import com.example.heavyduty.feature.dashboard.domain.usecase.GetRecentWorkoutUseCase
import com.example.heavyduty.feature.dashboard.domain.usecase.GetWeeklyMuscleVolumeUseCase
import com.example.heavyduty.feature.dashboard.domain.usecase.GetWeeklyScheduleOverviewUseCase
import com.example.heavyduty.feature.dashboard.domain.usecase.GetWeeklySummaryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val bodyWeightRepository: BodyWeightRepository,
    private val getWeeklySummary: GetWeeklySummaryUseCase,
    private val getWeeklyMuscleVolume: GetWeeklyMuscleVolumeUseCase,
    private val getWeeklyScheduleOverview: GetWeeklyScheduleOverviewUseCase,
    private val getMonthScheduleOverview: GetMonthScheduleOverviewUseCase,
    private val getRecentWorkout: GetRecentWorkoutUseCase,
    private val getBodyWeightSummary: GetBodyWeightSummaryUseCase,
    private val getCurrentStreak: GetCurrentStreakUseCase,
    private val userPreferences: UserPreferencesRepository,
    private val clock: Clock
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())

    /** Loads only while the screen is watching — see [whileSubscribed]. */
    val uiState: StateFlow<DashboardUiState> = _uiState.whileSubscribed(viewModelScope) {
        loadDashboardData()
        loadWeekPlan()
        loadMonth()
        launch { userPreferences.displayName.collect { name -> _uiState.update { it.copy(displayName = name) } } }
    }

    // A Channel, not a SharedFlow: an effect sent while the screen isn't collecting (rotation,
    // background) waits for it instead of being dropped, and is delivered exactly once.
    private val _uiEffect = Channel<DashboardUiEffect>(Channel.BUFFERED)
    val uiEffect: Flow<DashboardUiEffect> = _uiEffect.receiveAsFlow()

    private val weekOffset = MutableStateFlow(0)

    /** The month the month view shows; starts at the current one. */
    private val displayedMonth = MutableStateFlow(YearMonth.from(Instant.ofEpochMilli(clock.nowMillis()).atZone(ZoneId.systemDefault())))

    fun onEvent(event: DashboardUiEvent) {
        when (event) {
            is DashboardUiEvent.OnStartFreeWorkout -> {
                viewModelScope.launch {
                    _uiEffect.send(DashboardUiEffect.NavigateToActiveWorkout)
                }
            }

            is DashboardUiEvent.OnChooseRoutine -> {
                viewModelScope.launch {
                    _uiEffect.send(DashboardUiEffect.NavigateToRoutines)
                }
            }

            is DashboardUiEvent.OnWeekPrev -> changeWeekOffset(-1)

            is DashboardUiEvent.OnWeekNext -> changeWeekOffset(1)

            is DashboardUiEvent.OnStartTodayRoutine -> {
                viewModelScope.launch {
                    _uiEffect.send(DashboardUiEffect.NavigateToRoutine(event.routineId))
                }
            }

            is DashboardUiEvent.OnOpenLogWeight -> {
                _uiState.update { it.copy(showLogWeightSheet = true) }
            }

            is DashboardUiEvent.OnDismissLogWeight -> {
                _uiState.update { it.copy(showLogWeightSheet = false) }
            }

            is DashboardUiEvent.OnLogWeight -> saveWeight(event.weightKg)

            is DashboardUiEvent.OnCalendarViewChange -> viewModelScope.launch { userPreferences.setDashboardCalendarView(event.mode) }

            is DashboardUiEvent.OnMonthChange -> {
                displayedMonth.value = event.month
                _uiState.update { it.copy(selectedDate = null) }
            }

            is DashboardUiEvent.OnDaySelect -> _uiState.update { it.copy(selectedDate = event.date) }

            DashboardUiEvent.OnDayDismiss -> _uiState.update { it.copy(selectedDate = null) }
        }
    }

    private fun changeWeekOffset(delta: Int) {
        weekOffset.update { it + delta }
        _uiState.update { it.copy(weekOffset = weekOffset.value) }
    }

    private fun saveWeight(weightKg: Float) {
        viewModelScope.launch {
            bodyWeightRepository.logEntry(weightKg)
            _uiState.update { it.copy(showLogWeightSheet = false) }
        }
    }

    private fun CoroutineScope.loadWeekPlan() {
        launch {
            weekOffset
                .flatMapLatest { offset -> getWeeklyScheduleOverview(offset) }
                // This week's plan, date changes included: a day taken off isn't counted as planned.
                .combine(getWeeklyScheduleOverview(0)) { plan, thisWeek ->
                    _uiState.update {
                        it.copy(
                            weekPlan = plan,
                            today = thisWeek.find { day -> day.isToday },
                            plannedDaysThisWeek = thisWeek.count { day -> day.routines.isNotEmpty() }
                        )
                    }
                }
                .catch {
                    _uiState.update { it.copy(loadFailed = true) }
                }
                .collect { }
        }
    }

    /** The chosen view, and — only in month view — the month shown, read again whenever either changes. */
    private fun CoroutineScope.loadMonth() {
        launch {
            userPreferences.dashboardCalendarView
                .combine(displayedMonth) { view, month -> view to month }
                .flatMapLatest { (view, month) ->
                    if (view == CalendarViewMode.MONTH) getMonthScheduleOverview(month).map { view to it } else flowOf(view to null)
                }
                .catch { _uiState.update { it.copy(loadFailed = true) } }
                .collect { (view, month) -> _uiState.update { it.copy(calendarView = view, month = month) } }
        }
    }

    private fun CoroutineScope.loadDashboardData() {
        launch {
            // Queries cover the whole current week and move to the next one when it starts,
            // so workouts logged while the dashboard is kept alive in the back stack show up.
            val weekly = currentWeekRanges(clock::nowMillis).flatMapLatest { week ->
                combine(
                    getWeeklySummary(week),
                    getWeeklyMuscleVolume(week.first, week.last)
                ) { totals, muscleVolume -> totals to muscleVolume }
            }

            combine(
                weekly,
                getRecentWorkout(),
                getBodyWeightSummary(),
                getCurrentStreak()
            ) { (totals, muscleVolume), recentWorkout, weightSummary, streak ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        weeklyWorkoutsCount = totals.workouts,
                        totalTimeSeconds = totals.durationSecs,
                        weeklyVolumeKg = totals.volumeKg,
                        weeklyMuscleVolume = muscleVolume,
                        recentWorkoutName = recentWorkout?.sessionName?.takeIf { name -> name.isNotBlank() },
                        recentWorkoutEndTime = recentWorkout?.endTime,
                        bodyWeightSummary = weightSummary,
                        streakDays = streak
                    )
                }
            }
                .catch {
                    _uiState.update { it.copy(isLoading = false, loadFailed = true) }
                }
                .collect { }
        }
    }
}
