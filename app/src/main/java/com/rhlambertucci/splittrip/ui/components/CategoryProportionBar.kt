package com.rhlambertucci.splittrip.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rhlambertucci.splittrip.model.ExpenseCategory
import com.rhlambertucci.splittrip.ui.theme.LocalSplitTripColors
import com.rhlambertucci.splittrip.util.TripDateUtil

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryProportionBar(
    categories: List<ExpenseCategory>,
    categoryTotals: Map<String, Double>,
    modifier: Modifier = Modifier
) {
    val ext = LocalSplitTripColors.current
    val nonZero = categories
        .mapNotNull { cat ->
            val value = categoryTotals[cat.id] ?: 0.0
            if (value > 0.005) cat to value else null
        }
        .sortedByDescending { it.second }

    if (nonZero.isEmpty()) return

    val grandTotal = nonZero.sumOf { it.second }
    if (grandTotal <= 0.0) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            nonZero.forEach { (cat, value) ->
                val weight = (value / grandTotal).toFloat().coerceAtLeast(0.03f)
                Box(
                    modifier = Modifier
                        .weight(weight)
                        .fillMaxHeight()
                        .background(ext.colorForCategory(cat.id))
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            nonZero.forEach { (cat, value) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(ext.colorForCategory(cat.id))
                    )
                    Text(
                        text = "${cat.name} ${TripDateUtil.formatBrl(value)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
