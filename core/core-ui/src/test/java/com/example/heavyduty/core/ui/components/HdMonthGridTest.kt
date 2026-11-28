package com.example.heavyduty.core.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.heavyduty.core.domain.model.DayStatus
import com.example.heavyduty.core.domain.model.PlanDay
import com.example.heavyduty.core.domain.model.PlannedRoutine
import com.example.heavyduty.core.domain.model.calendarWeeks
import com.example.heavyduty.core.ui.theme.HeavyDutyTheme
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "es")
class HdMonthGridTest {

    @get:Rule
    val compose = createComposeRule()

    // March 2026 starts on a Sunday: it needs 6 rows.
    private val march = YearMonth.of(2026, 3)
    private val today = LocalDate.of(2026, 3, 18)

    private fun day(date: LocalDate, status: DayStatus, routines: Int = 1, changed: Boolean = false) = PlanDay(
        date = date,
        routines = List(routines) { PlannedRoutine(it.toLong(), "Rutina $it", isCompleted = status == DayStatus.COMPLETED) },
        trainedSessions = if (status == DayStatus.COMPLETED) 1 else 0,
        hasDateChanges = changed,
        isToday = date == today,
        status = status
    )

    @Test
    fun `a month that starts on a Sunday takes six rows, Monday first`() {
        val weeks = march.calendarWeeks()

        assertEquals(6, weeks.size)
        assertEquals(LocalDate.of(2026, 2, 23), weeks.first().first())
        assertEquals(LocalDate.of(2026, 4, 5), weeks.last().last())
        assertEquals(5, YearMonth.of(2026, 12).calendarWeeks().size)
    }

    @Test
    fun `each day reads its date and state, and a tap reports the date`() {
        val tapped = mutableListOf<LocalDate>()
        val days = mapOf(
            LocalDate.of(2026, 3, 2) to day(LocalDate.of(2026, 3, 2), DayStatus.COMPLETED, routines = 2),
            LocalDate.of(2026, 3, 3) to day(LocalDate.of(2026, 3, 3), DayStatus.MISSED, changed = true)
        )
        compose.setContent {
            HeavyDutyTheme {
                HdMonthGrid(month = march, today = today, days = days, onDayClick = { tapped += it }, onMonthChange = {})
            }
        }

        compose.onNodeWithText("Marzo 2026").assertIsDisplayed()
        compose.onNodeWithContentDescription("lunes 2 marzo, entrenado, 2 rutinas").assertIsDisplayed()
        compose.onNodeWithContentDescription("martes 3 marzo, no entrenado, 1 rutina, Cambiado solo este día").performClick()

        assertEquals(listOf(LocalDate.of(2026, 3, 3)), tapped)
    }

    @Test
    fun `a past month offers going back to today's`() {
        val shown = mutableListOf<YearMonth>()
        compose.setContent {
            HeavyDutyTheme {
                HdMonthGrid(month = march.minusMonths(2), today = today, days = emptyMap(), onDayClick = {
                }, onMonthChange = { shown += it })
            }
        }

        compose.onNodeWithText("Hoy").performClick()
        compose.onNodeWithContentDescription("Mes siguiente").performClick()

        assertEquals(listOf(march, march.minusMonths(1)), shown)
    }
}
