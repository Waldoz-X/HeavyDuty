package com.example.heavyduty.feature.dashboard.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.heavyduty.core.common.R
import com.example.heavyduty.core.domain.model.PlannedRoutine
import com.example.heavyduty.core.domain.model.WorkoutSession
import com.example.heavyduty.core.ui.theme.overlay
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date

/**
 * One date of the month view: the routines planned for it, which were done, and the workouts
 * finished that day. Today's pending routines can be started from here, like on the Today card.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DayDetailSheet(date: LocalDate, uiState: DashboardUiState, onEvent: (DashboardUiEvent) -> Unit) {
    val month = uiState.month ?: return
    val day = month.days[date]
    val workouts = month.workoutsByDate[date].orEmpty()
    val locale = LocalConfiguration.current.locales[0]
    ModalBottomSheet(
        onDismissRequest = { onEvent(DashboardUiEvent.OnDayDismiss) },
        containerColor = MaterialTheme.colorScheme.overlay
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = date.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", locale)).replaceFirstChar { it.titlecase(locale) },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            val routines = day?.routines.orEmpty()
            if (routines.isEmpty() && workouts.isEmpty()) {
                Text(
                    text = stringResource(R.string.calendar_day_nothing),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (routines.isNotEmpty()) {
                SectionLabel(stringResource(R.string.calendar_day_planned))
                routines.forEach { planned ->
                    if (day?.isToday == true) {
                        PlannedRoutineRow(
                            name = planned.routineName,
                            isCompleted = planned.isCompleted,
                            onStart = { onEvent(DashboardUiEvent.OnStartTodayRoutine(planned.routineId)) }
                        )
                    } else {
                        PlannedRoutineLine(planned)
                    }
                }
            }
            if (workouts.isNotEmpty()) {
                SectionLabel(stringResource(R.string.calendar_day_workouts))
                workouts.forEach { WorkoutLine(it) }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text = text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
}

/** A routine of a past or future day: its name, and a check when it was done. */
@Composable
private fun PlannedRoutineLine(planned: PlannedRoutine) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (planned.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = if (planned.isCompleted) stringResource(R.string.dashboard_completed) else null,
            tint = if (planned.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = planned.routineName,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** "18:42 · Pierna A · Fuerza · 62 min". */
@Composable
private fun WorkoutLine(session: WorkoutSession) {
    val name = session.sessionName.ifBlank { stringResource(R.string.history_workout_default) }
    val time = SimpleDateFormat("HH:mm", LocalConfiguration.current.locales[0]).format(Date(session.startTime))
    Column {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "$time · ${stringResource(R.string.duration_minutes, session.totalDurationSecs / SECONDS_PER_MINUTE)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private const val SECONDS_PER_MINUTE = 60
