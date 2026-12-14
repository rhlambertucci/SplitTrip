package com.rhlambertucci.splittrip.ui.screens.tabs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.rhlambertucci.splittrip.model.DefaultCategories
import com.rhlambertucci.splittrip.model.Participant
import com.rhlambertucci.splittrip.model.ShoppingItem
import com.rhlambertucci.splittrip.model.ShoppingStatus
import com.rhlambertucci.splittrip.model.Trip
import com.rhlambertucci.splittrip.model.TripBundle
import com.rhlambertucci.splittrip.ui.components.ConfirmActionDialog
import com.rhlambertucci.splittrip.ui.components.DayChipSelector
import com.rhlambertucci.splittrip.ui.components.EmptyStateView
import com.rhlambertucci.splittrip.ui.components.MoneyText
import com.rhlambertucci.splittrip.ui.theme.LocalSplitTripColors
import com.rhlambertucci.splittrip.util.TripDateUtil

@Composable
fun ShoppingTab(
    bundle: TripBundle,
    onAddItemClick: () -> Unit,
    onEditItem: (ShoppingItem) -> Unit,
    onDeleteItem: (ShoppingItem) -> Unit,
    onUpdateItem: (ShoppingItem) -> Unit,
    onBuyItemClick: (ShoppingItem) -> Unit,
    onRevertItemUnbought: (ShoppingItem, ShoppingStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    var statusFilter by remember { mutableStateOf<ShoppingStatus?>(null) }
    var itemToDelete by remember { mutableStateOf<ShoppingItem?>(null) }

    if (bundle.shoppingList.isEmpty()) {
        EmptyStateView(
            icon = Icons.Rounded.ShoppingCart,
            title = "Lista de compras vazia",
            description = "Organize os itens antes e durante a viagem. Ao marcar como Comprado, a despesa entra automaticamente no rateio.",
            actionLabel = "Adicionar item",
            onActionClick = onAddItemClick,
            modifier = modifier
        )
        return
    }

    val boughtCount = bundle.shoppingList.count { it.status == ShoppingStatus.BOUGHT }
    val totalCount = bundle.shoppingList.size
    val progress = boughtCount.toFloat() / totalCount.toFloat()

    val filtered = remember(bundle.shoppingList, statusFilter) {
        if (statusFilter == null) bundle.shoppingList
        else bundle.shoppingList.filter { it.status == statusFilter }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Progresso das compras",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "$boughtCount de $totalCount comprados",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("Todos ($totalCount)") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                listOf(
                    ShoppingStatus.PENDING to "Pendente",
                    ShoppingStatus.BOUGHT to "Comprado",
                    ShoppingStatus.LEFTOVER to "Sobrou",
                    ShoppingStatus.MISSING to "Faltou"
                ).forEach { (status, label) ->
                    FilterChip(
                        selected = statusFilter == status,
                        onClick = { statusFilter = if (statusFilter == status) null else status },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { item ->
            ShoppingItemCard(
                item = item,
                trip = bundle.trip,
                participants = bundle.participants,
                onEdit = { onEditItem(item) },
                onDelete = { itemToDelete = item },
                onStatusSelected = { newStatus ->
                    if (newStatus == ShoppingStatus.BOUGHT) {
                        onBuyItemClick(item)
                    } else if (item.status == ShoppingStatus.BOUGHT) {
                        onRevertItemUnbought(item, newStatus)
                    } else {
                        onUpdateItem(
                            item.copy(
                                status = newStatus,
                                detail = if (newStatus == ShoppingStatus.PENDING) "" else item.detail
                            )
                        )
                    }
                },
                onDetailChanged = { newDetail ->
                    onUpdateItem(item.copy(detail = newDetail))
                }
            )
        }
    }

    itemToDelete?.let { target ->
        ConfirmActionDialog(
            title = "Excluir item?",
            message = if (target.status == ShoppingStatus.BOUGHT) {
                "Remover \"${target.name}\" também excluirá a despesa vinculada no rateio."
            } else {
                "Deseja remover \"${target.name}\" da lista de compras?"
            },
            confirmLabel = "Excluir",
            onDismiss = { itemToDelete = null },
            onConfirm = {
                onDeleteItem(target)
                itemToDelete = null
            }
        )
    }
}

@Composable
private fun ShoppingItemCard(
    item: ShoppingItem,
    trip: Trip,
    participants: List<Participant>,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onStatusSelected: (ShoppingStatus) -> Unit,
    onDetailChanged: (String) -> Unit
) {
    val ext = LocalSplitTripColors.current
    val isBought = item.status == ShoppingStatus.BOUGHT

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (isBought) ext.settledSurface else MaterialTheme.colorScheme.surfaceContainerLowest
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
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.quantity.isNotBlank()) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Text(
                                    text = item.quantity,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (item.estimatedPrice > 0.0) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Estimado:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            MoneyText(
                                amount = item.estimatedPrice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Editar item",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Excluir item",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            val statusLabel = when (item.status) {
                ShoppingStatus.PENDING -> "Pendente"
                ShoppingStatus.BOUGHT -> "Comprado"
                ShoppingStatus.LEFTOVER -> "Sobrou"
                ShoppingStatus.MISSING -> "Faltou"
            }
            val statusBg = when (item.status) {
                ShoppingStatus.PENDING -> MaterialTheme.colorScheme.surfaceContainerHigh
                ShoppingStatus.BOUGHT -> ext.creditContainer
                ShoppingStatus.LEFTOVER -> ext.partialContainer
                ShoppingStatus.MISSING -> ext.debtContainer
            }
            val statusFg = when (item.status) {
                ShoppingStatus.PENDING -> MaterialTheme.colorScheme.onSurface
                ShoppingStatus.BOUGHT -> ext.onCreditContainer
                ShoppingStatus.LEFTOVER -> ext.onPartialContainer
                ShoppingStatus.MISSING -> ext.onDebtContainer
            }

            var statusMenuExpanded by remember { mutableStateOf(false) }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    FilterChip(
                        selected = true,
                        onClick = { statusMenuExpanded = true },
                        label = { Text(statusLabel) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = "Alterar status"
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = statusBg,
                            selectedLabelColor = statusFg,
                            selectedTrailingIconColor = statusFg
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    DropdownMenu(
                        expanded = statusMenuExpanded,
                        onDismissRequest = { statusMenuExpanded = false }
                    ) {
                        listOf(
                            ShoppingStatus.PENDING to "Pendente",
                            ShoppingStatus.BOUGHT to "Comprado",
                            ShoppingStatus.LEFTOVER to "Sobrou",
                            ShoppingStatus.MISSING to "Faltou"
                        ).forEach { (status, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    statusMenuExpanded = false
                                    onStatusSelected(status)
                                }
                            )
                        }
                    }
                }

                if (item.status == ShoppingStatus.PENDING) {
                    OutlinedButton(
                        onClick = { onStatusSelected(ShoppingStatus.BOUGHT) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Registrar compra")
                    }
                }
            }

            if (isBought && item.paidByParticipantId != null) {
                val payer = participants.find { it.id == item.paidByParticipantId }
                val catName = DefaultCategories.findById(
                    item.categoryId ?: DefaultCategories.FOOD_ID,
                    trip.customCategories
                ).name
                val daysText = if (item.coveredDays.isNotEmpty()) {
                    " · ${TripDateUtil.formatCompactDays(item.coveredDays)}"
                } else ""

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = ext.creditContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Pago por ${payer?.name ?: "Participante"}: ${TripDateUtil.formatBrl(item.actualPrice)} · $catName$daysText",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ext.onCreditContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = item.status == ShoppingStatus.LEFTOVER || item.status == ShoppingStatus.MISSING
            ) {
                var detailText by remember(item.id, item.status) { mutableStateOf(item.detail) }
                OutlinedTextField(
                    value = detailText,
                    onValueChange = {
                        detailText = it
                        onDetailChanged(it)
                    },
                    label = {
                        Text(if (item.status == ShoppingStatus.LEFTOVER) "O que sobrou?" else "O que faltou?")
                    },
                    placeholder = { Text("Ex: Sobrou 2 pacotes / Faltou gelo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingItemEditorSheet(
    initialItem: ShoppingItem?,
    onDismiss: () -> Unit,
    onSave: (name: String, quantity: String, estimatedPrice: Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(initialItem) { mutableStateOf(initialItem?.name.orEmpty()) }
    var quantity by remember(initialItem) { mutableStateOf(initialItem?.quantity.orEmpty()) }
    var estimatedText by remember(initialItem) {
        mutableStateOf(
            if (initialItem != null && initialItem.estimatedPrice > 0.0) {
                TripDateUtil.formatDecimalForInput(initialItem.estimatedPrice)
            } else ""
        )
    }
    var nameError by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (initialItem == null) "Novo item de compra" else "Editar item de compra",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = false
                },
                label = { Text("Nome do item") },
                placeholder = { Text("Ex: Pão de alho, Carvão") },
                isError = nameError,
                supportingText = if (nameError) {
                    { Text("Informe o nome do item.") }
                } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = quantity,
                onValueChange = { quantity = it },
                label = { Text("Quantidade (opcional)") },
                placeholder = { Text("Ex: 3 pacotes, 2 kg") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = estimatedText,
                onValueChange = { estimatedText = it },
                label = { Text("Preço estimado (R$, opcional)") },
                placeholder = { Text("0,00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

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
                            val est = TripDateUtil.parseDecimalInput(estimatedText) ?: 0.0
                            onSave(name.trim(), quantity.trim(), maxOf(0.0, est))
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(if (initialItem == null) "Adicionar" else "Salvar")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BuyShoppingItemSheet(
    item: ShoppingItem,
    bundle: TripBundle,
    onDismiss: () -> Unit,
    onConfirm: (paidById: String, actualPrice: Double, categoryId: String, coveredDays: List<Int>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val trip = bundle.trip
    val participants = bundle.participants
    val categories = trip.allCategories()

    var paidById by remember(item, participants) {
        mutableStateOf(item.paidByParticipantId ?: participants.firstOrNull()?.id.orEmpty())
    }
    var priceText by remember(item) {
        val base = when {
            item.actualPrice > 0.0 -> item.actualPrice
            item.estimatedPrice > 0.0 -> item.estimatedPrice
            else -> 0.0
        }
        mutableStateOf(
            if (base > 0.0) TripDateUtil.formatDecimalForInput(base) else ""
        )
    }
    var categoryId by remember(item) {
        mutableStateOf(item.categoryId ?: DefaultCategories.FOOD_ID)
    }
    var selectedDays by remember(item, trip.totalDays) {
        val allDays = (1..maxOf(1, trip.totalDays)).toSet()
        mutableStateOf(item.coveredDays.filter { it in 1..trip.totalDays }.toSet().ifEmpty { allDays })
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Registrar compra: ${item.name}",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (participants.isEmpty()) {
                Text(
                    text = "Adicione participantes na aba Resumo antes de vincular quem pagou esta compra.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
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

            OutlinedTextField(
                value = priceText,
                onValueChange = {
                    priceText = it
                    errorMsg = null
                },
                label = { Text("Valor pago (R$)") },
                placeholder = { Text("0,00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Categoria no rateio",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = categoryId == cat.id,
                        onClick = { categoryId = cat.id },
                        label = { Text(cat.name) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            DayChipSelector(
                totalDays = trip.totalDays,
                startDateIso = trip.startDateIso,
                selectedDays = selectedDays,
                onSelectionChange = { selectedDays = it },
                title = "Dias cobertos"
            )

            errorMsg?.let { msg ->
                Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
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
                        val parsed = TripDateUtil.parseDecimalInput(priceText)
                        when {
                            paidById.isBlank() -> errorMsg = "Selecione quem pagou."
                            parsed == null || parsed <= 0.0 -> errorMsg = "Informe um valor maior que zero."
                            else -> onConfirm(paidById, parsed, categoryId, selectedDays.sorted())
                        }
                    },
                    enabled = participants.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Confirmar compra")
                }
            }
        }
    }
}
