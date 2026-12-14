package com.rhlambertucci.splittrip.ui.screens.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rhlambertucci.splittrip.domain.SplitCalculator
import com.rhlambertucci.splittrip.model.ExpenseCategory
import com.rhlambertucci.splittrip.model.Participant
import com.rhlambertucci.splittrip.model.Trip
import com.rhlambertucci.splittrip.model.TripBundle
import com.rhlambertucci.splittrip.ui.components.CategoryProportionBar
import com.rhlambertucci.splittrip.ui.components.ConfirmActionDialog
import com.rhlambertucci.splittrip.ui.components.DayChipSelector
import com.rhlambertucci.splittrip.ui.components.EmptyStateView
import com.rhlambertucci.splittrip.ui.components.MoneyText
import com.rhlambertucci.splittrip.ui.components.OccupancyTimelineRibbon
import com.rhlambertucci.splittrip.ui.theme.LocalSplitTripColors
import com.rhlambertucci.splittrip.util.TripDateUtil
import kotlin.math.abs

@Composable
fun OverviewTab(
    bundle: TripBundle,
    calculation: SplitCalculator.TripCalculation,
    onAddParticipantClick: () -> Unit,
    onEditParticipant: (Participant) -> Unit,
    onDeleteParticipant: (Participant) -> Unit,
    onOpenFinalSettlement: () -> Unit,
    onOpenPartialCheckout: (List<String>?) -> Unit,
    modifier: Modifier = Modifier
) {
    var participantToDelete by remember { mutableStateOf<Participant?>(null) }

    if (bundle.participants.isEmpty()) {
        EmptyStateView(
            icon = Icons.Rounded.GroupAdd,
            title = "Adicione quem vai na viagem",
            description = "Cadastre os participantes ou casais, marque os dias exatos de estadia (D1..D${bundle.trip.totalDays}) e defina eventuais restrições de categoria.",
            actionLabel = "Adicionar participante",
            onActionClick = onAddParticipantClick,
            modifier = modifier
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            TripOverviewHeroCard(
                bundle = bundle,
                calculation = calculation,
                onOpenPartialCheckout = { onOpenPartialCheckout(null) },
                onOpenFinalSettlement = onOpenFinalSettlement
            )
        }

        if (calculation.dayBreakdowns.isNotEmpty()) {
            item {
                DailyOccupancyStrip(
                    dayBreakdowns = calculation.dayBreakdowns
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pessoas e Grupos",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${bundle.participants.size} ${if (bundle.participants.size == 1) "pessoa" else "pessoas"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(calculation.groupSummaries, key = { it.groupKey }) { group ->
            GroupLedgerCard(
                trip = bundle.trip,
                group = group,
                onEditMember = onEditParticipant,
                onDeleteMember = { participantToDelete = it },
                onStartPartialCheckout = {
                    onOpenPartialCheckout(group.members.map { it.participant.id })
                }
            )
        }
    }

    participantToDelete?.let { target ->
        ConfirmActionDialog(
            title = "Remover participante?",
            message = "Remover \"${target.name}\" recalculará a divisão dos dias em que estava presente.",
            confirmLabel = "Remover",
            onDismiss = { participantToDelete = null },
            onConfirm = {
                onDeleteParticipant(target)
                participantToDelete = null
            }
        )
    }
}

@Composable
private fun TripOverviewHeroCard(
    bundle: TripBundle,
    calculation: SplitCalculator.TripCalculation,
    onOpenPartialCheckout: () -> Unit,
    onOpenFinalSettlement: () -> Unit
) {
    val trip = bundle.trip
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Total da viagem",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    MoneyText(
                        amount = calculation.totalExpenses,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Text(
                        text = "${trip.totalDays} ${if (trip.totalDays == 1) "dia" else "dias"}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (calculation.lodgingTotal > 0.0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Hospedagem",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MoneyText(
                            amount = calculation.lodgingTotal,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Diária média",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MoneyText(
                            amount = calculation.averageDailyLodging,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            CategoryProportionBar(
                categories = trip.allCategories(),
                categoryTotals = calculation.categoryTotals
            )

            val stackButtons = LocalDensity.current.fontScale >= 1.2f
            if (stackButtons) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onOpenPartialCheckout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Acerto de saída")
                    }
                    Button(
                        onClick = onOpenFinalSettlement,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Acerto final")
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onOpenPartialCheckout,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Acerto de saída",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = onOpenFinalSettlement,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Acerto final",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyOccupancyStrip(
    dayBreakdowns: List<SplitCalculator.DayBreakdown>
) {
    val ext = LocalSplitTripColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Rateio por dia do calendário",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            dayBreakdowns.forEach { day ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (day.allPresentCheckedOut) ext.settledSurface else MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Dia ${day.dayNumber} · ${day.dateLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${day.presentParticipantIds.size} presentes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MoneyText(
                            amount = day.costPerFullWeight,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupLedgerCard(
    trip: Trip,
    group: SplitCalculator.GroupSummary,
    onEditMember: (Participant) -> Unit,
    onDeleteMember: (Participant) -> Unit,
    onStartPartialCheckout: () -> Unit
) {
    val ext = LocalSplitTripColors.current
    val isSingle = group.members.size == 1
    val primaryMember = group.members.first().participant
    val presentDaysSet = group.members.flatMap { it.participant.presentDays }.toSet()
    val isPartialGuest = presentDaysSet.size < trip.totalDays
    val settledCleanly = group.isCheckedOut && !group.hasPostCheckoutDrift

    val containerColor = if (settledCleanly) {
        ext.settledSurface
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(
            width = 1.dp,
            color = if (group.hasPostCheckoutDrift) ext.partial else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = group.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (settledCleanly) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = ext.creditContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = ext.onCreditContainer,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Quitado",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.onCreditContainer
                                    )
                                }
                            }
                        } else if (group.hasPostCheckoutDrift) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = ext.partialContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = ext.onPartialContainer,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Alterado após saída",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.onPartialContainer
                                    )
                                }
                            }
                        }
                    }

                    val staySubtitle = buildString {
                        append(TripDateUtil.formatCompactDays(presentDaysSet.toList()))
                        if (!isSingle) {
                            append(" · ")
                            append(group.members.joinToString(", ") { it.participant.name })
                        }
                        if (isSingle && abs(primaryMember.weight - 1.0) > 0.01) {
                            val weightLabel = if (primaryMember.weight == 0.0) "Isento" else "${primaryMember.weight}x"
                            append(" · Peso $weightLabel")
                        }
                    }
                    Text(
                        text = staySubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isSingle) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = { onEditMember(primaryMember) }) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Editar ${primaryMember.name}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteMember(primaryMember) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remover ${primaryMember.name}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            if (!isSingle) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    group.members.forEach { memberSummary ->
                        val p = memberSummary.participant
                        val weightSuffix = if (abs(p.weight - 1.0) > 0.01) " (${p.weight}x)" else ""
                        FilterChip(
                            selected = false,
                            onClick = { onEditMember(p) },
                            label = {
                                Text(
                                    text = "${p.name}$weightSuffix",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Editar ${p.name}",
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            OccupancyTimelineRibbon(
                totalDays = trip.totalDays,
                presentDays = presentDaysSet,
                isCheckedOut = group.isCheckedOut,
                hasPostCheckoutDrift = group.hasPostCheckoutDrift
            )

            // Paired mathematical proof & status pill
            val statusBg = when {
                settledCleanly -> ext.creditContainer
                group.netBalance > 0.009 -> ext.creditContainer
                group.netBalance < -0.009 -> ext.debtContainer
                else -> ext.creditContainer
            }
            val statusFg = when {
                settledCleanly -> ext.onCreditContainer
                group.netBalance > 0.009 -> ext.onCreditContainer
                group.netBalance < -0.009 -> ext.onDebtContainer
                else -> ext.onCreditContainer
            }
            val balanceHeadline = when {
                settledCleanly -> "Quitado (Acerto parcial)"
                group.netBalance > 0.009 -> "A receber"
                group.netBalance < -0.009 -> "A pagar"
                else -> "Quitado"
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = statusBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = balanceHeadline,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = statusFg,
                            modifier = Modifier.weight(1f)
                        )
                        if (!settledCleanly && abs(group.netBalance) > 0.009) {
                            MoneyText(
                                amount = abs(group.netBalance),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = statusFg
                            )
                        }
                    }
                    Text(
                        text = "Parte ${TripDateUtil.formatBrl(group.totalFairShare)} · Pago ${TripDateUtil.formatBrl(group.totalExpensesPaid)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = statusFg.copy(alpha = 0.9f)
                    )
                }
            }

            if (isPartialGuest && !settledCleanly && abs(group.netBalance) > 0.009) {
                OutlinedButton(
                    onClick = onStartPartialCheckout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Fazer acerto de saída (${TripDateUtil.formatCompactDays(presentDaysSet.toList())})")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ParticipantEditorSheet(
    trip: Trip,
    initialParticipant: Participant?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        groupName: String?,
        presentDays: Set<Int>,
        weight: Double,
        excludedCategoryIds: Set<String>
    ) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(initialParticipant) { mutableStateOf(initialParticipant?.name.orEmpty()) }
    var groupName by remember(initialParticipant) { mutableStateOf(initialParticipant?.groupName.orEmpty()) }
    var presentDays by remember(initialParticipant, trip.totalDays) {
        val defaultDays = (1..maxOf(1, trip.totalDays)).toSet()
        mutableStateOf(
            initialParticipant?.presentDays?.filter { it in 1..trip.totalDays }?.toSet()
                ?.ifEmpty { defaultDays } ?: defaultDays
        )
    }
    var weight by remember(initialParticipant) {
        mutableDoubleStateOf(initialParticipant?.weight ?: 1.0)
    }
    var excludedIds by remember(initialParticipant) {
        mutableStateOf(initialParticipant?.excludedCategoryIds ?: emptySet())
    }
    var nameError by remember { mutableStateOf(false) }

    val categories: List<ExpenseCategory> = trip.allCategories()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialParticipant == null) "Novo participante" else "Editar participante",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (initialParticipant != null && onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remover participante",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = false
                },
                label = { Text("Nome") },
                placeholder = { Text("Ex: Diego") },
                isError = nameError,
                supportingText = if (nameError) {
                    { Text("Informe o nome do participante.") }
                } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = groupName,
                onValueChange = { groupName = it },
                label = { Text("Grupo / Casal / Família (opcional)") },
                placeholder = { Text("Ex: Casal (Diego & Bia)") },
                supportingText = {
                    Text("Quem compartilha o mesmo nome de grupo consolida um único Pix nos acertos.")
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            DayChipSelector(
                totalDays = trip.totalDays,
                startDateIso = trip.startDateIso,
                selectedDays = presentDays,
                onSelectionChange = { presentDays = it },
                title = "Dias em que ficará na viagem"
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Peso no rateio",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val weightOptions = listOf(1.0 to "Adulto (1x)", 0.5 to "Meia (0,5x)", 0.0 to "Isento (0x)")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    weightOptions.forEachIndexed { idx, (value, label) ->
                        SegmentedButton(
                            selected = abs(weight - value) < 0.01,
                            onClick = { weight = value },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = weightOptions.size)
                        ) {
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Categorias que participa",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Desmarque o que esta pessoa não consome (ex: bebidas alcoólicas).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val included = cat.id !in excludedIds
                        FilterChip(
                            selected = included,
                            onClick = {
                                excludedIds = if (included) excludedIds + cat.id else excludedIds - cat.id
                            },
                            label = { Text(cat.name) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Cancelar")
                }
                Button(
                    onClick = {
                        if (name.trim().isEmpty()) {
                            nameError = true
                        } else {
                            onSave(
                                name.trim(),
                                groupName.trim().takeIf { it.isNotEmpty() },
                                presentDays,
                                weight,
                                excludedIds
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(if (initialParticipant == null) "Adicionar" else "Salvar")
                }
            }
        }
    }
}
