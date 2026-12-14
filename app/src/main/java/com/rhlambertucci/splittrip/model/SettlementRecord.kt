package com.rhlambertucci.splittrip.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class SettlementType {
    PARTIAL_CHECKOUT,
    MANUAL_PAYMENT
}

@Serializable
data class RecordedTransfer(
    val fromParticipantId: String,
    val fromLabel: String,
    val toParticipantId: String,
    val toLabel: String,
    val amount: Double
)

@Serializable
data class SettlementRecord(
    val id: String = UUID.randomUUID().toString(),
    val tripId: String,
    val title: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val type: SettlementType = SettlementType.PARTIAL_CHECKOUT,
    val settledParticipantIds: List<String> = emptyList(),
    val transfers: List<RecordedTransfer> = emptyList(),
    val note: String = ""
)
