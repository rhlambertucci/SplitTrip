package com.rhlambertucci.splittrip.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rhlambertucci.splittrip.domain.SplitCalculator
import com.rhlambertucci.splittrip.model.Trip
import com.rhlambertucci.splittrip.model.TripBundle
import com.rhlambertucci.splittrip.ui.components.ConfirmActionDialog
import com.rhlambertucci.splittrip.ui.components.EmptyStateView
import com.rhlambertucci.splittrip.ui.components.MoneyText
import com.rhlambertucci.splittrip.ui.theme.LocalSplitTripColors
import com.rhlambertucci.splittrip.ui.viewmodel.TripViewModel
import com.rhlambertucci.splittrip.util.TripDateUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: TripViewModel,
    onTripClick: (String) -> Unit,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val trips by viewModel.tripsState.collectAsStateWithLifecycle()
    val calculationsById by viewModel.tripCalculationsById.collectAsStateWithLifecycle()

    var showCreateSheet by remember { mutableStateOf(false) }
    var tripToEdit by remember { mutableStateOf<Trip?>(null) }
    var tripToDelete by remember { mutableStateOf<TripBundle?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "SplitTrip",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (trips.isNotEmpty()) {
                            val label = if (trips.size == 1) "1 viagem registrada" else "${trips.size} viagens registradas"
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    TextButton(
                        onClick = onToggleTheme,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .padding(end = 4.dp)
                            .semantics {
                                contentDescription = if (isDarkTheme) {
                                    "Mudar para tema claro"
                                } else {
                                    "Mudar para tema escuro"
                                }
                            }
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isDarkTheme) "Claro" else "Escuro",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateSheet = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Nova viagem") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        },
        modifier = modifier
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (trips.isEmpty()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    EmptyStateView(
                        icon = Icons.Rounded.Luggage,
                        title = "Nenhuma viagem cadastrada",
                        description = "Crie uma viagem para registrar diárias por dia de presença, despesas compartilhadas e acertos parciais no Pix.",
                        actionLabel = "Criar primeira viagem",
                        onActionClick = { showCreateSheet = true },
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Desenvolvido por Rafael Lambertucci",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .navigationBarsPadding()
                            .padding(bottom = 16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = "Minhas Viagens",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    items(trips, key = { it.trip.id }) { bundle ->
                        val calc = calculationsById[bundle.trip.id]
                        TripCard(
                            bundle = bundle,
                            calculation = calc,
                            onClick = { onTripClick(bundle.trip.id) },
                            onEditClick = { tripToEdit = bundle.trip },
                            onDeleteClick = { tripToDelete = bundle }
                        )
                    }
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, bottom = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Desenvolvido por Rafael Lambertucci",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        TripEditorSheet(
            initialTrip = null,
            onDismiss = { showCreateSheet = false },
            onSave = { name, startDateIso, totalDays ->
                showCreateSheet = false
                viewModel.addTrip(name, startDateIso, totalDays) { createdTrip ->
                    onTripClick(createdTrip.id)
                }
            }
        )
    }

    tripToEdit?.let { editing ->
        TripEditorSheet(
            initialTrip = editing,
            onDismiss = { tripToEdit = null },
            onSave = { name, startDateIso, totalDays ->
                viewModel.updateTrip(
                    editing.copy(
                        name = name,
                        startDateIso = startDateIso,
                        totalDays = totalDays
                    )
                )
                tripToEdit = null
            }
        )
    }

    tripToDelete?.let { target ->
        ConfirmActionDialog(
            title = "Excluir viagem?",
            message = "A viagem \"${target.trip.name}\" e todas as despesas, compras e notas fiscais vinculadas serão removidas deste aparelho.",
            confirmLabel = "Excluir",
            onDismiss = { tripToDelete = null },
            onConfirm = {
                viewModel.deleteTrip(target.trip.id)
                tripToDelete = null
            }
        )
    }
}

@Composable
private fun TripCard(
    bundle: TripBundle,
    calculation: SplitCalculator.TripCalculation?,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val ext = LocalSplitTripColors.current
    val trip = bundle.trip
    val totalSpent = calculation?.totalExpenses ?: bundle.expenses.sumOf { it.amount }
    val participantCount = bundle.participants.size
    val partialCount = bundle.settlements.size
    val allSettled = participantCount > 0 && bundle.expenses.isNotEmpty() && (calculation?.finalTransfers?.isEmpty() == true)
    val expenseCountLabel = when (bundle.expenses.size) {
        0 -> "Nenhuma despesa"
        1 -> "1 despesa"
        else -> "${bundle.expenses.size} despesas"
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = trip.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${TripDateUtil.formatDateRange(trip.startDateIso, trip.totalDays)} · ${trip.totalDays} ${if (trip.totalDays == 1) "dia" else "dias"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = onEditClick) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Editar viagem",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Excluir viagem",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.People,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when (participantCount) {
                                0 -> "Sem participantes"
                                1 -> "1 participante"
                                else -> "$participantCount participantes"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (partialCount > 0) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = ext.partialContainer
                            ) {
                                Text(
                                    text = if (partialCount == 1) "1 acerto parcial" else "$partialCount acertos parciais",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.onPartialContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (allSettled) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = ext.creditContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = ext.onCreditContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Quitada",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ext.onCreditContainer
                                    )
                                }
                            }
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Total gasto",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    MoneyText(
                        amount = totalSpent,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = expenseCountLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Abrir viagem",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripEditorSheet(
    initialTrip: Trip?,
    onDismiss: () -> Unit,
    onSave: (name: String, startDateIso: String, totalDays: Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(initialTrip) { mutableStateOf(initialTrip?.name.orEmpty()) }
    var startDateIso by remember(initialTrip) {
        mutableStateOf(initialTrip?.startDateIso ?: TripDateUtil.todayIso())
    }
    var totalDays by remember(initialTrip) {
        mutableIntStateOf(initialTrip?.totalDays ?: 7)
    }
    var totalDaysText by remember(initialTrip) {
        mutableStateOf((initialTrip?.totalDays ?: 7).toString())
    }
    var showDatePicker by remember { mutableStateOf(false) }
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (initialTrip == null) "Nova viagem" else "Editar viagem",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = false
                },
                label = { Text("Nome da viagem") },
                placeholder = { Text("Ex: Réveillon na Praia, Sítio com a Família") },
                isError = nameError,
                supportingText = if (nameError) {
                    { Text("Informe o nome da viagem para continuar.") }
                } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = MaterialTheme.shapes.small
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Início: ${TripDateUtil.formatIsoToBr(startDateIso)} (término em ${TripDateUtil.formatIsoToShortDay(startDateIso, maxOf(1, totalDays) - 1)})",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Duração em dias",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            if (totalDays > 1) {
                                totalDays -= 1
                                totalDaysText = totalDays.toString()
                            }
                        },
                        enabled = totalDays > 1
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Diminuir dias")
                    }

                    OutlinedTextField(
                        value = totalDaysText,
                        onValueChange = { raw ->
                            totalDaysText = raw.filter { it.isDigit() }.take(3)
                            totalDaysText.toIntOrNull()?.let { parsed ->
                                if (parsed in 1..180) totalDays = parsed
                            }
                        },
                        label = { Text("Dias") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )

                    FilledTonalIconButton(
                        onClick = {
                            if (totalDays < 180) {
                                totalDays += 1
                                totalDaysText = totalDays.toString()
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Aumentar dias")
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
                            val finalDays = (totalDaysText.toIntOrNull() ?: totalDays).coerceIn(1, 180)
                            onSave(name.trim(), startDateIso, finalDays)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(if (initialTrip == null) "Criar viagem" else "Salvar")
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = TripDateUtil.isoToUtcMillis(startDateIso)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            startDateIso = TripDateUtil.millisToIso(millis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
