package com.rhlambertucci.splittrip.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object DashboardRoute : NavKey

@Serializable
data class TripDetailRoute(val tripId: String) : NavKey

@Serializable
data class SettlementRoute(
    val tripId: String,
    val startInPartialCheckout: Boolean = false,
    val preselectedParticipantIds: List<String> = emptyList()
) : NavKey
