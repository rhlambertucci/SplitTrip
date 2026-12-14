package com.rhlambertucci.splittrip.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.rhlambertucci.splittrip.model.Expense
import com.rhlambertucci.splittrip.model.Participant
import com.rhlambertucci.splittrip.model.Receipt
import com.rhlambertucci.splittrip.model.ShoppingItem
import com.rhlambertucci.splittrip.ui.components.ConfirmActionDialog
import com.rhlambertucci.splittrip.ui.screens.tabs.AddReceiptSourceSheet
import com.rhlambertucci.splittrip.ui.screens.tabs.BuyShoppingItemSheet
import com.rhlambertucci.splittrip.ui.screens.tabs.ExpenseEditorSheet
import com.rhlambertucci.splittrip.ui.screens.tabs.ExpensesTab
import com.rhlambertucci.splittrip.ui.screens.tabs.OcrImportSheet
import com.rhlambertucci.splittrip.ui.screens.tabs.OverviewTab
import com.rhlambertucci.splittrip.ui.screens.tabs.ParticipantEditorSheet
import com.rhlambertucci.splittrip.ui.screens.tabs.ReceiptsTab
import com.rhlambertucci.splittrip.ui.screens.tabs.ShoppingItemEditorSheet
import com.rhlambertucci.splittrip.ui.screens.tabs.ShoppingTab
import com.rhlambertucci.splittrip.ui.viewmodel.TripViewModel
import com.rhlambertucci.splittrip.util.TripDateUtil
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DetailTab(val label: String) {
    OVERVIEW("Resumo"),
    EXPENSES("Despesas"),
    SHOPPING("Compras"),
    RECEIPTS("Notas")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripDetailScreen(
    viewModel: TripViewModel,
    onBack: () -> Unit,
    onNavigateToSettlement: (startInPartialCheckout: Boolean, preselectedIds: List<String>?) -> Unit,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val bundle by viewModel.selectedTripBundle.collectAsStateWithLifecycle()
    val calculation by viewModel.tripCalculation.collectAsStateWithLifecycle()

    var selectedTabIdx by rememberSaveable { mutableIntStateOf(0) }
    val selectedTab = DetailTab.entries[selectedTabIdx.coerceIn(0, DetailTab.entries.lastIndex)]

    var showEditTripSheet by remember { mutableStateOf(false) }
    var showAddParticipantSheet by remember { mutableStateOf(false) }
    var participantToEdit by remember { mutableStateOf<Participant?>(null) }
    var participantToConfirmDelete by remember { mutableStateOf<Participant?>(null) }

    var showAddExpenseSheet by remember { mutableStateOf(false) }
    var expenseToEdit by remember { mutableStateOf<Expense?>(null) }

    var showAddShoppingSheet by remember { mutableStateOf(false) }
    var shoppingItemToEdit by remember { mutableStateOf<ShoppingItem?>(null) }
    var shoppingItemToBuy by remember { mutableStateOf<ShoppingItem?>(null) }

    var showAddReceiptSheet by remember { mutableStateOf(false) }
    var ocrLoadingReceiptId by remember { mutableStateOf<String?>(null) }
    var activeReceiptForOcr by remember { mutableStateOf<Receipt?>(null) }
    var ocrRecognizedText by remember { mutableStateOf("") }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val receiptsDir = remember(context) {
        File(context.filesDir, "receipts").apply { if (!exists()) mkdirs() }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCameraFile
        if (success && file != null && file.exists()) {
            val now = Date()
            val dateTime = SimpleDateFormat("dd/MM/yyyy HH:mm", TripDateUtil.ptBr).format(now)
            val shortDay = SimpleDateFormat("dd/MM", TripDateUtil.ptBr).format(now)
            viewModel.addReceipt(
                description = "Nota fiscal $shortDay",
                totalAmount = 0.0,
                imagePath = file.absolutePath,
                dateLabel = dateTime
            )
            coroutineScope.launch { snackbarHostState.showSnackbar("Nota fiscal salva.") }
        } else {
            file?.delete()
        }
        pendingCameraFile = null
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val destFile = File(receiptsDir, "receipt_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output -> input.copyTo(output) }
                }
                if (destFile.exists() && destFile.length() > 0L) {
                    val dateTime = SimpleDateFormat("dd/MM/yyyy HH:mm", TripDateUtil.ptBr).format(Date())
                    viewModel.addReceipt(
                        description = "Nota da galeria",
                        totalAmount = 0.0,
                        imagePath = destFile.absolutePath,
                        dateLabel = dateTime
                    )
                    coroutineScope.launch { snackbarHostState.showSnackbar("Nota importada da galeria.") }
                }
            } catch (_: Exception) {
                coroutineScope.launch { snackbarHostState.showSnackbar("Não foi possível importar a imagem.") }
            }
        }
    }

    val launchCamera: () -> Unit = {
        try {
            val file = File(receiptsDir, "receipt_${System.currentTimeMillis()}.jpg")
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, file)
            pendingCameraFile = file
            cameraLauncher.launch(uri)
        } catch (_: Exception) {
            coroutineScope.launch { snackbarHostState.showSnackbar("Erro ao abrir a câmera.") }
        }
    }

    val runOcrOnReceipt: (Receipt) -> Unit = { receipt ->
        val file = File(receipt.imagePath)
        if (!file.exists()) {
            coroutineScope.launch { snackbarHostState.showSnackbar("Arquivo da nota não encontrado.") }
        } else {
            try {
                ocrLoadingReceiptId = receipt.id
                val image = InputImage.fromFilePath(context, Uri.fromFile(file))
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        ocrLoadingReceiptId = null
                        ocrRecognizedText = visionText.text
                        activeReceiptForOcr = receipt
                    }
                    .addOnFailureListener {
                        ocrLoadingReceiptId = null
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Falha ao ler texto da nota. Tente outra foto.")
                        }
                    }
            } catch (_: Exception) {
                ocrLoadingReceiptId = null
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Não foi possível processar a imagem.")
                }
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                val activeTrip = bundle?.trip
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = when (selectedTab) {
                                    DetailTab.OVERVIEW -> activeTrip?.name ?: "Viagem"
                                    DetailTab.EXPENSES -> "Despesas"
                                    DetailTab.SHOPPING -> "Lista de compras"
                                    DetailTab.RECEIPTS -> "Notas fiscais"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (activeTrip != null) {
                                Text(
                                    text = "${TripDateUtil.formatDateRange(activeTrip.startDateIso, activeTrip.totalDays)} · ${activeTrip.totalDays} ${if (activeTrip.totalDays == 1) "dia" else "dias"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
                        IconButton(onClick = onToggleTheme) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = if (isDarkTheme) {
                                    "Mudar para tema claro"
                                } else {
                                    "Mudar para tema escuro"
                                }
                            )
                        }
                        if (bundle != null) {
                            IconButton(onClick = { showEditTripSheet = true }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Editar viagem")
                            }
                            if (bundle?.participants?.isNotEmpty() == true) {
                                IconButton(onClick = { onNavigateToSettlement(false, null) }) {
                                    Icon(
                                        Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = "Abrir acertos"
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        DetailTab.entries.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = selectedTabIdx == idx,
                                onClick = { selectedTabIdx = idx },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (bundle != null) {
                    val fabLabel = when (selectedTab) {
                        DetailTab.OVERVIEW -> "Pessoa"
                        DetailTab.EXPENSES -> "Despesa"
                        DetailTab.SHOPPING -> "Item"
                        DetailTab.RECEIPTS -> "Nota"
                    }
                    FloatingActionButton(
                        onClick = {
                            when (selectedTab) {
                                DetailTab.OVERVIEW -> showAddParticipantSheet = true
                                DetailTab.EXPENSES -> {
                                    if (bundle?.participants?.isEmpty() == true) {
                                        selectedTabIdx = 0
                                        showAddParticipantSheet = true
                                    } else {
                                        showAddExpenseSheet = true
                                    }
                                }
                                DetailTab.SHOPPING -> showAddShoppingSheet = true
                                DetailTab.RECEIPTS -> showAddReceiptSheet = true
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Adicionar $fabLabel"
                        )
                    }
                }
            }
        ) { paddingValues ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        DetailTab.entries.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = selectedTabIdx == idx,
                                onClick = { selectedTabIdx = idx },
                                icon = { Icon(tabIcon(tab), contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                val currentBundle = bundle
                val currentCalc = calculation
                if (currentBundle == null || currentCalc == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                        },
                        modifier = Modifier.weight(1f),
                        label = "detailTabTransition"
                    ) { tab ->
                        when (tab) {
                            DetailTab.OVERVIEW -> OverviewTab(
                                bundle = currentBundle,
                                calculation = currentCalc,
                                onAddParticipantClick = { showAddParticipantSheet = true },
                                onEditParticipant = { participantToEdit = it },
                                onDeleteParticipant = { viewModel.deleteParticipant(it.id) },
                                onOpenFinalSettlement = { onNavigateToSettlement(false, null) },
                                onOpenPartialCheckout = { ids -> onNavigateToSettlement(true, ids) },
                                modifier = Modifier.fillMaxSize()
                            )

                            DetailTab.EXPENSES -> ExpensesTab(
                                bundle = currentBundle,
                                onAddExpenseClick = { showAddExpenseSheet = true },
                                onAddParticipantFirst = { selectedTabIdx = 0 },
                                onEditExpense = { expenseToEdit = it },
                                onDeleteExpense = { viewModel.deleteExpense(it.id) },
                                modifier = Modifier.fillMaxSize()
                            )

                            DetailTab.SHOPPING -> ShoppingTab(
                                bundle = currentBundle,
                                onAddItemClick = { showAddShoppingSheet = true },
                                onEditItem = { shoppingItemToEdit = it },
                                onDeleteItem = { viewModel.deleteShoppingItem(it.id) },
                                onUpdateItem = { viewModel.updateShoppingItem(it) },
                                onBuyItemClick = { shoppingItemToBuy = it },
                                onRevertItemUnbought = { item, newStatus ->
                                    viewModel.revertShoppingItemUnbought(item.id, newStatus)
                                },
                                modifier = Modifier.fillMaxSize()
                            )

                            DetailTab.RECEIPTS -> ReceiptsTab(
                                receipts = currentBundle.receipts,
                                ocrLoadingReceiptId = ocrLoadingReceiptId,
                                onAddReceiptClick = { showAddReceiptSheet = true },
                                onDeleteReceipt = { viewModel.deleteReceipt(it.id) },
                                onRunOcr = runOcrOnReceipt,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }

    val currentBundle = bundle
    if (currentBundle != null) {
        if (showEditTripSheet) {
            TripEditorSheet(
                initialTrip = currentBundle.trip,
                onDismiss = { showEditTripSheet = false },
                onSave = { name, startDateIso, totalDays ->
                    viewModel.updateTrip(
                        currentBundle.trip.copy(
                            name = name,
                            startDateIso = startDateIso,
                            totalDays = totalDays
                        )
                    )
                    showEditTripSheet = false
                }
            )
        }

        if (showAddParticipantSheet) {
            ParticipantEditorSheet(
                trip = currentBundle.trip,
                initialParticipant = null,
                onDismiss = { showAddParticipantSheet = false },
                onSave = { name, groupName, presentDays, weight, excludedIds ->
                    viewModel.addParticipant(
                        name = name,
                        groupName = groupName,
                        presentDays = presentDays.sorted(),
                        weight = weight,
                        excludedCategoryIds = excludedIds
                    )
                    showAddParticipantSheet = false
                }
            )
        }

        participantToEdit?.let { editing ->
            ParticipantEditorSheet(
                trip = currentBundle.trip,
                initialParticipant = editing,
                onDismiss = { participantToEdit = null },
                onSave = { name, groupName, presentDays, weight, excludedIds ->
                    viewModel.updateParticipant(
                        editing.copy(
                            name = name,
                            groupName = groupName,
                            presentDays = presentDays.sorted(),
                            weight = weight,
                            excludedCategoryIds = excludedIds
                        )
                    )
                    participantToEdit = null
                },
                onDelete = {
                    participantToEdit = null
                    participantToConfirmDelete = editing
                }
            )
        }

        participantToConfirmDelete?.let { target ->
            ConfirmActionDialog(
                title = "Remover participante?",
                message = "Remover \"${target.name}\" recalculará os gastos nos dias em que estava presente.",
                confirmLabel = "Remover",
                onDismiss = { participantToConfirmDelete = null },
                onConfirm = {
                    viewModel.deleteParticipant(target.id)
                    participantToConfirmDelete = null
                }
            )
        }

        if (showAddExpenseSheet) {
            ExpenseEditorSheet(
                bundle = currentBundle,
                initialExpense = null,
                onDismiss = { showAddExpenseSheet = false },
                onCreateCustomCategory = { catName -> viewModel.addCustomCategory(catName) },
                onSave = { desc, amount, payerId, catId, mode, days, included ->
                    viewModel.addExpense(desc, amount, payerId, catId, mode, days, included)
                    showAddExpenseSheet = false
                }
            )
        }

        expenseToEdit?.let { editing ->
            ExpenseEditorSheet(
                bundle = currentBundle,
                initialExpense = editing,
                onDismiss = { expenseToEdit = null },
                onCreateCustomCategory = { catName -> viewModel.addCustomCategory(catName) },
                onSave = { desc, amount, payerId, catId, mode, days, included ->
                    viewModel.updateExpense(
                        editing.copy(
                            description = desc,
                            amount = amount,
                            paidByParticipantId = payerId,
                            categoryId = catId,
                            splitMode = mode,
                            coveredDays = days,
                            includedParticipantIds = included
                        )
                    )
                    expenseToEdit = null
                }
            )
        }

        if (showAddShoppingSheet) {
            ShoppingItemEditorSheet(
                initialItem = null,
                onDismiss = { showAddShoppingSheet = false },
                onSave = { name, qty, est ->
                    viewModel.addShoppingItem(name, qty, est)
                    showAddShoppingSheet = false
                }
            )
        }

        shoppingItemToEdit?.let { editing ->
            ShoppingItemEditorSheet(
                initialItem = editing,
                onDismiss = { shoppingItemToEdit = null },
                onSave = { name, qty, est ->
                    viewModel.updateShoppingItem(
                        editing.copy(name = name, quantity = qty, estimatedPrice = est)
                    )
                    shoppingItemToEdit = null
                }
            )
        }

        shoppingItemToBuy?.let { buying ->
            BuyShoppingItemSheet(
                item = buying,
                bundle = currentBundle,
                onDismiss = { shoppingItemToBuy = null },
                onConfirm = { payerId, actualPrice, catId, days ->
                    viewModel.markShoppingItemBought(buying.id, payerId, actualPrice, catId, days)
                    shoppingItemToBuy = null
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Compra registrada e lançada nas despesas.")
                    }
                }
            )
        }

        if (showAddReceiptSheet) {
            AddReceiptSourceSheet(
                onDismiss = { showAddReceiptSheet = false },
                onCameraClick = {
                    showAddReceiptSheet = false
                    launchCamera()
                },
                onGalleryClick = {
                    showAddReceiptSheet = false
                    galleryLauncher.launch("image/*")
                }
            )
        }

        activeReceiptForOcr?.let { receipt ->
            OcrImportSheet(
                receipt = receipt,
                recognizedText = ocrRecognizedText,
                bundle = currentBundle,
                onDismiss = { activeReceiptForOcr = null },
                onImportAsExpense = { desc, amount, payerId, catId, days ->
                    viewModel.addExpense(
                        description = desc,
                        amount = amount,
                        paidByParticipantId = payerId,
                        categoryId = catId,
                        splitMode = com.rhlambertucci.splittrip.model.ExpenseSplitMode.BY_DAYS,
                        coveredDays = days,
                        linkedReceiptId = receipt.id
                    )
                    activeReceiptForOcr = null
                    selectedTabIdx = 1
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Despesa lançada a partir da nota fiscal.")
                    }
                },
                onImportAsShoppingItems = { items, markBought, payerId, catId, days ->
                    viewModel.importOcrAsShoppingItems(items, markBought, payerId, catId, days)
                    activeReceiptForOcr = null
                    selectedTabIdx = 2
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("${items.size} itens importados para a lista.")
                    }
                }
            )
        }
    }
}

private fun tabIcon(tab: DetailTab) = when (tab) {
    DetailTab.OVERVIEW -> Icons.Rounded.Group
    DetailTab.EXPENSES -> Icons.AutoMirrored.Rounded.ReceiptLong
    DetailTab.SHOPPING -> Icons.Rounded.ShoppingCart
    DetailTab.RECEIPTS -> Icons.Rounded.Receipt
}
