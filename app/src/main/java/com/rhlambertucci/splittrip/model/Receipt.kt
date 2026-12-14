package com.rhlambertucci.splittrip.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Receipt(
    val id: String = UUID.randomUUID().toString(),
    val description: String,
    val totalAmount: Double = 0.0,
    val imagePath: String,
    val dateLabel: String
)
