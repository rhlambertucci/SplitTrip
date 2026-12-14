package com.rhlambertucci.splittrip.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rhlambertucci.splittrip.ui.theme.LocalSplitTripColors
import com.rhlambertucci.splittrip.util.TripDateUtil

/**
 * Signature visual move of Caderno de Pousada:
 * Displays per-day stay occupancy (D1..DN) and whether the guest has settled early.
 */
@Composable
fun OccupancyTimelineRibbon(
    totalDays: Int,
    presentDays: Set<Int>,
    isCheckedOut: Boolean,
    hasPostCheckoutDrift: Boolean,
    modifier: Modifier = Modifier
) {
    val safeTotal = maxOf(1, totalDays)
    val ext = LocalSplitTripColors.current
    val daysSummary = TripDateUtil.formatCompactDays(presentDays.toList())
    val settledCleanly = isCheckedOut && !hasPostCheckoutDrift
    val stateDesc = if (settledCleanly) "quitado" else "em aberto"

    if (safeTotal <= 12) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Estadia $daysSummary, $stateDesc" },
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (day in 1..safeTotal) {
                    val present = day in presentDays
                    val bgColor = when {
                        present && settledCleanly -> ext.creditContainer
                        present && hasPostCheckoutDrift -> ext.partialContainer
                        present -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    }
                    val fgColor = when {
                        present && settledCleanly -> ext.onCreditContainer
                        present && hasPostCheckoutDrift -> ext.onPartialContainer
                        present -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val borderColor = when {
                        present && settledCleanly -> ext.credit.copy(alpha = 0.55f)
                        present && hasPostCheckoutDrift -> ext.partial.copy(alpha = 0.65f)
                        present -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(bgColor)
                            .border(1.dp, borderColor, RoundedCornerShape(6.dp))
                            .padding(horizontal = 2.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "D$day",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (present) FontWeight.Bold else FontWeight.Medium,
                                color = fgColor,
                                maxLines = 1
                            )
                            if (present && settledCleanly && safeTotal <= 7) {
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = fgColor,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (settledCleanly && safeTotal > 7) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ext.creditContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = ext.onCreditContainer,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "$daysSummary quitados",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.onCreditContainer
                        )
                    }
                }
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Estadia $daysSummary, $stateDesc" },
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(5.dp)),
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                for (day in 1..safeTotal) {
                    val present = day in presentDays
                    val segmentColor = when {
                        present && settledCleanly -> ext.credit
                        present && hasPostCheckoutDrift -> ext.partial
                        present -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(segmentColor)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (settledCleanly) ext.creditContainer else MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (settledCleanly) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = ext.onCreditContainer,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = if (settledCleanly) "$daysSummary de $safeTotal dias · Quitado" else "$daysSummary de $safeTotal dias",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (settledCleanly) ext.onCreditContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
