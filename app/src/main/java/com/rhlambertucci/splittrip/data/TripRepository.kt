package com.rhlambertucci.splittrip.data

import com.rhlambertucci.splittrip.model.CategoryIcon
import com.rhlambertucci.splittrip.model.DefaultCategories
import com.rhlambertucci.splittrip.model.Expense
import com.rhlambertucci.splittrip.model.ExpenseCategory
import com.rhlambertucci.splittrip.model.ExpenseSplitMode
import com.rhlambertucci.splittrip.model.Participant
import com.rhlambertucci.splittrip.model.Receipt
import com.rhlambertucci.splittrip.model.SettlementRecord
import com.rhlambertucci.splittrip.model.ShoppingItem
import com.rhlambertucci.splittrip.model.ShoppingStatus
import com.rhlambertucci.splittrip.model.SplitTripStorage
import com.rhlambertucci.splittrip.model.Trip
import com.rhlambertucci.splittrip.model.TripBundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

interface TripRepository {
    val trips: StateFlow<List<TripBundle>>

    suspend fun addTrip(name: String, startDateIso: String, totalDays: Int): Trip
    suspend fun updateTrip(trip: Trip)
    suspend fun deleteTrip(tripId: String)
    suspend fun addCustomCategory(tripId: String, name: String, icon: CategoryIcon = CategoryIcon.OTHER): ExpenseCategory

    suspend fun addParticipant(
        tripId: String,
        name: String,
        groupName: String? = null,
        presentDays: List<Int>,
        weight: Double = 1.0,
        excludedCategoryIds: Set<String> = emptySet()
    ): Participant

    suspend fun updateParticipant(participant: Participant)
    suspend fun deleteParticipant(tripId: String, participantId: String)

    suspend fun addExpense(
        tripId: String,
        description: String,
        amount: Double,
        paidByParticipantId: String,
        categoryId: String,
        splitMode: ExpenseSplitMode,
        coveredDays: List<Int>,
        includedParticipantIds: List<String>? = null,
        linkedReceiptId: String? = null
    ): Expense

    suspend fun updateExpense(expense: Expense)
    suspend fun deleteExpense(tripId: String, expenseId: String)

    suspend fun addSettlementRecord(record: SettlementRecord): SettlementRecord
    suspend fun deleteSettlementRecord(tripId: String, recordId: String)

    suspend fun addShoppingItem(tripId: String, name: String, quantity: String, estimatedPrice: Double): ShoppingItem
    suspend fun updateShoppingItem(tripId: String, item: ShoppingItem)
    suspend fun markShoppingItemBought(
        tripId: String,
        itemId: String,
        paidByParticipantId: String,
        actualPrice: Double,
        categoryId: String,
        coveredDays: List<Int>
    )
    suspend fun revertShoppingItemUnbought(tripId: String, itemId: String, newStatus: ShoppingStatus)
    suspend fun deleteShoppingItem(tripId: String, itemId: String)

    suspend fun addReceipt(tripId: String, description: String, totalAmount: Double, imagePath: String, dateLabel: String): Receipt
    suspend fun deleteReceipt(tripId: String, receiptId: String)

    suspend fun seedSampleReveillonTripIfEmpty(): Trip?
}

class FileTripRepository(
    private val filesDir: File,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) : TripRepository {

    private val dataFile = File(filesDir, "splittrip_data.json")
    private val tempFile = File(filesDir, "splittrip_data.json.tmp")
    private val mutex = Mutex()

    private val _trips = MutableStateFlow<List<TripBundle>>(emptyList())
    override val trips: StateFlow<List<TripBundle>> = _trips.asStateFlow()

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    init {
        scope.launch {
            mutex.withLock {
                _trips.value = readFromDisk()
            }
        }
    }

    private suspend fun readFromDisk(): List<TripBundle> = withContext(Dispatchers.IO) {
        try {
            if (!dataFile.exists()) return@withContext emptyList()
            val raw = dataFile.readText()
            if (raw.isBlank()) return@withContext emptyList()
            json.decodeFromString<SplitTripStorage>(raw).trips
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    private suspend fun writeToDisk(bundles: List<TripBundle>) = withContext(Dispatchers.IO) {
        try {
            if (!filesDir.exists()) filesDir.mkdirs()
            val payload = json.encodeToString(SplitTripStorage(schemaVersion = 2, trips = bundles))
            tempFile.writeText(payload)
            if (dataFile.exists() && !tempFile.renameTo(dataFile)) {
                dataFile.writeText(payload)
                tempFile.delete()
            } else if (!dataFile.exists()) {
                tempFile.renameTo(dataFile)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun mutateTrips(transform: (List<TripBundle>) -> List<TripBundle>) {
        mutex.withLock {
            val updated = transform(_trips.value)
            _trips.value = updated
            writeToDisk(updated)
        }
    }

    private suspend fun mutateBundle(tripId: String, transform: (TripBundle) -> TripBundle) {
        mutateTrips { current ->
            current.map { bundle ->
                if (bundle.trip.id == tripId) transform(bundle) else bundle
            }
        }
    }

    override suspend fun addTrip(name: String, startDateIso: String, totalDays: Int): Trip {
        val trip = Trip(
            name = name.trim(),
            startDateIso = startDateIso,
            totalDays = maxOf(1, totalDays)
        )
        mutateTrips { it + TripBundle(trip = trip) }
        return trip
    }

    override suspend fun updateTrip(trip: Trip) {
        val safeDays = maxOf(1, trip.totalDays)
        val cleanTrip = trip.copy(name = trip.name.trim(), totalDays = safeDays)
        mutateBundle(trip.id) { bundle ->
            val validDayRange = 1..safeDays
            val clampedParticipants = bundle.participants.map { p ->
                val filtered = p.presentDays.filter { it in validDayRange }.ifEmpty { listOf(1) }
                p.copy(presentDays = filtered)
            }
            val clampedExpenses = bundle.expenses.map { e ->
                if (e.splitMode == ExpenseSplitMode.BY_DAYS) {
                    val filtered = e.coveredDays.filter { it in validDayRange }.ifEmpty { (1..safeDays).toList() }
                    e.copy(coveredDays = filtered)
                } else e
            }
            bundle.copy(trip = cleanTrip, participants = clampedParticipants, expenses = clampedExpenses)
        }
    }

    override suspend fun deleteTrip(tripId: String) {
        var receiptsToDelete: List<Receipt> = emptyList()
        mutateTrips { current ->
            receiptsToDelete = current.find { it.trip.id == tripId }?.receipts.orEmpty()
            current.filterNot { it.trip.id == tripId }
        }
        withContext(Dispatchers.IO) {
            receiptsToDelete.forEach { receipt ->
                runCatching { File(receipt.imagePath).delete() }
            }
        }
    }

    override suspend fun addCustomCategory(tripId: String, name: String, icon: CategoryIcon): ExpenseCategory {
        val category = ExpenseCategory(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            icon = icon,
            isCustom = true
        )
        mutateBundle(tripId) { bundle ->
            bundle.copy(trip = bundle.trip.copy(customCategories = bundle.trip.customCategories + category))
        }
        return category
    }

    override suspend fun addParticipant(
        tripId: String,
        name: String,
        groupName: String?,
        presentDays: List<Int>,
        weight: Double,
        excludedCategoryIds: Set<String>
    ): Participant {
        val participant = Participant(
            tripId = tripId,
            name = name.trim(),
            groupName = groupName?.trim()?.takeIf { it.isNotEmpty() },
            presentDays = presentDays.distinct().sorted().ifEmpty { listOf(1) },
            weight = maxOf(0.0, weight),
            excludedCategoryIds = excludedCategoryIds
        )
        mutateBundle(tripId) { bundle ->
            bundle.copy(participants = bundle.participants + participant)
        }
        return participant
    }

    override suspend fun updateParticipant(participant: Participant) {
        val cleaned = participant.copy(
            name = participant.name.trim(),
            groupName = participant.groupName?.trim()?.takeIf { it.isNotEmpty() },
            presentDays = participant.presentDays.distinct().sorted().ifEmpty { listOf(1) },
            weight = maxOf(0.0, participant.weight)
        )
        mutateBundle(participant.tripId) { bundle ->
            bundle.copy(
                participants = bundle.participants.map { if (it.id == cleaned.id) cleaned else it }
            )
        }
    }

    override suspend fun deleteParticipant(tripId: String, participantId: String) {
        mutateBundle(tripId) { bundle ->
            val remainingParticipants = bundle.participants.filterNot { it.id == participantId }
            val fallbackPayerId = remainingParticipants.firstOrNull()?.id
            val updatedExpenses = if (fallbackPayerId == null) {
                emptyList()
            } else {
                bundle.expenses
                    .filterNot { it.paidByParticipantId == participantId && it.amount <= 0.0 }
                    .map { e ->
                        val newPayer = if (e.paidByParticipantId == participantId) fallbackPayerId else e.paidByParticipantId
                        val newIncluded = e.includedParticipantIds?.filterNot { it == participantId }
                        e.copy(paidByParticipantId = newPayer, includedParticipantIds = newIncluded)
                    }
            }
            val updatedSettlements = bundle.settlements
                .map { record ->
                    record.copy(
                        settledParticipantIds = record.settledParticipantIds.filterNot { it == participantId },
                        transfers = record.transfers.filterNot {
                            it.fromParticipantId == participantId || it.toParticipantId == participantId
                        }
                    )
                }
                .filter { it.settledParticipantIds.isNotEmpty() || it.transfers.isNotEmpty() }

            bundle.copy(
                participants = remainingParticipants,
                expenses = updatedExpenses,
                settlements = updatedSettlements
            )
        }
    }

    override suspend fun addExpense(
        tripId: String,
        description: String,
        amount: Double,
        paidByParticipantId: String,
        categoryId: String,
        splitMode: ExpenseSplitMode,
        coveredDays: List<Int>,
        includedParticipantIds: List<String>?,
        linkedReceiptId: String?
    ): Expense {
        val expense = Expense(
            tripId = tripId,
            description = description.trim(),
            amount = maxOf(0.0, amount),
            paidByParticipantId = paidByParticipantId,
            categoryId = categoryId,
            splitMode = splitMode,
            coveredDays = coveredDays.distinct().sorted(),
            includedParticipantIds = includedParticipantIds,
            linkedReceiptId = linkedReceiptId
        )
        mutateBundle(tripId) { bundle ->
            bundle.copy(expenses = bundle.expenses + expense)
        }
        return expense
    }

    override suspend fun updateExpense(expense: Expense) {
        val cleaned = expense.copy(
            description = expense.description.trim(),
            amount = maxOf(0.0, expense.amount),
            coveredDays = expense.coveredDays.distinct().sorted()
        )
        mutateBundle(expense.tripId) { bundle ->
            val updatedExpenses = bundle.expenses.map { if (it.id == cleaned.id) cleaned else it }
            val updatedShopping = if (cleaned.linkedShoppingItemId != null) {
                bundle.shoppingList.map { item ->
                    if (item.id == cleaned.linkedShoppingItemId) {
                        item.copy(
                            paidByParticipantId = cleaned.paidByParticipantId,
                            actualPrice = cleaned.amount,
                            categoryId = cleaned.categoryId,
                            coveredDays = cleaned.coveredDays
                        )
                    } else item
                }
            } else bundle.shoppingList

            bundle.copy(expenses = updatedExpenses, shoppingList = updatedShopping)
        }
    }

    override suspend fun deleteExpense(tripId: String, expenseId: String) {
        mutateBundle(tripId) { bundle ->
            val target = bundle.expenses.find { it.id == expenseId }
            val updatedShopping = if (target?.linkedShoppingItemId != null) {
                bundle.shoppingList.map { item ->
                    if (item.id == target.linkedShoppingItemId) {
                        item.copy(
                            status = ShoppingStatus.PENDING,
                            linkedExpenseId = null,
                            paidByParticipantId = null,
                            actualPrice = 0.0,
                            categoryId = null
                        )
                    } else item
                }
            } else bundle.shoppingList

            bundle.copy(
                expenses = bundle.expenses.filterNot { it.id == expenseId },
                shoppingList = updatedShopping
            )
        }
    }

    override suspend fun addSettlementRecord(record: SettlementRecord): SettlementRecord {
        mutateBundle(record.tripId) { bundle ->
            bundle.copy(settlements = bundle.settlements + record)
        }
        return record
    }

    override suspend fun deleteSettlementRecord(tripId: String, recordId: String) {
        mutateBundle(tripId) { bundle ->
            bundle.copy(settlements = bundle.settlements.filterNot { it.id == recordId })
        }
    }

    override suspend fun addShoppingItem(
        tripId: String,
        name: String,
        quantity: String,
        estimatedPrice: Double
    ): ShoppingItem {
        val item = ShoppingItem(
            name = name.trim(),
            quantity = quantity.trim(),
            estimatedPrice = maxOf(0.0, estimatedPrice)
        )
        mutateBundle(tripId) { bundle ->
            bundle.copy(shoppingList = bundle.shoppingList + item)
        }
        return item
    }

    override suspend fun updateShoppingItem(tripId: String, item: ShoppingItem) {
        mutateBundle(tripId) { bundle ->
            bundle.copy(shoppingList = bundle.shoppingList.map { if (it.id == item.id) item else it })
        }
    }

    override suspend fun markShoppingItemBought(
        tripId: String,
        itemId: String,
        paidByParticipantId: String,
        actualPrice: Double,
        categoryId: String,
        coveredDays: List<Int>
    ) {
        mutateBundle(tripId) { bundle ->
            val existingItem = bundle.shoppingList.find { it.id == itemId } ?: return@mutateBundle bundle
            val validDays = coveredDays.distinct().sorted().ifEmpty { bundle.trip.allDayNumbers() }
            val expenseId = existingItem.linkedExpenseId ?: UUID.randomUUID().toString()

            val linkedExpense = Expense(
                id = expenseId,
                tripId = tripId,
                description = existingItem.name,
                amount = maxOf(0.0, actualPrice),
                paidByParticipantId = paidByParticipantId,
                categoryId = categoryId,
                splitMode = ExpenseSplitMode.BY_DAYS,
                coveredDays = validDays,
                linkedShoppingItemId = existingItem.id
            )

            val hasExistingExpense = bundle.expenses.any { it.id == expenseId }
            val updatedExpenses = if (hasExistingExpense) {
                bundle.expenses.map { if (it.id == expenseId) linkedExpense else it }
            } else {
                bundle.expenses + linkedExpense
            }

            val updatedShopping = bundle.shoppingList.map { item ->
                if (item.id == itemId) {
                    item.copy(
                        status = ShoppingStatus.BOUGHT,
                        linkedExpenseId = expenseId,
                        paidByParticipantId = paidByParticipantId,
                        actualPrice = maxOf(0.0, actualPrice),
                        categoryId = categoryId,
                        coveredDays = validDays
                    )
                } else item
            }

            bundle.copy(expenses = updatedExpenses, shoppingList = updatedShopping)
        }
    }

    override suspend fun revertShoppingItemUnbought(tripId: String, itemId: String, newStatus: ShoppingStatus) {
        mutateBundle(tripId) { bundle ->
            val existingItem = bundle.shoppingList.find { it.id == itemId } ?: return@mutateBundle bundle
            val updatedExpenses = if (existingItem.linkedExpenseId != null) {
                bundle.expenses.filterNot { it.id == existingItem.linkedExpenseId }
            } else bundle.expenses

            val updatedShopping = bundle.shoppingList.map { item ->
                if (item.id == itemId) {
                    item.copy(
                        status = newStatus,
                        linkedExpenseId = null,
                        paidByParticipantId = null,
                        actualPrice = 0.0,
                        categoryId = null,
                        detail = if (newStatus == ShoppingStatus.PENDING) "" else item.detail
                    )
                } else item
            }
            bundle.copy(expenses = updatedExpenses, shoppingList = updatedShopping)
        }
    }

    override suspend fun deleteShoppingItem(tripId: String, itemId: String) {
        mutateBundle(tripId) { bundle ->
            val existingItem = bundle.shoppingList.find { it.id == itemId }
            val updatedExpenses = if (existingItem?.linkedExpenseId != null) {
                bundle.expenses.filterNot { it.id == existingItem.linkedExpenseId }
            } else bundle.expenses

            bundle.copy(
                expenses = updatedExpenses,
                shoppingList = bundle.shoppingList.filterNot { it.id == itemId }
            )
        }
    }

    override suspend fun addReceipt(
        tripId: String,
        description: String,
        totalAmount: Double,
        imagePath: String,
        dateLabel: String
    ): Receipt {
        val receipt = Receipt(
            description = description.trim(),
            totalAmount = maxOf(0.0, totalAmount),
            imagePath = imagePath,
            dateLabel = dateLabel
        )
        mutateBundle(tripId) { bundle ->
            bundle.copy(receipts = bundle.receipts + receipt)
        }
        return receipt
    }

    override suspend fun deleteReceipt(tripId: String, receiptId: String) {
        var pathToDelete: String? = null
        mutateBundle(tripId) { bundle ->
            pathToDelete = bundle.receipts.find { it.id == receiptId }?.imagePath
            bundle.copy(receipts = bundle.receipts.filterNot { it.id == receiptId })
        }
        pathToDelete?.let { path ->
            withContext(Dispatchers.IO) {
                runCatching { File(path).delete() }
            }
        }
    }

    override suspend fun seedSampleReveillonTripIfEmpty(): Trip? {
        var createdTrip: Trip? = null
        mutateTrips { current ->
            if (current.isNotEmpty()) {
                createdTrip = current.first().trip
                return@mutateTrips current
            }
            val tripId = "reveillon-demo"
            val trip = Trip(
                id = tripId,
                name = "Réveillon na Praia",
                startDateIso = "2026-12-28",
                totalDays = 7
            )
            val allDays = (1..7).toList()
            val earlyDays = listOf(1, 2)

            val rafael = Participant(id = "p-rafael", tripId = tripId, name = "Rafael", presentDays = allDays)
            val ana = Participant(id = "p-ana", tripId = tripId, name = "Ana", presentDays = allDays)
            val bruno = Participant(id = "p-bruno", tripId = tripId, name = "Bruno", groupName = "Bruno & Carla", presentDays = allDays)
            val carla = Participant(id = "p-carla", tripId = tripId, name = "Carla", groupName = "Bruno & Carla", presentDays = allDays)
            val diego = Participant(id = "p-diego", tripId = tripId, name = "Diego", groupName = "Casal (Diego & Bia)", presentDays = earlyDays)
            val bia = Participant(id = "p-bia", tripId = tripId, name = "Bia", groupName = "Casal (Diego & Bia)", presentDays = earlyDays)

            val expenses = listOf(
                Expense(
                    id = "e-casa",
                    tripId = tripId,
                    description = "Aluguel da Casa (7 diárias)",
                    amount = 7000.0,
                    paidByParticipantId = rafael.id,
                    categoryId = DefaultCategories.LODGING_ID,
                    splitMode = ExpenseSplitMode.BY_DAYS,
                    coveredDays = allDays
                ),
                Expense(
                    id = "e-mercado-12",
                    tripId = tripId,
                    description = "Supermercado Dias 1–2",
                    amount = 600.0,
                    paidByParticipantId = ana.id,
                    categoryId = DefaultCategories.FOOD_ID,
                    splitMode = ExpenseSplitMode.BY_DAYS,
                    coveredDays = earlyDays
                ),
                Expense(
                    id = "e-churrasco",
                    tripId = tripId,
                    description = "Churrasco de Chegada",
                    amount = 200.0,
                    paidByParticipantId = diego.id,
                    categoryId = DefaultCategories.BBQ_ID,
                    splitMode = ExpenseSplitMode.BY_DAYS,
                    coveredDays = listOf(1)
                ),
                Expense(
                    id = "e-mercado-37",
                    tripId = tripId,
                    description = "Reposição Mercado Dias 3–7",
                    amount = 1200.0,
                    paidByParticipantId = bruno.id,
                    categoryId = DefaultCategories.FOOD_ID,
                    splitMode = ExpenseSplitMode.BY_DAYS,
                    coveredDays = listOf(3, 4, 5, 6, 7)
                )
            )

            val shopping = listOf(
                ShoppingItem(
                    id = "s-1",
                    name = "Picanha e Linguiça",
                    quantity = "4 kg",
                    estimatedPrice = 220.0,
                    status = ShoppingStatus.BOUGHT,
                    linkedExpenseId = "e-churrasco",
                    paidByParticipantId = diego.id,
                    actualPrice = 200.0,
                    categoryId = DefaultCategories.BBQ_ID,
                    coveredDays = listOf(1)
                ),
                ShoppingItem(
                    id = "s-2",
                    name = "Gelo e Carvão",
                    quantity = "3 sacos",
                    estimatedPrice = 65.0,
                    status = ShoppingStatus.PENDING
                ),
                ShoppingItem(
                    id = "s-3",
                    name = "Café e Pães da Manhã",
                    quantity = "5 un",
                    estimatedPrice = 90.0,
                    status = ShoppingStatus.MISSING,
                    detail = "Faltou pão de forma para o Dia 4"
                )
            )

            createdTrip = trip
            listOf(
                TripBundle(
                    trip = trip,
                    participants = listOf(rafael, ana, bruno, carla, diego, bia),
                    expenses = expenses,
                    shoppingList = shopping
                )
            )
        }
        return createdTrip
    }
}
