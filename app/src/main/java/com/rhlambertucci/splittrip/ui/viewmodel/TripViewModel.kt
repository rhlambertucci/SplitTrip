package com.rhlambertucci.splittrip.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rhlambertucci.splittrip.data.TripRepository
import com.rhlambertucci.splittrip.domain.SplitCalculator
import com.rhlambertucci.splittrip.model.CategoryIcon
import com.rhlambertucci.splittrip.model.Expense
import com.rhlambertucci.splittrip.model.ExpenseSplitMode
import com.rhlambertucci.splittrip.model.Participant
import com.rhlambertucci.splittrip.model.RecordedTransfer
import com.rhlambertucci.splittrip.model.SettlementRecord
import com.rhlambertucci.splittrip.model.SettlementType
import com.rhlambertucci.splittrip.model.ShoppingItem
import com.rhlambertucci.splittrip.model.ShoppingStatus
import com.rhlambertucci.splittrip.model.Trip
import com.rhlambertucci.splittrip.model.TripBundle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TripViewModel(private val repository: TripRepository) : ViewModel() {

    val tripsState: StateFlow<List<TripBundle>> = repository.trips

    val tripCalculationsById: StateFlow<Map<String, SplitCalculator.TripCalculation>> = tripsState
        .map { bundles ->
            bundles.associate { bundle -> bundle.trip.id to SplitCalculator.calculate(bundle) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val _selectedTripId = MutableStateFlow<String?>(null)
    val selectedTripId: StateFlow<String?> = _selectedTripId.asStateFlow()

    val selectedTripBundle: StateFlow<TripBundle?> = combine(
        tripsState,
        _selectedTripId
    ) { trips, selectedId ->
        trips.find { it.trip.id == selectedId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val tripCalculation: StateFlow<SplitCalculator.TripCalculation?> = selectedTripBundle
        .map { bundle -> bundle?.let { SplitCalculator.calculate(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun selectTrip(tripId: String?) {
        _selectedTripId.value = tripId
    }

    fun addTrip(
        name: String,
        startDateIso: String,
        totalDays: Int,
        onCreated: ((Trip) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val trip = repository.addTrip(name, startDateIso, totalDays)
            _selectedTripId.value = trip.id
            onCreated?.invoke(trip)
        }
    }

    fun updateTrip(trip: Trip) {
        viewModelScope.launch {
            repository.updateTrip(trip)
        }
    }

    fun deleteTrip(tripId: String) {
        viewModelScope.launch {
            if (_selectedTripId.value == tripId) {
                _selectedTripId.value = null
            }
            repository.deleteTrip(tripId)
        }
    }

    fun addCustomCategory(name: String, icon: CategoryIcon = CategoryIcon.OTHER) {
        val tripId = _selectedTripId.value ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addCustomCategory(tripId, name, icon)
        }
    }

    fun addParticipant(
        name: String,
        groupName: String? = null,
        presentDays: List<Int>,
        weight: Double = 1.0,
        excludedCategoryIds: Set<String> = emptySet()
    ) {
        val tripId = _selectedTripId.value ?: return
        viewModelScope.launch {
            repository.addParticipant(
                tripId = tripId,
                name = name,
                groupName = groupName,
                presentDays = presentDays,
                weight = weight,
                excludedCategoryIds = excludedCategoryIds
            )
        }
    }

    fun updateParticipant(participant: Participant) {
        viewModelScope.launch {
            repository.updateParticipant(participant)
        }
    }

    fun deleteParticipant(participantId: String) {
        val tripId = _selectedTripId.value ?: return
        viewModelScope.launch {
            repository.deleteParticipant(tripId, participantId)
        }
    }

    fun addExpense(
        description: String,
        amount: Double,
        paidByParticipantId: String,
        categoryId: String,
        splitMode: ExpenseSplitMode,
        coveredDays: List<Int>,
        includedParticipantIds: List<String>? = null,
        linkedReceiptId: String? = null
    ) {
        val tripId = _selectedTripId.value ?: return
        viewModelScope.launch {
            repository.addExpense(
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
        }
    }

    fun updateExpense(expense: Expense) {
        viewModelScope.launch {
            repository.updateExpense(expense)
        }
    }

    fun deleteExpense(expenseId: String) {
        val tripId = _selectedTripId.value ?: return
        viewModelScope.launch {
            repository.deleteExpense(tripId, expenseId)
        }
    }

    fun proposePartialCheckout(departingParticipantIds: Set<String>): SplitCalculator.PartialCheckoutProposal? {
        val bundle = selectedTripBundle.value ?: return null
        return SplitCalculator.proposePartialCheckout(bundle, departingParticipantIds)
    }

    fun confirmPartialCheckout(
        title: String,
        settledParticipantIds: List<String>,
        transfers: List<RecordedTransfer>,
        note: String = "",
        onCreated: ((SettlementRecord) -> Unit)? = null
    ) {
        val tripId = _selectedTripId.value ?: return
        viewModelScope.launch {
            val record = SettlementRecord(
                tripId = tripId,
                title = title.trim(),
                type = SettlementType.PARTIAL_CHECKOUT,
                settledParticipantIds = settledParticipantIds,
                transfers = transfers.filter { it.amount > 0.005 },
                note = note.trim()
            )
            val saved = repository.addSettlementRecord(record)
            onCreated?.invoke(saved)
        }
    }

    fun reopenSettlement(recordId: String) {
        val tripId = _selectedTripId.value ?: return
        viewModelScope.launch {
            repository.deleteSettlementRecord(tripId, recordId)
        }
    }

    fun addShoppingItem(name: String, quantity: String, estimatedPrice: Double) {
        val tripId = _selectedTripId.value ?: return
        viewModelScope.launch {
            repository.addShoppingItem(tripId, name, quantity, estimatedPrice)
        }
    }

    fun updateShoppingItem(item: ShoppingItem) {
        val tripId = _selectedTripId.value ?: return
        viewModelScope.launch {
            repository.updateShoppingItem(tripId, item)
        }
    }

    fun markShoppingItemBought(
        itemId: String,
        paidByParticipantId: String,
        actualPrice: Double,
        categoryId: String,
        coveredDays: List<Int>
    ) {
        val tripId = _selectedTripId.value ?: return
        viewModelScope.launch {
            repository.markShoppingItemBought(
                tripId = tripId,
                itemId = itemId,
                paidByParticipantId = paidByParticipantId,
                actualPrice = actualPrice,
                categoryId = categoryId,
                coveredDays = coveredDays
            )
        }
    }

    fun revertShoppingItemUnbought(itemId: String, newStatus: ShoppingStatus) {
        val tripId = _selectedTripId.value ?: return
        viewModelScope.launch {
            repository.revertShoppingItemUnbought(tripId, itemId, newStatus)
        }
    }

    fun deleteShoppingItem(itemId: String) {
        val tripId = _selectedTripId.value ?: return
        viewModelScope.launch {
            repository.deleteShoppingItem(tripId, itemId)
        }
    }

    fun importOcrAsShoppingItems(
        items: List<Pair<String, Double>>,
        markAsBought: Boolean,
        paidByParticipantId: String?,
        categoryId: String,
        coveredDays: List<Int>
    ) {
        val tripId = _selectedTripId.value ?: return
        viewModelScope.launch {
            items.forEach { (name, price) ->
                val created = repository.addShoppingItem(tripId, name, "", price)
                if (markAsBought && !paidByParticipantId.isNullOrBlank()) {
                    repository.markShoppingItemBought(
                        tripId = tripId,
                        itemId = created.id,
                        paidByParticipantId = paidByParticipantId,
                        actualPrice = price,
                        categoryId = categoryId,
                        coveredDays = coveredDays
                    )
                }
            }
        }
    }

    fun addReceipt(description: String, totalAmount: Double, imagePath: String, dateLabel: String) {
        val tripId = _selectedTripId.value ?: return
        viewModelScope.launch {
            repository.addReceipt(tripId, description, totalAmount, imagePath, dateLabel)
        }
    }

    fun deleteReceipt(receiptId: String) {
        val tripId = _selectedTripId.value ?: return
        viewModelScope.launch {
            repository.deleteReceipt(tripId, receiptId)
        }
    }

    fun seedSampleReveillonTrip() {
        viewModelScope.launch {
            val trip = repository.seedSampleReveillonTripIfEmpty()
            if (trip != null && _selectedTripId.value == null) {
                _selectedTripId.value = trip.id
            }
        }
    }
}
