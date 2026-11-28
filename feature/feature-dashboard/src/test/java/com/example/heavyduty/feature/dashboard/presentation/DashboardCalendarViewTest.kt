package com.example.heavyduty.feature.dashboard.presentation

import com.example.heavyduty.core.domain.model.CalendarEntry
import com.example.heavyduty.core.domain.model.CalendarViewMode
import com.example.heavyduty.core.domain.model.Routine
import com.example.heavyduty.core.domain.model.WorkoutSession
import com.example.heavyduty.core.domain.model.WorkoutStatus
import com.example.heavyduty.core.domain.repository.TrainingStatsRepository
import com.example.heavyduty.core.testing.FakeBodyWeightRepository
import com.example.heavyduty.core.testing.FakeCalendarRepository
import com.example.heavyduty.core.testing.FakeClock
import com.example.heavyduty.core.testing.FakeExerciseRepository
import com.example.heavyduty.core.testing.FakeRoutineRepository
import com.example.heavyduty.core.testing.FakeTrainingHistoryRepository
import com.example.heavyduty.core.testing.FakeUserPreferencesRepository
import com.example.heavyduty.core.testing.MainDispatcherRule
import com.example.heavyduty.feature.dashboard.domain.usecase.GetBodyWeightSummaryUseCase
import com.example.heavyduty.feature.dashboard.domain.usecase.GetCurrentStreakUseCase
import com.example.heavyduty.feature.dashboard.domain.usecase.GetMonthScheduleOverviewUseCase
import com.example.heavyduty.feature.dashboard.domain.usecase.GetRecentWorkoutUseCase
import com.example.heavyduty.feature.dashboard.domain.usecase.GetWeeklyMuscleVolumeUseCase
import com.example.heavyduty.feature.dashboard.domain.usecase.GetWeeklyScheduleOverviewUseCase
import com.example.heavyduty.feature.dashboard.domain.usecase.GetWeeklySummaryUseCase
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The home screen's calendar: week or month, remembered, and browsing it never changes data. */
@OptIn(ExperimentalCoroutinesApi::class)
class DashboardCalendarViewTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val today = LocalDate.of(2026, 10, 8)
    private fun millis(date: LocalDate) = date.atTime(LocalTime.NOON).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private val plan = listOf(CalendarEntry(id = 1, routineId = 10, dayOfWeek = 1))
    private val sessions =
        listOf(WorkoutSession(id = 1, routineId = 10, startTime = millis(today.minusDays(3)), status = WorkoutStatus.COMPLETED))
    private val calendar = FakeCalendarRepository(plan)
    private val history = FakeTrainingHistoryRepository(sessions)
    private val preferences = FakeUserPreferencesRepository()
    private val routines = FakeRoutineRepository(listOf(Routine(id = 10, name = "Torso")))
    private val clock = FakeClock(millis(today))

    private fun viewModel(): DashboardViewModel {
        val stats = mockk<TrainingStatsRepository>(relaxed = true)
        every { stats.getLatestCompletedSession() } returns flowOf(null)
        val vm = DashboardViewModel(
            bodyWeightRepository = FakeBodyWeightRepository(),
            getWeeklySummary = GetWeeklySummaryUseCase(history),
            getWeeklyMuscleVolume = GetWeeklyMuscleVolumeUseCase(history, FakeExerciseRepository()),
            getWeeklyScheduleOverview = GetWeeklyScheduleOverviewUseCase(calendar, routines, history, clock),
            getMonthScheduleOverview = GetMonthScheduleOverviewUseCase(calendar, routines, history, clock),
            getRecentWorkout = GetRecentWorkoutUseCase(stats),
            getBodyWeightSummary = GetBodyWeightSummaryUseCase(FakeBodyWeightRepository(), preferences, clock),
            getCurrentStreak = GetCurrentStreakUseCase(history, clock),
            userPreferences = preferences,
            clock = clock
        )
        CoroutineScope(mainDispatcherRule.testDispatcher).launch { vm.uiState.collect {} }
        return vm
    }

    @Test
    fun `the week is shown until the month is chosen, and the choice is remembered`() {
        val vm = viewModel()
        assertEquals(CalendarViewMode.WEEK, vm.uiState.value.calendarView)
        assertNull(vm.uiState.value.month)

        vm.onEvent(DashboardUiEvent.OnCalendarViewChange(CalendarViewMode.MONTH))

        assertEquals(CalendarViewMode.MONTH, preferences.dashboardCalendarView.value)
        assertEquals(YearMonth.of(2026, 10), vm.uiState.value.month?.month)
        // A new screen (the app reopened) starts in the month too.
        assertEquals(CalendarViewMode.MONTH, viewModel().uiState.value.calendarView)
    }

    @Test
    fun `months can be browsed and a day opened and closed`() {
        val vm = viewModel()
        vm.onEvent(DashboardUiEvent.OnCalendarViewChange(CalendarViewMode.MONTH))

        vm.onEvent(DashboardUiEvent.OnMonthChange(YearMonth.of(2026, 8)))
        assertEquals(YearMonth.of(2026, 8), vm.uiState.value.month?.month)

        vm.onEvent(DashboardUiEvent.OnMonthChange(YearMonth.of(2026, 10)))
        vm.onEvent(DashboardUiEvent.OnDaySelect(today.minusDays(3)))
        assertEquals(today.minusDays(3), vm.uiState.value.selectedDate)
        assertEquals(1, vm.uiState.value.month?.workoutsByDate?.get(today.minusDays(3))?.size)

        vm.onEvent(DashboardUiEvent.OnDayDismiss)
        assertNull(vm.uiState.value.selectedDate)
    }

    @Test
    fun `changing view or month writes nothing but the view preference`() {
        val vm = viewModel()

        vm.onEvent(DashboardUiEvent.OnCalendarViewChange(CalendarViewMode.MONTH))
        vm.onEvent(DashboardUiEvent.OnMonthChange(YearMonth.of(2027, 1)))
        vm.onEvent(DashboardUiEvent.OnDaySelect(LocalDate.of(2027, 1, 4)))
        vm.onEvent(DashboardUiEvent.OnCalendarViewChange(CalendarViewMode.WEEK))

        assertEquals(plan, calendar.entries.value)
        assertEquals(sessions, history.sessions.value)
        assertNull(vm.uiState.value.month)
    }

    @Test
    fun `back to the week, the week strip is exactly what it was`() {
        val vm = viewModel()
        val weekBefore = vm.uiState.value.weekPlan
        assertEquals(7, weekBefore.size)

        vm.onEvent(DashboardUiEvent.OnCalendarViewChange(CalendarViewMode.MONTH))
        vm.onEvent(DashboardUiEvent.OnMonthChange(YearMonth.of(2026, 3)))
        vm.onEvent(DashboardUiEvent.OnCalendarViewChange(CalendarViewMode.WEEK))

        assertEquals(CalendarViewMode.WEEK, vm.uiState.value.calendarView)
        assertEquals(weekBefore, vm.uiState.value.weekPlan)
        assertEquals(0, vm.uiState.value.weekOffset)
    }

    @Test
    fun `today's card stays when the strip shows another week`() {
        val vm = viewModel()
        val today = vm.uiState.value.today
        assertEquals(LocalDate.of(2026, 10, 8), today?.date)

        vm.onEvent(DashboardUiEvent.OnWeekPrev)
        vm.onEvent(DashboardUiEvent.OnWeekPrev)

        assertTrue(vm.uiState.value.weekPlan.none { it.isToday })
        assertEquals(today, vm.uiState.value.today)
    }
}
