package com.rhlambertucci.splittrip.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rhlambertucci.splittrip.domain.SplitCalculator
import com.rhlambertucci.splittrip.model.DefaultCategories
import com.rhlambertucci.splittrip.model.RecordedTransfer
import com.rhlambertucci.splittrip.model.SettlementRecord
import com.rhlambertucci.splittrip.model.TripBundle
import com.rhlambertucci.splittrip.ui.components.ConfirmActionDialog
import com.rhlambertucci.splittrip.ui.components.MoneyText
import com.rhlambertucci.splittrip.ui.theme.LocalSplitTripColors
import com.rhlambertucci.splittrip.ui.viewmodel.TripViewModel
import com.rhlambertucci.splittrip.util.TripDateUtil
import com.rhlambertucci.splittrip.util.WhatsAppShareFormatter
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettlementScreen(
    viewModel: TripViewModel,
    initialMode: Int = 0,
    preselectedParticipantIds: List<String> = emptyList(),
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bundle by viewModel.selectedTripBundle.collectAsStateWithLifecycle()
    val calculation by viewModel.tripCalculation.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var activeMode by rememberSaveable(initialMode) { mutableIntStateOf(initialMode.coerceIn(0, 1)) }
    var recordToReopen by remember { mutableStateOf<SettlementRecord?>(null) }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Acertos e Fechamento",
                            style = MaterialTheme.typography.titleLarge
                        )
                        bundle?.trip?.let { trip ->
                            Text(
                                text = trip.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                    }
                },
                actions = {
                    val currentBundle = bundle
                    val currentCalc = calculation
                    if (currentBundle != null && currentCalc != null) {
                        IconButton(
                            onClick = {
                                shareTextIntent(
                                    context,
                                    WhatsAppShareFormatter.formatFinalSummary(currentBundle, currentCalc)
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Compartilhar resumo")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        modifier = modifier
    ) { paddingValues ->
        val currentBundle = bundle
        val currentCalc = calculation
        if (currentBundle == null || currentCalc == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    SegmentedButton(
                        selected = activeMode == 0,
                        onClick = { activeMode = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text("Acerto final")
                    }
                    SegmentedButton(
                        selected = activeMode == 1,
                        onClick = { activeMode = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text("Acerto de saída")
                    }
                }

                AnimatedContent(
                    targetState = activeMode,
                    transitionSpec = {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                    },
                    label = "settlementModeTransition"
                ) { mode ->
                    when (mode) {
                        0 -> FinalSettlementContent(
                            bundle = currentBundle,
                            calculation = currentCalc,
                            onShareFinal = {
                                shareTextIntent(
                                    context,
                                    WhatsAppShareFormatter.formatFinalSummary(currentBundle, currentCalc)
                                )
                            },
                            onSharePartial = { record ->
                                shareTextIntent(
                                    context,
                                    WhatsAppShareFormatter.formatPartialCheckoutSummary(currentBundle, record, currentCalc)
                                )
                            },
                            onReopenPartial = { recordToReopen = it },
                            onGoToPartialCheckout = { activeMode = 1 }
                        )

                        else -> PartialCheckoutContent(
                            bundle = currentBundle,
                            calculation = currentCalc,
                            preselectedIds = preselectedParticipantIds,
                            onConfirmCheckout = { title, ids, transfers, note ->
                                viewModel.confirmPartialCheckout(
                                    title = title,
                                    settledParticipantIds = ids,
                                    transfers = transfers,
                                    note = note
                                ) { savedRecord ->
                                    activeMode = 0
                                    coroutineScope.launch {
                                        val res = snackbarHostState.showSnackbar(
                                            message = "Acerto de saída registrado e abatido do caixa final.",
                                            actionLabel = "WhatsApp",
                                            duration = SnackbarDuration.Long
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            val latestBundle = viewModel.selectedTripBundle.value ?: currentBundle
                                            val latestCalc = viewModel.tripCalculation.value ?: currentCalc
                                            shareTextIntent(
                                                context,
                                                WhatsAppShareFormatter.formatPartialCheckoutSummary(
                                                    latestBundle,
                                                    savedRecord,
                                                    latestCalc
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    recordToReopen?.let { record ->
        ConfirmActionDialog(
            title = "Reabrir acerto parcial?",
            message = "Reabrir \"${record.title}\" desfaz os Pix registrados neste acerto para que você possa incluir novas notas ou recalcular a saída.",
            confirmLabel = "Reabrir",
            isDestructive = false,
            onDismiss = { recordToReopen = null },
            onConfirm = {
                viewModel.reopenSettlement(record.id)
                recordToReopen = null
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Acerto parcial reaberto.")
                }
            }
        )
    }
}

@Composable
private fun FinalSettlementContent(
    bundle: TripBundle,
    calculation: SplitCalculator.TripCalculation,
    onShareFinal: () -> Unit,
    onSharePartial: (SettlementRecord) -> Unit,
    onReopenPartial: (SettlementRecord) -> Unit,
    onGoToPartialCheckout: () -> Unit
) {
    val ext = LocalSplitTripColors.current
    val remainingToSettle = calculation.finalTransfers.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = if (calculation.finalTransfers.isEmpty()) {
                        ext.creditContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    }
                ),
                border = BorderStroke(
                    1.dp,
                    if (calculation.finalTransfers.isEmpty()) ext.credit.copy(alpha = 0.4f)
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (calculation.finalTransfers.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = ext.onCreditContainer,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Contas zeradas",
                            style = MaterialTheme.typography.headlineSmall,
                            color = ext.onCreditContainer
                        )
                        Text(
                            text = if (bundle.settlements.isNotEmpty()) {
                                "Todos os saldos foram quitados considerando os acertos parciais já realizados."
                            } else {
                                "Cada participante já pagou proporcionalmente a sua estadia. Não há transferências pendentes."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.onCreditContainer,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Total pendente no fechamento final",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MoneyText(
                            amount = remainingToSettle,
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${calculation.finalTransfers.size} ${if (calculation.finalTransfers.size == 1) "transferência Pix necessária" else "transferências Pix necessárias"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        if (calculation.finalTransfers.isNotEmpty()) {
            item {
                Text(
                    text = "Transferências finais sugeridas (Pix)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            items(calculation.finalTransfers) { transfer ->
                FinalTransferCard(transfer = transfer)
            }
        }

        if (bundle.settlements.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Acertos parciais já realizados",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            items(bundle.settlements, key = { it.id }) { record ->
                RecordedSettlementCard(
                    record = record,
                    onShare = { onSharePartial(record) },
                    onReopen = { onReopenPartial(record) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onShareFinal,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Compartilhar resumo final no WhatsApp")
            }

            if (calculation.finalTransfers.isNotEmpty() && calculation.groupSummaries.any { !it.isCheckedOut }) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onGoToPartialCheckout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Registrar novo acerto de saída parcial")
                }
            }
        }
    }
}

@Composable
private fun FinalTransferCard(
    transfer: SplitCalculator.SuggestedTransfer
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = transfer.fromLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Pix para ${transfer.toLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            MoneyText(
                amount = transfer.amount,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun RecordedSettlementCard(
    record: SettlementRecord,
    onShare: () -> Unit,
    onReopen: () -> Unit
) {
    val ext = LocalSplitTripColors.current
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = ext.settledSurface),
        border = BorderStroke(1.dp, ext.credit.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = TripDateUtil.formatMillisToBrDateTime(record.createdAtMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = ext.creditContainer
                ) {
                    Text(
                        text = "Quitado",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.onCreditContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            record.transfers.forEach { t ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = t.fromLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "para",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = t.toLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    MoneyText(
                        amount = t.amount,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = ext.onCreditContainer
                    )
                }
            }

            if (record.note.isNotBlank()) {
                Text(
                    text = record.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onShare,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("WhatsApp")
                }
                Spacer(modifier = Modifier.width(4.dp))
                TextButton(
                    onClick = onReopen,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reabrir")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PartialCheckoutContent(
    bundle: TripBundle,
    calculation: SplitCalculator.TripCalculation,
    preselectedIds: List<String>,
    onConfirmCheckout: (
        title: String,
        settledIds: List<String>,
        transfers: List<RecordedTransfer>,
        note: String
    ) -> Unit
) {
    val ext = LocalSplitTripColors.current
    val unsettledGroups = remember(calculation.groupSummaries) {
        calculation.groupSummaries
            .filter { !it.isCheckedOut || it.hasPostCheckoutDrift }
            .sortedBy { group -> group.members.flatMap { it.participant.presentDays }.distinct().size }
    }

    val initialSelection = remember(preselectedIds, unsettledGroups) {
        val pre = preselectedIds.toSet()
        if (pre.isNotEmpty()) pre
        else {
            val earlyGroup = unsettledGroups.firstOrNull { g ->
                g.members.flatMap { it.participant.presentDays }.distinct().size < bundle.trip.totalDays
            } ?: unsettledGroups.firstOrNull()
            earlyGroup?.members?.map { it.participant.id }?.toSet() ?: emptySet()
        }
    }

    var selectedIds by remember(initialSelection) { mutableStateOf(initialSelection) }
    var selectIndividualMode by remember { mutableStateOf(false) }

    val proposal = remember(bundle, selectedIds) {
        SplitCalculator.proposePartialCheckout(bundle, selectedIds)
    }

    val editableTransfers = remember(proposal) {
        mutableStateListOf<RecordedTransfer>().apply {
            proposal?.suggestedTransfers?.let { addAll(it) }
        }
    }
    var note by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val remainingGroupOptions = remember(calculation.groupSummaries, selectedIds) {
        calculation.groupSummaries.filter { group ->
            group.members.none { it.participant.id in selectedIds }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (unsettledGroups.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = ext.creditContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = ext.onCreditContainer,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "Todos os participantes já fecharam saída",
                            style = MaterialTheme.typography.titleMedium,
                            color = ext.onCreditContainer,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Consulte a aba Acerto final para revisar ou reabrir algum acerto parcial.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.onCreditContainer,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            return@LazyColumn
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quem está indo embora?",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = { selectIndividualMode = !selectIndividualMode },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (selectIndividualMode) "Por grupo" else "Por pessoa")
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!selectIndividualMode) {
                        unsettledGroups.forEach { group ->
                            val memberIds = group.members.map { it.participant.id }.toSet()
                            val isSelected = memberIds.isNotEmpty() && memberIds.all { it in selectedIds }
                            val daysCount = group.members.flatMap { it.participant.presentDays }.distinct().size
                            val tag = if (daysCount < bundle.trip.totalDays) " (${daysCount}d)" else ""
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedIds = if (isSelected) selectedIds - memberIds else memberIds
                                    validationError = null
                                },
                                label = { Text("${group.displayName}$tag") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    } else {
                        bundle.participants
                            .filter { it.id !in calculation.checkedOutParticipantIds }
                            .forEach { p ->
                                val isSelected = p.id in selectedIds
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedIds = if (isSelected) selectedIds - p.id else selectedIds + p.id
                                        validationError = null
                                    },
                                    label = { Text("${p.name} (${p.presentDays.size}d)") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                    }
                }
            }
        }

        if (proposal != null) {
            item {
                val isOwed = proposal.netBalanceToSettle < -0.009
                val isCreditor = proposal.netBalanceToSettle > 0.009
                val statusContainer = when {
                    isOwed -> ext.debtContainer
                    isCreditor -> ext.creditContainer
                    else -> ext.creditContainer
                }
                val statusFg = when {
                    isOwed -> ext.onDebtContainer
                    isCreditor -> ext.onCreditContainer
                    else -> ext.onCreditContainer
                }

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
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Extrato de saída — ${proposal.departingLabel}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val daysPresent = proposal.departingParticipants
                            .flatMap { it.participant.presentDays }
                            .distinct()
                            .sorted()
                        Text(
                            text = "Dias presentes: ${TripDateUtil.formatCompactDays(daysPresent)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        proposal.categoryShares.entries
                            .filter { it.value > 0.005 }
                            .sortedByDescending { it.value }
                            .forEach { (catId, value) ->
                                val catName = DefaultCategories.findById(
                                    catId,
                                    bundle.trip.customCategories
                                ).name
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Parte em $catName",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    MoneyText(
                                        amount = value,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Total da parte justa",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            MoneyText(
                                amount = proposal.totalFairShare,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Já pago diretamente",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            MoneyText(
                                amount = proposal.totalExpensesPaid,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.credit
                            )
                        }

                        if (abs(proposal.alreadySettledNet) > 0.009) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Acertos anteriores",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                MoneyText(
                                    amount = proposal.alreadySettledNet,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = statusContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when {
                                        isOwed -> "Saldo a pagar na saída"
                                        isCreditor -> "Reembolso a receber na saída"
                                        else -> "Saldo zerado na saída"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = statusFg
                                )
                                MoneyText(
                                    amount = abs(proposal.netBalanceToSettle),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = statusFg
                                )
                            }
                        }
                    }
                }
            }

            if (abs(proposal.netBalanceToSettle) > 0.009 && remainingGroupOptions.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pix a registrar",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(
                            onClick = {
                                editableTransfers.clear()
                                editableTransfers.addAll(proposal.suggestedTransfers)
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sugestão mínima")
                        }
                    }
                }

                items(editableTransfers.size) { index ->
                    val transfer = editableTransfers[index]
                    val departingIsPayer = proposal.netBalanceToSettle < 0.0
                    EditableTransferRow(
                        transfer = transfer,
                        departingIsPayer = departingIsPayer,
                        counterpartyOptions = remainingGroupOptions,
                        canDelete = editableTransfers.size > 1,
                        onUpdate = { updated -> editableTransfers[index] = updated },
                        onDelete = { editableTransfers.removeAt(index) }
                    )
                }

                item {
                    TextButton(
                        onClick = {
                            val target = remainingGroupOptions.first()
                            val departingIsPayer = proposal.netBalanceToSettle < 0.0
                            val newRow = if (departingIsPayer) {
                                RecordedTransfer(
                                    fromParticipantId = proposal.representativeId,
                                    fromLabel = proposal.departingLabel,
                                    toParticipantId = target.representativeId,
                                    toLabel = target.representativeLabel,
                                    amount = 0.0
                                )
                            } else {
                                RecordedTransfer(
                                    fromParticipantId = target.representativeId,
                                    fromLabel = target.representativeLabel,
                                    toParticipantId = proposal.representativeId,
                                    toLabel = proposal.departingLabel,
                                    amount = 0.0
                                )
                            }
                            editableTransfers.add(newRow)
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Dividir Pix com outro participante")
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Observação (opcional)") },
                    placeholder = { Text("Ex: Pix conferido na saída de segunda-feira") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            validationError?.let { err ->
                item {
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }

            item {
                Button(
                    onClick = {
                        val validTransfers = editableTransfers.filter { it.amount > 0.005 }
                        if (abs(proposal.netBalanceToSettle) > 0.009 && remainingGroupOptions.isNotEmpty() && validTransfers.isEmpty()) {
                            validationError = "Informe ao menos uma transferência Pix com valor maior que zero."
                        } else {
                            onConfirmCheckout(
                                "Acerto de saída — ${proposal.departingLabel}",
                                proposal.departingParticipants.map { it.participant.id },
                                validTransfers,
                                note
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                ) {
                    Text("Confirmar acerto de saída")
                }
            }
        }
    }
}

@Composable
private fun EditableTransferRow(
    transfer: RecordedTransfer,
    departingIsPayer: Boolean,
    counterpartyOptions: List<SplitCalculator.GroupSummary>,
    canDelete: Boolean,
    onUpdate: (RecordedTransfer) -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var amountText by remember(transfer.fromParticipantId, transfer.toParticipantId, transfer.amount) {
        mutableStateOf(
            if (transfer.amount > 0.0) TripDateUtil.formatDecimalForInput(transfer.amount) else ""
        )
    }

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
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (departingIsPayer) {
                        "${transfer.fromLabel} paga para:"
                    } else {
                        "Quem reembolsa ${transfer.toLabel}:"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remover linha de Pix",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Box {
                OutlinedButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = MaterialTheme.shapes.small
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (departingIsPayer) transfer.toLabel else transfer.fromLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = "Selecionar destinatário"
                        )
                    }
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    counterpartyOptions.forEach { option ->
                        val balanceHint = when {
                            option.netBalance > 0.009 -> " (recebe ${TripDateUtil.formatBrl(option.netBalance)})"
                            option.netBalance < -0.009 -> " (deve ${TripDateUtil.formatBrl(abs(option.netBalance))})"
                            else -> ""
                        }
                        DropdownMenuItem(
                            text = { Text("${option.representativeLabel}$balanceHint") },
                            onClick = {
                                menuExpanded = false
                                val updated = if (departingIsPayer) {
                                    transfer.copy(
                                        toParticipantId = option.representativeId,
                                        toLabel = option.representativeLabel
                                    )
                                } else {
                                    transfer.copy(
                                        fromParticipantId = option.representativeId,
                                        fromLabel = option.representativeLabel
                                    )
                                }
                                onUpdate(updated)
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                    amountText = raw
                    val parsed = TripDateUtil.parseDecimalInput(raw) ?: 0.0
                    onUpdate(transfer.copy(amount = maxOf(0.0, parsed)))
                },
                label = { Text("Valor do Pix (R$)") },
                placeholder = { Text("0,00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun shareTextIntent(context: Context, text: String) {
    val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, text)
        type = "text/plain"
    }
    context.startActivity(Intent.createChooser(sendIntent, "Compartilhar resumo"))
}
