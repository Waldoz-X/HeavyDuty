package com.example.heavyduty.feature.calendar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.heavyduty.core.common.R
import com.example.heavyduty.core.domain.model.MonthPlan
import com.example.heavyduty.core.domain.model.PlannedRoutine
import com.example.heavyduty.core.ui.components.HdCard
import com.example.heavyduty.core.ui.components.HdMonthGrid
import com.example.heavyduty.core.ui.components.labelResId
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * The weekly plan laid over a month's real dates. Tapping a date lists what it plans; one scrolling
 * list, so a long day never pushes anything off screen.
 */
@Composable
internal fun CalendarMonthView(
    month: MonthPlan,
    selectedDate: LocalDate?,
    onEvent: (CalendarUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item(key = "grid") {
            HdMonthGrid(
                month = month.month,
                today = month.today,
                days = month.days,
                onDayClick = { onEvent(CalendarUiEvent.OnDateSelect(it)) },
                onMonthChange = { onEvent(CalendarUiEvent.OnMonthChange(it)) },
                selected = selectedDate
            )
        }
        val day = selectedDate?.let { month.days[it] }
        if (selectedDate != null && day != null) {
            item(key = "date") { DateHeader(selectedDate, statusLabel = stringResource(day.status.labelResId)) }
            if (day.routines.isEmpty()) {
                item(key = "rest") {
                    Text(
                        text = stringResource(R.string.calendar_rest_day),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(day.routines, key = { "routine-${it.routineId}" }) { routine ->
                    DateRoutineItem(routine = routine, onClick = { onEvent(CalendarUiEvent.OnRoutineClick(routine.routineId)) })
                }
            }
        }
    }
}

@Composable
private fun DateHeader(date: LocalDate, statusLabel: String) {
    val locale = LocalConfiguration.current.locales[0]
    Text(
        text =
            date.format(DateTimeFormatter.ofPattern("EEEE d MMMM", locale)).replaceFirstChar { it.titlecase(locale) } + " · " + statusLabel,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun DateRoutineItem(routine: PlannedRoutine, onClick: () -> Unit) {
    HdCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Text(text = routine.routineName, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}
