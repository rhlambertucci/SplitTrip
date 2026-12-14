package com.rhlambertucci.splittrip.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Participant(
    val id: String = UUID.randomUUID().toString(),
    val tripId: String,
    val name: String,
    val groupName: String? = null,
    val presentDays: List<Int> = listOf(1),
    val weight: Double = 1.0,
    val excludedCategoryIds: Set<String> = emptySet()
)
