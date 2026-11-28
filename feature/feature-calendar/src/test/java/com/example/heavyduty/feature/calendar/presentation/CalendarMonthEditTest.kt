package com.example.heavyduty.feature.calendar.presentation

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.heavyduty.core.domain.model.DayStatus
import com.example.heavyduty.core.domain.model.MonthPlan
import com.example.heavyduty.core.domain.model.PlanDay
import com.example.heavyduty.core.domain.model.PlannedRoutine
import com.example.heavyduty.core.domain.model.Routine
import com.example.heavyduty.core.ui.theme.HeavyDutyTheme
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Changing one date from the Calendar's month view, without touching the weekly plan. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "es")
class CalendarMonthEditTest {

    @get:Rule
    val compose = createComposeRule()

    private val saturday = LocalDate.of(2026, 12, 12)
    private val chest = Routine(id = 1, name = "Pecho")
    private val back = Routine(id = 2, name = "Espalda")
    private val legs = Routine(id = 3, name = "Pierna")

    private fun show(day: PlanDay, picking: Boolean = false): MutableList<CalendarUiEvent> {
        val events = mutableListOf<CalendarUiEvent>()
        val month = MonthPlan(month = YearMonth.of(2026, 12), today = LocalDate.of(2026, 12, 1), days = mapOf(day.date to day))
        compose.setContent {
            HeavyDutyTheme {
                CalendarMonthView(
                    month = month,
                    selectedDate = day.date,
                    routines = listOf(chest, back, legs),
                    isPickingRoutine = picking,
                    onEvent = { events += it }
                )
            }
        }
        return events
    }

    private fun day(vararg routines: PlannedRoutine, changed: Boolean = false) =
        PlanDay(saturday, routines.toList(), trainedSessions = 0, hasDateChanges = changed, isToday = false, status = DayStatus.UPCOMING)

    @Test
    fun aRoutineAddedForTheDateSaysSoAndCanBeTakenOff() {
        val events = show(day(PlannedRoutine(2, "Espalda", isCompleted = false, isAddedForDate = true), changed = true))

        compose.onNodeWithText("Solo este día").assertExists()
        compose.onNodeWithContentDescription("Quitar solo este día").performClick()

        assertEquals(listOf(CalendarUiEvent.OnRemoveFromDate(saturday, 2)), events)
    }

    @Test
    fun aChangedDateCanGoBackToTheWeeklyPlan() {
        val events = show(day(changed = true))

        compose.onNodeWithText("Cambiado solo este día").assertExists()
        compose.onNodeWithText("Volver al plan semanal").performClick()

        assertEquals(listOf(CalendarUiEvent.OnResetDate(saturday)), events)
    }

    @Test
    fun anUnchangedDateDoesNotOfferIt() {
        show(day(PlannedRoutine(1, "Pecho", isCompleted = false)))

        compose.onAllNodesWithText("Volver al plan semanal").assertCountEquals(0)
    }

    @Test
    fun thePickerOffersOnlyRoutinesNotPlannedThatDay() {
        val events = show(day(PlannedRoutine(1, "Pecho", isCompleted = false)), picking = true)

        // The picker sits below the month: scroll to it, as the lifter would.
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Pierna"))
        compose.onAllNodesWithText("Pecho").assertCountEquals(1) // the planned one, not offered again
        compose.onNodeWithText("Pierna").performClick()

        assertEquals(listOf(CalendarUiEvent.OnAddToDate(saturday, 3)), events)
    }
}
