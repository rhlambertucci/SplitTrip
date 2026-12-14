package com.rhlambertucci.splittrip.ui.screens.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rhlambertucci.splittrip.domain.SplitCalculator
import com.rhlambertucci.splittrip.model.CategoryIcon
import com.rhlambertucci.splittrip.model.DefaultCategories
import com.rhlambertucci.splittrip.model.Expense
import com.rhlambertucci.splittrip.model.ExpenseSplitMode
import com.rhlambertucci.splittrip.model.TripBundle
import com.rhlambertucci.splittrip.ui.components.ConfirmActionDialog
import com.rhlambertucci.splittrip.ui.components.DayChipSelector
import com.rhlambertucci.splittrip.ui.components.EmptyStateView
import com.rhlambertucci.splittrip.ui.components.MoneyText
import com.rhlambertucci.splittrip.ui.components.toVector
import com.rhlambertucci.splittrip.ui.theme.LocalSplitTripColors
import com.rhlambertucci.splittrip.util.TripDateUtil

@Composable
fun ExpensesTab(
    bundle: TripBundle,
    onAddExpenseClick: () -> Unit,
    onAddParticipantFirst: () -> Unit,
    onEditExpense: (Expense) -> Unit,
    onDeleteExpense: (Expense) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
    var selectedDayFilter by remember { mutableStateOf<Int?>(null) }
    var expenseToDelete by remember { mutableStateOf<Expense?>(null) }

    if (bundle.participants.isEmpty()) {
        EmptyStateView(
            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
            title = "Cadastre os participantes primeiro",
            description = "Antes de lançar uma despesa, adicione pelo menos uma pessoa na aba Resumo para registrar quem pagou e dividir os dias.",
            actionLabel = "Ir para Resumo",
            onActionClick = onAddParticipantFirst,
            modifier = modifier
        )
        return
    }

    if (bundle.expenses.isEmpty()) {
        EmptyStateView(
            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
            title = "Nenhuma despesa registrada",
            description = "Lance a diária da casa, compras de mercado, churrasco ou passeios indicando quem pagou e quais dias a despesa cobre.",
            actionLabel = "Lançar despesa",
            onActionClick = onAddExpenseClick,
            modifier = modifier
        )
        return
    }

    val categories = bundle.trip.allCategories()
    val participantMap = remember(bundle.participants) { bundle.participants.associateBy { it.id } }

    val filteredExpenses = remember(bundle.expenses, selectedCategoryFilter, selectedDayFilter) {
        bundle.expenses
            .filter { expense ->
                val matchesCat = selectedCategoryFilter == null || expense.categoryId == selectedCategoryFilter
                val matchesDay = selectedDayFilter == null ||
                    (expense.splitMode == ExpenseSplitMode.BY_DAYS && selectedDayFilter in expense.coveredDays)
                matchesCat && matchesDay
            }
            .sortedByDescending { it.createdAtMillis }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategoryFilter == null,
                        onClick = { selectedCategoryFilter = null },
                        label = { Text("Todas categorias") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    categories.forEach { cat ->
                        val hasExpenses = bundle.expenses.any { it.categoryId == cat.id }
                        if (hasExpenses || selectedCategoryFilter == cat.id) {
                            FilterChip(
                                selected = selectedCategoryFilter == cat.id,
                                onClick = {
                                    selectedCategoryFilter = if (selectedCategoryFilter == cat.id) null else cat.id
                                },
                                label = { Text(cat.name) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                if (bundle.trip.totalDays > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedDayFilter == null,
                            onClick = { selectedDayFilter = null },
                            label = { Text("Todos os dias") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        for (day in 1..bundle.trip.totalDays) {
                            FilterChip(
                                selected = selectedDayFilter == day,
                                onClick = { selectedDayFilter = if (selectedDayFilter == day) null else day },
                                label = {
                                    Text("Dia $day · ${TripDateUtil.formatIsoToShortDay(bundle.trip.startDateIso, day - 1)}")
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }
        }

        if (filteredExpenses.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Nenhuma despesa neste filtro",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(
                            onClick = {
                                selectedCategoryFilter = null
                                selectedDayFilter = null
                            }
                        ) {
                            Text("Limpar filtros")
                        }
                    }
                }
            }
        } else {
            item {
                val filteredTotal = filteredExpenses.sumOf { it.amount }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${filteredExpenses.size} ${if (filteredExpenses.size == 1) "despesa" else "despesas"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    MoneyText(
                        amount = filteredTotal,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            items(filteredExpenses, key = { it.id }) { expense ->
                val cat = DefaultCategories.findById(expense.categoryId, bundle.trip.customCategories)
                val payerName = participantMap[expense.paidByParticipantId]?.name ?: "Participante"
                ExpenseRowCard(
                    expense = expense,
                    categoryName = cat.name,
                    categoryIcon = cat.icon.toVector(),
                    payerName = payerName,
                    onEdit = { onEditExpense(expense) },
                    onDelete = { expenseToDelete = expense }
                )
            }
        }
    }

    expenseToDelete?.let { target ->
        ConfirmActionDialog(
            title = "Excluir despesa?",
            message = "A despesa \"${target.description}\" (${TripDateUtil.formatBrl(target.amount)}) será removida e os saldos serão recalculados.",
            confirmLabel = "Excluir",
            onDismiss = { expenseToDelete = null },
            onConfirm = {
                onDeleteExpense(target)
                expenseToDelete = null
            }
        )
    }
}

@Composable
private fun ExpenseRowCard(
    expense: Expense,
    categoryName: String,
    categoryIcon: androidx.compose.ui.graphics.vector.ImageVector,
    payerName: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val ext = LocalSplitTripColors.current
    val catColor = ext.colorForCategory(expense.categoryId)

    val scopeText = when (expense.splitMode) {
        ExpenseSplitMode.BY_DAYS -> {
            val daysLabel = TripDateUtil.formatCompactDays(expense.coveredDays)
            if (expense.coveredDays.size > 1) {
                val perDay = expense.amount / expense.coveredDays.size.toDouble()
                "$daysLabel · ${TripDateUtil.formatBrl(perDay)}/dia"
            } else {
                daysLabel
            }
        }
        ExpenseSplitMode.EQUAL_PEOPLE -> {
            val count = expense.includedParticipantIds?.size
            if (count != null) "Igual · $count pessoas" else "Igual entre elegíveis"
        }
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = catColor.copy(alpha = 0.14f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = categoryIcon,
                            contentDescription = categoryName,
                            tint = catColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Text(
                    text = expense.description,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                MoneyText(
                    amount = expense.amount,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "$categoryName · Pago por $payerName",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = scopeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Excluir despesa",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExpenseEditorSheet(
    bundle: TripBundle,
    initialExpense: Expense?,
    onDismiss: () -> Unit,
    onCreateCustomCategory: (String) -> Unit,
    onSave: (
        description: String,
        amount: Double,
        paidByParticipantId: String,
        categoryId: String,
        splitMode: ExpenseSplitMode,
        coveredDays: List<Int>,
        includedParticipantIds: List<String>?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val trip = bundle.trip
    val participants = bundle.participants
    val categories = trip.allCategories()
    val ext = LocalSplitTripColors.current

    val checkedOutIds = remember(bundle.settlements) {
        bundle.settlements.flatMap { it.settledParticipantIds }.toSet()
    }

    var description by remember(initialExpense) { mutableStateOf(initialExpense?.description.orEmpty()) }
    var amountText by remember(initialExpense) {
        mutableStateOf(
            if (initialExpense != null && initialExpense.amount > 0.0) {
                TripDateUtil.formatDecimalForInput(initialExpense.amount)
            } else ""
        )
    }
    var paidById by remember(initialExpense, participants) {
        mutableStateOf(initialExpense?.paidByParticipantId ?: participants.firstOrNull()?.id.orEmpty())
    }
    var categoryId by remember(initialExpense) {
        mutableStateOf(initialExpense?.categoryId ?: DefaultCategories.FOOD_ID)
    }
    var splitMode by remember(initialExpense) {
        mutableStateOf(initialExpense?.splitMode ?: ExpenseSplitMode.BY_DAYS)
    }
    var selectedDays by remember(initialExpense, trip.totalDays) {
        val defaultDays = (1..maxOf(1, trip.totalDays)).toSet()
        mutableStateOf(
            initialExpense?.coveredDays?.filter { it in 1..trip.totalDays }?.toSet()
                ?.ifEmpty { defaultDays } ?: defaultDays
        )
    }
    var customInclusionEnabled by remember(initialExpense) {
        mutableStateOf(initialExpense?.includedParticipantIds != null || initialExpense?.splitMode == ExpenseSplitMode.EQUAL_PEOPLE)
    }
    var includedParticipantIds by remember(initialExpense, participants, categoryId) {
        mutableStateOf(
            initialExpense?.includedParticipantIds?.toSet()
                ?: participants
                    .filter { categoryId !in it.excludedCategoryIds }
                    .map { it.id }
                    .toSet()
        )
    }

    var showNewCategoryDialog by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val effectiveIncluded = if (customInclusionEnabled || splitMode == ExpenseSplitMode.EQUAL_PEOPLE) {
        includedParticipantIds.toList()
    } else null

    val affectedCheckedOut = remember(
        bundle, splitMode, selectedDays, categoryId, effectiveIncluded
    ) {
        SplitCalculator.findCheckedOutAffectedByExpense(
            bundle = bundle,
            splitMode = splitMode,
            coveredDays = selectedDays.toList(),
            categoryId = categoryId,
            includedParticipantIds = effectiveIncluded
        )
    }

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
            Text(
                text = if (initialExpense == null) "Nova despesa" else "Editar despesa",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = description,
                onValueChange = {
                    description = it
                    validationError = null
                },
                label = { Text("Descrição") },
                placeholder = { Text("Ex: Aluguel da casa, Supermercado Dias 1–2") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    validationError = null
                },
                label = { Text("Valor total (R$)") },
                placeholder = { Text("0,00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Quem pagou?",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    participants.forEach { p ->
                        FilterChip(
                            selected = paidById == p.id,
                            onClick = { paidById = p.id },
                            label = { Text(p.name) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Categoria",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = { showNewCategoryDialog = true },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Nova categoria")
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = categoryId == cat.id,
                            onClick = {
                                categoryId = cat.id
                                if (!customInclusionEnabled) {
                                    includedParticipantIds = participants
                                        .filter { cat.id !in it.excludedCategoryIds }
                                        .map { it.id }
                                        .toSet()
                                }
                            },
                            label = { Text(cat.name) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Como dividir",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = splitMode == ExpenseSplitMode.BY_DAYS,
                        onClick = { splitMode = ExpenseSplitMode.BY_DAYS },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text("Por dias")
                    }
                    SegmentedButton(
                        selected = splitMode == ExpenseSplitMode.EQUAL_PEOPLE,
                        onClick = {
                            splitMode = ExpenseSplitMode.EQUAL_PEOPLE
                            customInclusionEnabled = true
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text("Igual por pessoa")
                    }
                }
            }

            if (splitMode == ExpenseSplitMode.BY_DAYS) {
                DayChipSelector(
                    totalDays = trip.totalDays,
                    startDateIso = trip.startDateIso,
                    selectedDays = selectedDays,
                    onSelectionChange = { selectedDays = it },
                    title = "Dias cobertos pela despesa"
                )
                FilterChip(
                    selected = customInclusionEnabled,
                    onClick = { customInclusionEnabled = !customInclusionEnabled },
                    label = { Text("Escolher pessoas manualmente") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }

            if (customInclusionEnabled || splitMode == ExpenseSplitMode.EQUAL_PEOPLE) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Participantes incluídos no rateio",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        participants.forEach { p ->
                            val selected = p.id in includedParticipantIds
                            val suffix = if (p.id in checkedOutIds) " (quitado)" else ""
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val next = if (selected) {
                                        if (includedParticipantIds.size > 1) includedParticipantIds - p.id else includedParticipantIds
                                    } else {
                                        includedParticipantIds + p.id
                                    }
                                    includedParticipantIds = next
                                },
                                label = { Text("${p.name}$suffix") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }

            if (affectedCheckedOut.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = ext.partialContainer,
                    border = BorderStroke(1.dp, ext.partial.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = ext.onPartialContainer
                            )
                            Text(
                                text = "Atenção: ${affectedCheckedOut.joinToString(", ") { it.name }} já fechou acerto de saída.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = ext.onPartialContainer
                            )
                        }
                        TextButton(
                            onClick = {
                                customInclusionEnabled = true
                                val remaining = participants
                                    .filter { it.id !in checkedOutIds && (categoryId !in it.excludedCategoryIds) }
                                    .map { it.id }
                                    .toSet()
                                if (remaining.isNotEmpty()) {
                                    includedParticipantIds = remaining
                                }
                            }
                        ) {
                            Text("Excluir já quitados deste gasto")
                        }
                    }
                }
            }

            validationError?.let { errorText ->
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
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
                        val parsedAmount = TripDateUtil.parseDecimalInput(amountText)
                        when {
                            description.trim().isEmpty() ->
                                validationError = "Informe uma descrição para a despesa."
                            parsedAmount == null || parsedAmount <= 0.0 ->
                                validationError = "Informe um valor maior que zero (ex: 125,50)."
                            paidById.isBlank() ->
                                validationError = "Selecione quem pagou."
                            else -> onSave(
                                description.trim(),
                                parsedAmount,
                                paidById,
                                categoryId,
                                splitMode,
                                if (splitMode == ExpenseSplitMode.BY_DAYS) selectedDays.sorted() else emptyList(),
                                effectiveIncluded
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(if (initialExpense == null) "Salvar despesa" else "Atualizar")
                }
            }
        }
    }

    if (showNewCategoryDialog) {
        var newCatName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewCategoryDialog = false },
            title = { Text("Nova categoria") },
            text = {
                OutlinedTextField(
                    value = newCatName,
                    onValueChange = { newCatName = it },
                    label = { Text("Nome da categoria") },
                    placeholder = { Text("Ex: Pedágio, Lancha") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newCatName.trim().isNotEmpty()) {
                            onCreateCustomCategory(newCatName.trim())
                            showNewCategoryDialog = false
                        }
                    }
                ) {
                    Text("Criar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewCategoryDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
