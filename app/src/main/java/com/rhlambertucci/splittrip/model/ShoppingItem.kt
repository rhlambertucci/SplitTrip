package com.rhlambertucci.splittrip.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class ShoppingStatus {
    PENDING,
    BOUGHT,
    LEFTOVER,
    MISSING
}

@Serializable
data class ShoppingItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val quantity: String = "",
    val estimatedPrice: Double = 0.0,
    val status: ShoppingStatus = ShoppingStatus.PENDING,
    val detail: String = "",
    val linkedExpenseId: String? = null,
    val paidByParticipantId: String? = null,
    val actualPrice: Double = 0.0,
    val categoryId: String? = null,
    val coveredDays: List<Int> = emptyList()
)
