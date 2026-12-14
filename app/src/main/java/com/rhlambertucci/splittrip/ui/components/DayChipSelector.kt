package com.rhlambertucci.splittrip.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rhlambertucci.splittrip.util.TripDateUtil

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayChipSelector(
    totalDays: Int,
    startDateIso: String,
    selectedDays: Set<Int>,
    onSelectionChange: (Set<Int>) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Dias incluídos"
) {
    val safeDays = maxOf(1, totalDays)
    val allDays = (1..safeDays).toSet()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (safeDays >= 3) {
                    TextButton(
                        onClick = { onSelectionChange(setOf(1, 2)) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Só dias 1–2")
                    }
                }
                TextButton(
                    onClick = {
                        onSelectionChange(if (selectedDays.size == safeDays) setOf(1) else allDays)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (selectedDays.size == safeDays) "Limpar" else "Todos ($safeDays)")
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (day in 1..safeDays) {
                val selected = day in selectedDays
                val shortDate = TripDateUtil.formatIsoToShortDay(startDateIso, day - 1)
                FilterChip(
                    selected = selected,
                    onClick = {
                        val next = if (selected) {
                            if (selectedDays.size > 1) selectedDays - day else selectedDays
                        } else {
                            selectedDays + day
                        }
                        onSelectionChange(next)
                    },
                    label = {
                        Text(
                            text = "Dia $day · $shortDate",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
    }
}
