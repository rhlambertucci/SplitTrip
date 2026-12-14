package com.rhlambertucci.splittrip.model

import kotlinx.serialization.Serializable

@Serializable
data class TripBundle(
    val trip: Trip,
    val participants: List<Participant> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val settlements: List<SettlementRecord> = emptyList(),
    val shoppingList: List<ShoppingItem> = emptyList(),
    val receipts: List<Receipt> = emptyList()
)

@Serializable
data class SplitTripStorage(
    val schemaVersion: Int = 2,
    val trips: List<TripBundle> = emptyList()
)
