package com.example.heavyduty.core.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.heavyduty.core.common.R
import com.example.heavyduty.core.domain.model.CalendarViewMode

/** "Semana | Mes": how a calendar is shown. The selected one is announced as selected. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HdViewModeToggle(mode: CalendarViewMode, onModeChange: (CalendarViewMode) -> Unit, modifier: Modifier = Modifier) {
    val modes = CalendarViewMode.entries
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        modes.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == mode,
                onClick = { onModeChange(option) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                // The label alone: a check mark would make "Semana" too wide for a card header.
                icon = {}
            ) {
                Text(
                    stringResource(
                        when (option) {
                            CalendarViewMode.WEEK -> R.string.calendar_view_week
                            CalendarViewMode.MONTH -> R.string.calendar_view_month
                        }
                    )
                )
            }
        }
    }
}
