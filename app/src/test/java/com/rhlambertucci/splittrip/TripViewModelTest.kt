package com.rhlambertucci.splittrip

import com.rhlambertucci.splittrip.data.TripRepository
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
import com.rhlambertucci.splittrip.model.Trip
import com.rhlambertucci.splittrip.model.TripBundle
import com.rhlambertucci.splittrip.ui.viewmodel.TripViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class TripViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: FakeTripRepository
    private lateinit var viewModel: TripViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeTripRepository()
        viewModel = TripViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialStateIsEmpty() = runTest(testDispatcher) {
        assertTrue(viewModel.tripsState.value.isEmpty())
        assertNull(viewModel.selectedTripId.value)
        assertNull(viewModel.selectedTripBundle.value)
        assertNull(viewModel.tripCalculation.value)
    }

    @Test
    fun addTripInvokesOnCreatedCallbackWithNewTrip() = runTest(testDispatcher) {
        var createdTrip: Trip? = null
        viewModel.addTrip("Réveillon Salvador", "2026-12-28", 7) { trip ->
            createdTrip = trip
        }

        assertNotNull(createdTrip)
        assertEquals("Réveillon Salvador", createdTrip?.name)
        assertEquals(createdTrip?.id, viewModel.selectedTripId.value)
    }

    @Test
    fun addTripParticipantsExpenseAndPartialCheckout() = runTest(testDispatcher) {
        val job1 = backgroundScope.launch { viewModel.selectedTripBundle.collect {} }
        val job2 = backgroundScope.launch { viewModel.tripCalculation.collect {} }

        viewModel.addTrip("Sítio Réveillon", "2026-12-28", 7)
        val tripId = viewModel.selectedTripId.value
        assertNotNull(tripId)

        viewModel.addParticipant("Rafael", null, (1..7).toList())
        viewModel.addParticipant("Diego", "Casal", listOf(1, 2))

        val participants = viewModel.selectedTripBundle.value!!.participants
        val rafaelId = participants.first { it.name == "Rafael" }.id
        val diegoId = participants.first { it.name == "Diego" }.id

        viewModel.addExpense(
            description = "Casa 7 dias",
            amount = 700.0,
            paidByParticipantId = rafaelId,
            categoryId = DefaultCategories.LODGING_ID,
            splitMode = ExpenseSplitMode.BY_DAYS,
            coveredDays = (1..7).toList()
        )

        val proposal = viewModel.proposePartialCheckout(setOf(diegoId))!!
        // Days 1-2: 100/day / 2 = 50/day -> Diego owes 100
        assertEquals(-100.0, proposal.netBalanceToSettle, 0.01)

        viewModel.confirmPartialCheckout(
            title = "Saída Diego",
            settledParticipantIds = listOf(diegoId),
            transfers = proposal.suggestedTransfers
        )

        val calc = viewModel.tripCalculation.value!!
        assertTrue(calc.finalTransfers.isEmpty())
        assertEquals(1, viewModel.selectedTripBundle.value!!.settlements.size)

        val recordId = viewModel.selectedTripBundle.value!!.settlements.first().id
        viewModel.reopenSettlement(recordId)
        assertEquals(0, viewModel.selectedTripBundle.value!!.settlements.size)
        assertEquals(1, viewModel.tripCalculation.value!!.finalTransfers.size)

        job1.cancel()
        job2.cancel()
    }

    @Test
    fun shoppingItemBoughtCreatesAndDeletesLinkedExpense() = runTest(testDispatcher) {
        val job1 = backgroundScope.launch { viewModel.selectedTripBundle.collect {} }

        viewModel.addTrip("Praia", "2026-12-28", 3)
        viewModel.addParticipant("Ana", null, listOf(1, 2, 3))
        val anaId = viewModel.selectedTripBundle.value!!.participants.first().id

        viewModel.addShoppingItem("Carvão", "2 sacos", 40.0)
        val itemId = viewModel.selectedTripBundle.value!!.shoppingList.first().id

        viewModel.markShoppingItemBought(
            itemId = itemId,
            paidByParticipantId = anaId,
            actualPrice = 48.0,
            categoryId = DefaultCategories.BBQ_ID,
            coveredDays = listOf(1, 2)
        )

        val bundleAfterBuy = viewModel.selectedTripBundle.value!!
        assertEquals(1, bundleAfterBuy.expenses.size)
        assertEquals(48.0, bundleAfterBuy.expenses.first().amount, 0.01)
        assertEquals(ShoppingStatus.BOUGHT, bundleAfterBuy.shoppingList.first().status)

        viewModel.revertShoppingItemUnbought(itemId, ShoppingStatus.PENDING)
        val bundleAfterRevert = viewModel.selectedTripBundle.value!!
        assertTrue(bundleAfterRevert.expenses.isEmpty())
        assertEquals(ShoppingStatus.PENDING, bundleAfterRevert.shoppingList.first().status)

        job1.cancel()
    }
}

private class FakeTripRepository : TripRepository {
    private val _trips = MutableStateFlow<List<TripBundle>>(emptyList())
    override val trips: StateFlow<List<TripBundle>> = _trips.asStateFlow()

    private fun updateBundle(tripId: String, block: (TripBundle) -> TripBundle) {
        _trips.value = _trips.value.map { if (it.trip.id == tripId) block(it) else it }
    }

    override suspend fun addTrip(name: String, startDateIso: String, totalDays: Int): Trip {
        val trip = Trip(name = name, startDateIso = startDateIso, totalDays = totalDays)
        _trips.value = _trips.value + TripBundle(trip = trip)
        return trip
    }

    override suspend fun updateTrip(trip: Trip) {
        updateBundle(trip.id) { it.copy(trip = trip) }
    }

    override suspend fun deleteTrip(tripId: String) {
        _trips.value = _trips.value.filterNot { it.trip.id == tripId }
    }

    override suspend fun addCustomCategory(tripId: String, name: String, icon: CategoryIcon): ExpenseCategory {
        val cat = ExpenseCategory("custom_${UUID.randomUUID()}", name, icon, true)
        updateBundle(tripId) { it.copy(trip = it.trip.copy(customCategories = it.trip.customCategories + cat)) }
        return cat
    }

    override suspend fun addParticipant(
        tripId: String,
        name: String,
        groupName: String?,
        presentDays: List<Int>,
        weight: Double,
        excludedCategoryIds: Set<String>
    ): Participant {
        val p = Participant(
            tripId = tripId,
            name = name,
            groupName = groupName,
            presentDays = presentDays,
            weight = weight,
            excludedCategoryIds = excludedCategoryIds
        )
        updateBundle(tripId) { it.copy(participants = it.participants + p) }
        return p
    }

    override suspend fun updateParticipant(participant: Participant) {
        updateBundle(participant.tripId) { b ->
            b.copy(participants = b.participants.map { if (it.id == participant.id) participant else it })
        }
    }

    override suspend fun deleteParticipant(tripId: String, participantId: String) {
        updateBundle(tripId) { b ->
            b.copy(participants = b.participants.filterNot { it.id == participantId })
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
            description = description,
            amount = amount,
            paidByParticipantId = paidByParticipantId,
            categoryId = categoryId,
            splitMode = splitMode,
            coveredDays = coveredDays,
            includedParticipantIds = includedParticipantIds,
            linkedReceiptId = linkedReceiptId
        )
        updateBundle(tripId) { it.copy(expenses = it.expenses + expense) }
        return expense
    }

    override suspend fun updateExpense(expense: Expense) {
        updateBundle(expense.tripId) { b ->
            b.copy(expenses = b.expenses.map { if (it.id == expense.id) expense else it })
        }
    }

    override suspend fun deleteExpense(tripId: String, expenseId: String) {
        updateBundle(tripId) { b ->
            b.copy(expenses = b.expenses.filterNot { it.id == expenseId })
        }
    }

    override suspend fun addSettlementRecord(record: SettlementRecord): SettlementRecord {
        updateBundle(record.tripId) { it.copy(settlements = it.settlements + record) }
        return record
    }

    override suspend fun deleteSettlementRecord(tripId: String, recordId: String) {
        updateBundle(tripId) { b ->
            b.copy(settlements = b.settlements.filterNot { it.id == recordId })
        }
    }

    override suspend fun addShoppingItem(tripId: String, name: String, quantity: String, estimatedPrice: Double): ShoppingItem {
        val item = ShoppingItem(name = name, quantity = quantity, estimatedPrice = estimatedPrice)
        updateBundle(tripId) { it.copy(shoppingList = it.shoppingList + item) }
        return item
    }

    override suspend fun updateShoppingItem(tripId: String, item: ShoppingItem) {
        updateBundle(tripId) { b ->
            b.copy(shoppingList = b.shoppingList.map { if (it.id == item.id) item else it })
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
        updateBundle(tripId) { b ->
            val item = b.shoppingList.find { it.id == itemId } ?: return@updateBundle b
            val expId = item.linkedExpenseId ?: UUID.randomUUID().toString()
            val exp = Expense(
                id = expId,
                tripId = tripId,
                description = item.name,
                amount = actualPrice,
                paidByParticipantId = paidByParticipantId,
                categoryId = categoryId,
                splitMode = ExpenseSplitMode.BY_DAYS,
                coveredDays = coveredDays,
                linkedShoppingItemId = item.id
            )
            b.copy(
                expenses = b.expenses.filterNot { it.id == expId } + exp,
                shoppingList = b.shoppingList.map {
                    if (it.id == itemId) it.copy(
                        status = ShoppingStatus.BOUGHT,
                        linkedExpenseId = expId,
                        paidByParticipantId = paidByParticipantId,
                        actualPrice = actualPrice,
                        categoryId = categoryId,
                        coveredDays = coveredDays
                    ) else it
                }
            )
        }
    }

    override suspend fun revertShoppingItemUnbought(tripId: String, itemId: String, newStatus: ShoppingStatus) {
        updateBundle(tripId) { b ->
            val item = b.shoppingList.find { it.id == itemId } ?: return@updateBundle b
            b.copy(
                expenses = b.expenses.filterNot { it.id == item.linkedExpenseId },
                shoppingList = b.shoppingList.map {
                    if (it.id == itemId) it.copy(status = newStatus, linkedExpenseId = null) else it
                }
            )
        }
    }

    override suspend fun deleteShoppingItem(tripId: String, itemId: String) {
        updateBundle(tripId) { b ->
            b.copy(shoppingList = b.shoppingList.filterNot { it.id == itemId })
        }
    }

    override suspend fun addReceipt(tripId: String, description: String, totalAmount: Double, imagePath: String, dateLabel: String): Receipt {
        val r = Receipt(description = description, totalAmount = totalAmount, imagePath = imagePath, dateLabel = dateLabel)
        updateBundle(tripId) { it.copy(receipts = it.receipts + r) }
        return r
    }

    override suspend fun deleteReceipt(tripId: String, receiptId: String) {
        updateBundle(tripId) { b -> b.copy(receipts = b.receipts.filterNot { it.id == receiptId }) }
    }

    override suspend fun seedSampleReveillonTripIfEmpty(): Trip? = null
}
