package com.rhlambertucci.splittrip.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class ExpenseSplitMode {
    BY_DAYS,
    EQUAL_PEOPLE
}

@Serializable
data class Expense(
    val id: String = UUID.randomUUID().toString(),
    val tripId: String,
    val description: String,
    val amount: Double,
    val paidByParticipantId: String,
    val categoryId: String,
    val splitMode: ExpenseSplitMode = ExpenseSplitMode.BY_DAYS,
    val coveredDays: List<Int> = emptyList(),
    val includedParticipantIds: List<String>? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val linkedShoppingItemId: String? = null,
    val linkedReceiptId: String? = null
)
