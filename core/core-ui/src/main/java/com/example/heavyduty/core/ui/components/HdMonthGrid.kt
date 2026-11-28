package com.example.heavyduty.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.heavyduty.core.common.R
import com.example.heavyduty.core.domain.model.DayStatus
import com.example.heavyduty.core.domain.model.PlanDay
import com.example.heavyduty.core.domain.model.calendarWeeks
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

/**
 * A month as a Monday-first grid: each date with its day's mark (the same colors as the week
 * strip), two dots when more than one routine is planned and a dashed outline when the date has
 * changes of its own. Dates of the neighbouring months fill the first and last rows, dimmed.
 */
@Suppress("LongParameterList") // A calendar's state and its three navigation actions.
@Composable
fun HdMonthGrid(
    month: YearMonth,
    today: LocalDate,
    days: Map<LocalDate, PlanDay>,
    onDayClick: (LocalDate) -> Unit,
    onMonthChange: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
    selected: LocalDate? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        MonthHeader(month = month, today = today, onMonthChange = onMonthChange)
        WeekdayInitials()
        Spacer(modifier = Modifier.height(4.dp))
        month.calendarWeeks().forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    DayCell(
                        date = date,
                        inMonth = YearMonth.from(date) == month,
                        day = days[date],
                        isSelected = date == selected,
                        onClick = { onDayClick(date) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** The mark a day's [DayStatus] gets in every calendar view. */
@Composable
@ReadOnlyComposable
fun DayStatus.markColor(): Color = when (this) {
    DayStatus.COMPLETED -> MaterialTheme.colorScheme.primary
    DayStatus.MISSED -> MaterialTheme.colorScheme.error
    DayStatus.REST -> Color.Transparent
    DayStatus.TODAY_PENDING, DayStatus.UPCOMING -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = PENDING_MARK_ALPHA)
}

@Composable
private fun MonthHeader(month: YearMonth, today: LocalDate, onMonthChange: (YearMonth) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    Column {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onMonthChange(month.minusMonths(1)) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.calendar_previous_month))
            }
            Text(
                text = month.atDay(1).format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)).replaceFirstChar { it.titlecase(locale) },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).semantics { heading() }
            )
            IconButton(onClick = { onMonthChange(month.plusMonths(1)) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.calendar_next_month))
            }
        }
        if (YearMonth.from(today) != month) {
            TextButton(onClick = { onMonthChange(YearMonth.from(today)) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.calendar_go_today))
            }
        }
    }
}

@Composable
private fun WeekdayInitials() {
    val locale = LocalConfiguration.current.locales[0]
    Row(modifier = Modifier.fillMaxWidth().clearAndSetSemantics {}) {
        DayOfWeek.entries.forEach { day ->
            Text(
                text = day.getDisplayName(TextStyle.NARROW, locale),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun DayCell(
    date: LocalDate,
    inMonth: Boolean,
    day: PlanDay?,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shown = if (inMonth) day else null
    val description = dayDescription(date, day)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = CELL_MIN_HEIGHT)
            .padding(2.dp)
            .clip(MaterialTheme.shapes.small)
            .background(if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent)
            .dashedOutline(visible = shown?.hasDateChanges == true, color = MaterialTheme.colorScheme.tertiary)
            .then(
                if (inMonth) {
                    Modifier
                        .clickable(onClick = onClick)
                        .clearAndSetSemantics {
                            contentDescription = description
                            role = Role.Button
                            selected = isSelected
                        }
                } else {
                    Modifier.clearAndSetSemantics {}
                }
            )
            .padding(vertical = 4.dp)
    ) {
        DayNumber(number = date.dayOfMonth, isToday = shown?.isToday == true, inMonth = inMonth)
        Spacer(modifier = Modifier.height(3.dp))
        DayMarks(day = shown)
    }
}

@Composable
private fun DayNumber(number: Int, isToday: Boolean, inMonth: Boolean) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal),
            color = when {
                isToday -> MaterialTheme.colorScheme.onPrimary
                inMonth -> MaterialTheme.colorScheme.onSurface
                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = OTHER_MONTH_ALPHA)
            }
        )
    }
}

/** The day's status mark; doubled when more than one routine is planned. Empty space otherwise. */
@Composable
private fun DayMarks(day: PlanDay?) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(day?.routines?.size?.coerceIn(1, 2) ?: 1) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(day?.status?.markColor() ?: Color.Transparent)
            )
        }
    }
}

/** A dashed rounded outline: the date has changes of its own. */
private fun Modifier.dashedOutline(visible: Boolean, color: Color): Modifier = if (!visible) {
    this
} else {
    drawBehind {
        drawRoundRect(
            color = color,
            style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(DASH_ON, DASH_OFF))),
            cornerRadius = CornerRadius(6.dp.toPx())
        )
    }
}

/** "martes 4 de noviembre, entrenado, 2 rutinas, cambiado solo este día". */
@Composable
private fun dayDescription(date: LocalDate, day: PlanDay?): String {
    val locale = LocalConfiguration.current.locales[0]
    val dateText = date.format(DateTimeFormatter.ofPattern("EEEE d MMMM", locale))
    if (day == null) return dateText
    val parts = buildList {
        add(stringResource(day.status.labelResId))
        if (day.routines.isNotEmpty()) add(pluralStringResource(R.plurals.a11y_calendar_day_routines, day.routines.size, day.routines.size))
        if (day.hasDateChanges) add(stringResource(R.string.calendar_date_changed))
    }
    return stringResource(R.string.a11y_calendar_day, dateText, parts.joinToString(", "))
}

/** How a day's status reads aloud and in lists: "entrenado", "descanso"… */
val DayStatus.labelResId: Int
    get() = when (this) {
        DayStatus.COMPLETED -> R.string.calendar_status_completed
        DayStatus.MISSED -> R.string.calendar_status_missed
        DayStatus.REST -> R.string.calendar_status_rest
        DayStatus.UPCOMING -> R.string.calendar_status_upcoming
        DayStatus.TODAY_PENDING -> R.string.calendar_status_today_pending
    }

private const val PENDING_MARK_ALPHA = 0.4f
private const val OTHER_MONTH_ALPHA = 0.4f
private const val DASH_ON = 6f
private const val DASH_OFF = 4f
private val CELL_MIN_HEIGHT = 44.dp
