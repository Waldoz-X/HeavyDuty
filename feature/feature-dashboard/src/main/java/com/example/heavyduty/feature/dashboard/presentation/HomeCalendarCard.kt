package com.example.heavyduty.feature.dashboard.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.heavyduty.core.common.R
import com.example.heavyduty.core.domain.model.CalendarViewMode
import com.example.heavyduty.core.domain.model.PlanDay
import com.example.heavyduty.core.ui.components.HdCard
import com.example.heavyduty.core.ui.components.HdMonthGrid
import com.example.heavyduty.core.ui.components.HdViewModeToggle
import com.example.heavyduty.core.ui.components.markColor
import com.example.heavyduty.feature.dashboard.domain.model.DayPlanUi

/**
 * The home screen's calendar: the week strip, or the whole month, as the lifter last chose. In
 * month view a tap on a date opens its detail (see [DayDetailSheet]).
 */
@Composable
internal fun HomeCalendarCard(uiState: DashboardUiState, onEvent: (DashboardUiEvent) -> Unit, modifier: Modifier = Modifier) {
    HdCard(modifier = modifier) {
        HdViewModeToggle(
            mode = uiState.calendarView,
            onModeChange = { onEvent(DashboardUiEvent.OnCalendarViewChange(it)) },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(modifier = Modifier.height(8.dp))
        val month = uiState.month
        if (uiState.calendarView == CalendarViewMode.MONTH && month != null) {
            HdMonthGrid(
                month = month.month,
                today = month.today,
                days = month.days.mapValues { (_, day) -> day.toPlanDay() },
                onDayClick = { onEvent(DashboardUiEvent.OnDaySelect(it)) },
                onMonthChange = { onEvent(DashboardUiEvent.OnMonthChange(it)) },
                selected = uiState.selectedDate
            )
        } else {
            WeekStrip(uiState = uiState, onEvent = onEvent)
        }
    }
}

@Composable
private fun WeekStrip(uiState: DashboardUiState, onEvent: (DashboardUiEvent) -> Unit) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onEvent(DashboardUiEvent.OnWeekPrev) }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.dashboard_previous_week)
                )
            }
            Text(
                text = weekOffsetLabel(uiState.weekOffset),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            IconButton(onClick = { onEvent(DashboardUiEvent.OnWeekNext) }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.dashboard_next_week)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            uiState.weekPlan.forEach { day -> DayColumn(day = day) }
        }
    }
}

@Composable
private fun weekOffsetLabel(offset: Int): String = when {
    offset == 0 -> stringResource(R.string.dashboard_week_current)
    offset == -1 -> stringResource(R.string.dashboard_week_last)
    offset == 1 -> stringResource(R.string.dashboard_week_upcoming)
    offset < 0 -> pluralStringResource(R.plurals.dashboard_weeks_ago, -offset, -offset)
    else -> pluralStringResource(R.plurals.dashboard_weeks_ahead, offset, offset)
}

@Composable
private fun DayColumn(day: DayPlanUi, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(
            text = day.dayLetter,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (day.isToday) MaterialTheme.colorScheme.primary else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = day.dayNumber.toString(),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal
                ),
                color = if (day.isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        val dotColor = day.status.markColor()
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
    }
}

private fun DayPlanUi.toPlanDay() = PlanDay(
    date = date,
    routines = routines,
    trainedSessions = trainedSessions,
    hasDateChanges = hasDateChanges,
    isToday = isToday,
    status = status
)
