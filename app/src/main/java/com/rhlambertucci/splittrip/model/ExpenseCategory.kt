package com.rhlambertucci.splittrip.model

import kotlinx.serialization.Serializable

@Serializable
enum class CategoryIcon {
    LODGING,
    FOOD,
    DRINKS,
    BBQ,
    TRANSPORT,
    ACTIVITIES,
    SHOPPING,
    OTHER
}

@Serializable
data class ExpenseCategory(
    val id: String,
    val name: String,
    val icon: CategoryIcon = CategoryIcon.OTHER,
    val isCustom: Boolean = false
)

object DefaultCategories {
    const val LODGING_ID = "lodging"
    const val FOOD_ID = "food"
    const val DRINKS_ID = "drinks"
    const val BBQ_ID = "bbq"
    const val TRANSPORT_ID = "transport"
    const val ACTIVITIES_ID = "activities"
    const val OTHERS_ID = "others"

    val lodging = ExpenseCategory(LODGING_ID, "Hospedagem", CategoryIcon.LODGING)
    val food = ExpenseCategory(FOOD_ID, "Alimentação", CategoryIcon.FOOD)
    val drinks = ExpenseCategory(DRINKS_ID, "Bebidas", CategoryIcon.DRINKS)
    val bbq = ExpenseCategory(BBQ_ID, "Churrasco", CategoryIcon.BBQ)
    val transport = ExpenseCategory(TRANSPORT_ID, "Transporte", CategoryIcon.TRANSPORT)
    val activities = ExpenseCategory(ACTIVITIES_ID, "Passeios", CategoryIcon.ACTIVITIES)
    val others = ExpenseCategory(OTHERS_ID, "Outros", CategoryIcon.OTHER)

    val all: List<ExpenseCategory> = listOf(
        lodging,
        food,
        drinks,
        bbq,
        transport,
        activities,
        others
    )

    fun findById(id: String, customCategories: List<ExpenseCategory> = emptyList()): ExpenseCategory {
        return (all + customCategories).find { it.id == id } ?: others
    }
}
