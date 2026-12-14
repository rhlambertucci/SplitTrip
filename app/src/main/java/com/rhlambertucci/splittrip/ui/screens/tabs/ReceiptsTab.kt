package com.rhlambertucci.splittrip.ui.screens.tabs

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rhlambertucci.splittrip.model.DefaultCategories
import com.rhlambertucci.splittrip.model.Receipt
import com.rhlambertucci.splittrip.model.TripBundle
import com.rhlambertucci.splittrip.ui.components.ConfirmActionDialog
import com.rhlambertucci.splittrip.ui.components.DayChipSelector
import com.rhlambertucci.splittrip.ui.components.EmptyStateView
import com.rhlambertucci.splittrip.ui.components.MoneyText
import com.rhlambertucci.splittrip.util.ReceiptParser
import com.rhlambertucci.splittrip.util.TripDateUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ReceiptsTab(
    receipts: List<Receipt>,
    ocrLoadingReceiptId: String?,
    onAddReceiptClick: () -> Unit,
    onDeleteReceipt: (Receipt) -> Unit,
    onRunOcr: (Receipt) -> Unit,
    modifier: Modifier = Modifier
) {
    var receiptToDelete by remember { mutableStateOf<Receipt?>(null) }
    var receiptToPreview by remember { mutableStateOf<Receipt?>(null) }

    if (receipts.isEmpty()) {
        EmptyStateView(
            icon = Icons.Rounded.Receipt,
            title = "Nenhuma nota fiscal anexada",
            description = "Fotografe notas fiscais ou importe da galeria para guardar comprovantes offline e extrair itens via leitura automática (OCR).",
            actionLabel = "Anexar nota fiscal",
            onActionClick = onAddReceiptClick,
            modifier = modifier
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(receipts, key = { it.id }) { receipt ->
            ReceiptCard(
                receipt = receipt,
                isOcrLoading = ocrLoadingReceiptId == receipt.id,
                onPreview = { receiptToPreview = receipt },
                onDelete = { receiptToDelete = receipt },
                onRunOcr = { onRunOcr(receipt) }
            )
        }
    }

    receiptToPreview?.let { previewTarget ->
        FullReceiptImageDialog(
            receipt = previewTarget,
            onDismiss = { receiptToPreview = null }
        )
    }

    receiptToDelete?.let { target ->
        ConfirmActionDialog(
            title = "Excluir nota fiscal?",
            message = "A imagem de \"${target.description}\" será removida do aparelho.",
            confirmLabel = "Excluir",
            onDismiss = { receiptToDelete = null },
            onConfirm = {
                onDeleteReceipt(target)
                receiptToDelete = null
            }
        )
    }
}

@Composable
private fun ReceiptCard(
    receipt: Receipt,
    isOcrLoading: Boolean,
    onPreview: () -> Unit,
    onDelete: () -> Unit,
    onRunOcr: () -> Unit
) {
    val thumbnailBitmap by produceState<Bitmap?>(initialValue = null, key1 = receipt.imagePath) {
        value = withContext(Dispatchers.IO) {
            decodeSampledBitmap(receipt.imagePath, maxDim = 240)
        }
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .size(76.dp)
                        .clickable(onClick = onPreview)
                ) {
                    val bmp = thumbnailBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Visualizar ${receipt.description}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(MaterialTheme.shapes.medium)
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Receipt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = receipt.description,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Anexada em ${receipt.dateLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (receipt.totalAmount > 0.0) {
                        MoneyText(
                            amount = receipt.totalAmount,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Excluir", color = MaterialTheme.colorScheme.error)
                }

                Button(
                    onClick = onRunOcr,
                    enabled = !isOcrLoading,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    if (isOcrLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.DocumentScanner,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isOcrLoading) "Lendo..." else "Ler nota (OCR)")
                }
            }
        }
    }
}

@Composable
private fun FullReceiptImageDialog(
    receipt: Receipt,
    onDismiss: () -> Unit
) {
    val fullBitmap by produceState<Bitmap?>(initialValue = null, key1 = receipt.imagePath) {
        value = withContext(Dispatchers.IO) {
            decodeSampledBitmap(receipt.imagePath, maxDim = 1600)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            shape = MaterialTheme.shapes.large
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = receipt.description,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fechar imagem")
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = fullBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = receipt.description,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddReceiptSourceSheet(
    onDismiss: () -> Unit,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Anexar nota fiscal",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Escolha a origem da foto para guardar na viagem e digitalizar os itens.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onCameraClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Tirar foto com a câmera")
            }
            OutlinedButton(
                onClick = onGalleryClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Escolher da galeria")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OcrImportSheet(
    receipt: Receipt,
    recognizedText: String,
    bundle: TripBundle,
    onDismiss: () -> Unit,
    onImportAsExpense: (
        description: String,
        amount: Double,
        paidById: String,
        categoryId: String,
        coveredDays: List<Int>
    ) -> Unit,
    onImportAsShoppingItems: (
        items: List<Pair<String, Double>>,
        markAsBought: Boolean,
        paidById: String?,
        categoryId: String,
        coveredDays: List<Int>
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val parsed = remember(recognizedText) { ReceiptParser.parse(recognizedText) }
    val selectedIndices = remember(parsed) {
        mutableStateListOf<Int>().apply { addAll(parsed.items.indices) }
    }

    var importMode by remember { mutableStateOf(0) } // 0 = 1 expense, 1 = shopping items
    var expenseTitle by remember(receipt) { mutableStateOf(receipt.description) }
    var paidById by remember(bundle.participants) {
        mutableStateOf(bundle.participants.firstOrNull()?.id.orEmpty())
    }
    var categoryId by remember { mutableStateOf(DefaultCategories.FOOD_ID) }
    var selectedDays by remember(bundle.trip.totalDays) {
        mutableStateOf((1..maxOf(1, bundle.trip.totalDays)).toSet())
    }
    var markShoppingBought by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val selectedItems = selectedIndices.mapNotNull { parsed.items.getOrNull(it) }
    val selectedSum = selectedItems.sumOf { it.price }
    val effectiveTotal = if (selectedSum > 0.0) selectedSum else (parsed.detectedTotal ?: 0.0)
    var customAmountText by remember(effectiveTotal) {
        mutableStateOf(
            if (effectiveTotal > 0.0) TripDateUtil.formatDecimalForInput(effectiveTotal) else ""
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Itens identificados (OCR)",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (parsed.items.isEmpty() && (parsed.detectedTotal == null || parsed.detectedTotal <= 0.0)) {
                Text(
                    text = "Não foi possível reconhecer itens com valor legível nesta foto. Tente fotografar em local bem iluminado.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Fechar")
                }
            } else {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = importMode == 0,
                        onClick = { importMode = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text("Lançar 1 despesa")
                    }
                    SegmentedButton(
                        selected = importMode == 1,
                        onClick = { importMode = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text("Lista de compras")
                    }
                }

                if (importMode == 0) {
                    OutlinedTextField(
                        value = expenseTitle,
                        onValueChange = { expenseTitle = it },
                        label = { Text("Descrição da despesa") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customAmountText,
                        onValueChange = {
                            customAmountText = it
                            errorMsg = null
                        },
                        label = { Text("Valor total (R$)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { markShoppingBought = !markShoppingBought }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = markShoppingBought, onCheckedChange = { markShoppingBought = it })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Já marcar itens como comprados e lançar no rateio",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                if (importMode == 0 || markShoppingBought) {
                    if (bundle.participants.isNotEmpty()) {
                        Text(
                            text = "Quem pagou?",
                            style = MaterialTheme.typography.titleSmall
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            bundle.participants.forEach { p ->
                                FilterChip(
                                    selected = paidById == p.id,
                                    onClick = { paidById = p.id },
                                    label = { Text(p.name) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }

                    Text("Categoria", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        bundle.trip.allCategories().forEach { cat ->
                            FilterChip(
                                selected = categoryId == cat.id,
                                onClick = { categoryId = cat.id },
                                label = { Text(cat.name) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    DayChipSelector(
                        totalDays = bundle.trip.totalDays,
                        startDateIso = bundle.trip.startDateIso,
                        selectedDays = selectedDays,
                        onSelectionChange = { selectedDays = it },
                        title = "Dias cobertos pela nota"
                    )
                }

                if (parsed.items.isNotEmpty()) {
                    Text(
                        text = "Itens encontrados (${selectedIndices.size}/${parsed.items.size})",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            parsed.items.forEachIndexed { idx, line ->
                                val checked = idx in selectedIndices
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (checked) selectedIndices.remove(idx) else selectedIndices.add(idx)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { if (it) selectedIndices.add(idx) else selectedIndices.remove(idx) }
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = line.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    MoneyText(
                                        amount = line.price,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (idx < parsed.items.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }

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
                            if (importMode == 0) {
                                val parsedAmount = TripDateUtil.parseDecimalInput(customAmountText)
                                when {
                                    bundle.participants.isEmpty() || paidById.isBlank() ->
                                        errorMsg = "Cadastre um participante na aba Resumo primeiro."
                                    parsedAmount == null || parsedAmount <= 0.0 ->
                                        errorMsg = "Informe um valor válido."
                                    else -> onImportAsExpense(
                                        expenseTitle.trim().ifEmpty { receipt.description },
                                        parsedAmount,
                                        paidById,
                                        categoryId,
                                        selectedDays.sorted()
                                    )
                                }
                            } else {
                                if (selectedItems.isEmpty()) {
                                    errorMsg = "Selecione ao menos um item."
                                } else if (markShoppingBought && paidById.isBlank()) {
                                    errorMsg = "Selecione quem pagou ou desmarque 'comprados'."
                                } else {
                                    onImportAsShoppingItems(
                                        selectedItems.map { it.name to it.price },
                                        markShoppingBought,
                                        paidById.takeIf { it.isNotBlank() },
                                        categoryId,
                                        selectedDays.sorted()
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Importar")
                    }
                }
            }
        }
    }
}

private fun decodeSampledBitmap(path: String, maxDim: Int): Bitmap? {
    return try {
        val file = File(path)
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val width = bounds.outWidth
        val height = bounds.outHeight
        if (width <= 0 || height <= 0) return null

        var inSampleSize = 1
        while (width / inSampleSize > maxDim || height / inSampleSize > maxDim) {
            inSampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
        BitmapFactory.decodeFile(file.absolutePath, opts)
    } catch (_: Exception) {
        null
    }
}
