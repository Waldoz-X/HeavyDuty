package com.example.heavyduty.core.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.heavyduty.core.domain.model.WeightUnit
import com.example.heavyduty.core.domain.model.label

/** "kg | lb": the unit a weight is in — a routine's exercise, or a logged set being corrected. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HdWeightUnitToggle(unit: WeightUnit, onUnitChange: (WeightUnit) -> Unit, modifier: Modifier = Modifier) {
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        WeightUnit.entries.forEachIndexed { index, option ->
            SegmentedButton(
                selected = unit == option,
                onClick = { onUnitChange(option) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = WeightUnit.entries.size),
                label = { Text(option.label) }
            )
        }
    }
}
