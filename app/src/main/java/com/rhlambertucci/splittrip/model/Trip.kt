package com.rhlambertucci.splittrip.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Trip(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val startDateIso: String,
    val totalDays: Int = 1,
    val customCategories: List<ExpenseCategory> = emptyList()
) {
    fun allCategories(): List<ExpenseCategory> = DefaultCategories.all + customCategories

    fun allDayNumbers(): List<Int> = (1..maxOf(1, totalDays)).toList()
}
