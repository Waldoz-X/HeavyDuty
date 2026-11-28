package com.example.heavyduty.feature.calendar.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.heavyduty.core.common.R
import com.example.heavyduty.core.domain.model.CalendarViewMode
import com.example.heavyduty.core.domain.model.Clock
import com.example.heavyduty.core.domain.repository.CalendarRepository
import com.example.heavyduty.core.domain.repository.RoutineRepository
import com.example.heavyduty.core.domain.repository.UserPreferencesRepository
import com.example.heavyduty.feature.calendar.domain.usecase.AssignRoutineToDayUseCase
import com.example.heavyduty.feature.calendar.domain.usecase.DuplicateCalendarEntryException
import com.example.heavyduty.feature.calendar.domain.usecase.GetMonthPlanUseCase
import com.example.heavyduty.feature.calendar.domain.usecase.GetWeekScheduleUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
class CalendarViewModel @Inject constructor(
    private val getWeekScheduleUseCase: GetWeekScheduleUseCase,
    private val assignRoutineToDayUseCase: AssignRoutineToDayUseCase,
    private val calendarRepository: CalendarRepository,
    private val routineRepository: RoutineRepository,
    private val getMonthPlan: GetMonthPlanUseCase,
    private val userPreferences: UserPreferencesRepository,
    clock: Clock
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    // A Channel, not a SharedFlow: an effect sent while the screen isn't collecting (rotation,
    // background) waits for it instead of being dropped, and is delivered exactly once.
    private val _uiEffect = Channel<CalendarUiEffect>(Channel.BUFFERED)
    val uiEffect: Flow<CalendarUiEffect> = _uiEffect.receiveAsFlow()

    /** The month the month view shows; starts at the current one. */
    private val displayedMonth = MutableStateFlow(YearMonth.from(Instant.ofEpochMilli(clock.nowMillis()).atZone(ZoneId.systemDefault())))

    init {
        observeSchedule()
        observeRoutines()
        observeMonth()
    }

    fun onEvent(event: CalendarUiEvent) {
        when (event) {
            is CalendarUiEvent.OnDaySelect -> {
                val newDay = if (_uiState.value.selectedDay == event.dayOfWeek) null else event.dayOfWeek
                _uiState.update { it.copy(selectedDay = newDay, isPickingRoutine = false) }
            }

            is CalendarUiEvent.OnRoutineClick -> {
                viewModelScope.launch {
                    _uiEffect.send(CalendarUiEffect.NavigateToRoutine(event.routineId))
                }
            }

            CalendarUiEvent.OnToggleRoutinePicker -> {
                _uiState.update { it.copy(isPickingRoutine = !it.isPickingRoutine) }
            }

            is CalendarUiEvent.OnAssignRoutine -> {
                viewModelScope.launch {
                    try {
                        assignRoutineToDayUseCase(event.routineId, event.dayOfWeek)
                        _uiState.update { it.copy(isPickingRoutine = false) }
                        _uiEffect.send(CalendarUiEffect.ShowMessage(R.string.calendar_routine_assigned))
                    } catch (_: DuplicateCalendarEntryException) {
                        _uiEffect.send(CalendarUiEffect.ShowMessage(R.string.calendar_already_assigned))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        _uiEffect.send(CalendarUiEffect.ShowMessage(R.string.calendar_assign_error))
                    }
                }
            }

            is CalendarUiEvent.OnViewModeChange -> viewModelScope.launch { userPreferences.setCalendarScreenView(event.mode) }

            is CalendarUiEvent.OnMonthChange -> {
                displayedMonth.value = event.month
                _uiState.update { it.copy(selectedDate = null, isPickingRoutine = false) }
            }

            is CalendarUiEvent.OnDateSelect -> _uiState.update {
                it.copy(selectedDate = event.date.takeIf { date -> date != it.selectedDate }, isPickingRoutine = false)
            }

            is CalendarUiEvent.DatePlanEvent -> changeDatePlan(event)

            is CalendarUiEvent.OnRemoveEntry -> {
                viewModelScope.launch {
                    try {
                        calendarRepository.deleteEntry(event.entry)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        _uiEffect.send(CalendarUiEffect.ShowMessage(R.string.calendar_remove_error))
                    }
                }
            }
        }
    }

    private fun observeSchedule() {
        viewModelScope.launch {
            getWeekScheduleUseCase()
                .catch {
                    _uiState.update { it.copy(isLoading = false, loadFailed = true) }
                }
                .collect { schedule ->
                    _uiState.update { it.copy(weekSchedule = schedule, isLoading = false) }
                }
        }
    }

    private fun changeDatePlan(event: CalendarUiEvent.DatePlanEvent) = when (event) {
        is CalendarUiEvent.OnAddToDate -> changeDate(R.string.calendar_assign_error) {
            calendarRepository.addRoutineOnDate(event.date, event.routineId)
            _uiState.update { it.copy(isPickingRoutine = false) }
        }

        is CalendarUiEvent.OnRemoveFromDate -> changeDate(R.string.calendar_remove_error) {
            calendarRepository.removeRoutineOnDate(event.date, event.routineId)
            _uiEffect.send(CalendarUiEffect.RemovedFromDate(event.date, event.routineId))
        }

        is CalendarUiEvent.OnUndoRemoveFromDate -> changeDate(R.string.calendar_assign_error) {
            calendarRepository.addRoutineOnDate(event.date, event.routineId)
        }

        is CalendarUiEvent.OnResetDate -> changeDate(R.string.calendar_remove_error) { calendarRepository.resetDate(event.date) }
    }

    /** Runs a change to one date's plan; a failure shows [errorMessage] and changes nothing. */
    private fun changeDate(errorMessage: Int, change: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                change()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiEffect.send(CalendarUiEffect.ShowMessage(errorMessage))
            }
        }
    }

    /** The chosen view, and — only in month view — the month shown, read again whenever either changes. */
    private fun observeMonth() {
        viewModelScope.launch {
            userPreferences.calendarScreenView
                .combine(displayedMonth) { view, month -> view to month }
                .flatMapLatest { (view, month) ->
                    if (view == CalendarViewMode.MONTH) getMonthPlan(month).map { view to it } else flowOf(view to null)
                }
                .catch { _uiState.update { it.copy(loadFailed = true) } }
                .collect { (view, month) -> _uiState.update { it.copy(viewMode = view, month = month) } }
        }
    }

    private fun observeRoutines() {
        viewModelScope.launch {
            routineRepository.getAllRoutines()
                .catch { _uiState.update { it.copy(loadFailed = true) } }
                .collect { routines ->
                    _uiState.update { it.copy(routines = routines) }
                }
        }
    }
}
