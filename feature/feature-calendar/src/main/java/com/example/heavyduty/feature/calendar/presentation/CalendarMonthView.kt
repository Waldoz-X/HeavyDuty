package com.example.heavyduty.feature.calendar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.heavyduty.core.common.R
import com.example.heavyduty.core.domain.model.MonthPlan
import com.example.heavyduty.core.domain.model.PlanDay
import com.example.heavyduty.core.domain.model.PlannedRoutine
import com.example.heavyduty.core.domain.model.Routine
import com.example.heavyduty.core.ui.components.HdCard
import com.example.heavyduty.core.ui.components.HdMonthGrid
import com.example.heavyduty.core.ui.components.HdTextButton
import com.example.heavyduty.core.ui.components.HdTonalButton
import com.example.heavyduty.core.ui.components.labelResId
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * The weekly plan laid over a month's real dates. A tapped date lists what it plans and can be
 * changed for that date only — the weekly plan stays as it is. One scrolling list, so a long day
 * or the routine picker never pushes anything off screen.
 */
@Suppress("LongParameterList") // The month, what's open on it, the routines to pick from, and its events.
@Composable
internal fun CalendarMonthView(
    month: MonthPlan,
    selectedDate: LocalDate?,
    routines: List<Routine>,
    isPickingRoutine: Boolean,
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
        if (day != null) dateSection(day, routines, isPickingRoutine, onEvent)
    }
}

/** The tapped date: its routines (each removable for that date only), adding one, and going back to the weekly plan. */
private fun LazyListScope.dateSection(
    day: PlanDay,
    routines: List<Routine>,
    isPickingRoutine: Boolean,
    onEvent: (CalendarUiEvent) -> Unit
) {
    val date = day.date
    item(key = "date") { DateHeader(day = day, onReset = { onEvent(CalendarUiEvent.OnResetDate(date)) }) }
    if (day.routines.isEmpty()) {
        item(key = "rest") {
            Text(
                text = stringResource(R.string.calendar_rest_day),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    items(day.routines, key = { "routine-${it.routineId}" }) { routine ->
        DateRoutineItem(
            routine = routine,
            onClick = { onEvent(CalendarUiEvent.OnRoutineClick(routine.routineId)) },
            onRemove = { onEvent(CalendarUiEvent.OnRemoveFromDate(date, routine.routineId)) }
        )
    }
    item(key = "add") {
        HdTonalButton(
            text = stringResource(R.string.calendar_add_to_date),
            onClick = { onEvent(CalendarUiEvent.OnToggleRoutinePicker) },
            icon = Icons.Default.Add,
            modifier = Modifier.fillMaxWidth()
        )
    }
    if (isPickingRoutine) {
        item(key = "picker") {
            // Routines already planned that day aren't offered again.
            val planned = day.routines.mapTo(HashSet()) { it.routineId }
            RoutinePicker(
                routines = routines.filterNot { it.id in planned },
                onRoutinePick = { onEvent(CalendarUiEvent.OnAddToDate(date, it.id)) }
            )
        }
    }
}

@Composable
private fun DateHeader(day: PlanDay, onReset: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    Column {
        Text(
            text = day.date.format(DateTimeFormatter.ofPattern("EEEE d MMMM", locale)).replaceFirstChar { it.titlecase(locale) } +
                " · " + stringResource(day.status.labelResId),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (day.hasDateChanges) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.calendar_date_changed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
                HdTextButton(text = stringResource(R.string.calendar_back_to_weekly), onClick = onReset, icon = Icons.Default.Restore)
            }
        }
    }
}

/** A routine of the date: open it, or take it off this date only. */
@Composable
private fun DateRoutineItem(routine: PlannedRoutine, onClick: () -> Unit, onRemove: () -> Unit) {
    HdCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = routine.routineName, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                if (routine.isAddedForDate) {
                    Text(
                        text = stringResource(R.string.calendar_date_only),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.calendar_remove_for_date),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
