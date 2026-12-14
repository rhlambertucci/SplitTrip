package com.rhlambertucci.splittrip.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.rhlambertucci.splittrip.data.FileTripRepository
import com.rhlambertucci.splittrip.ui.screens.DashboardScreen
import com.rhlambertucci.splittrip.ui.screens.SettlementScreen
import com.rhlambertucci.splittrip.ui.screens.TripDetailScreen
import com.rhlambertucci.splittrip.ui.viewmodel.TripViewModel

@Composable
fun SplitTripNavigation(
    seedSampleTrip: Boolean = false,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember { FileTripRepository(context.filesDir) }
    val viewModel: TripViewModel = viewModel { TripViewModel(repository) }

    LaunchedEffect(seedSampleTrip) {
        if (seedSampleTrip) {
            viewModel.seedSampleReveillonTrip()
        }
    }

    val backStack = rememberNavBackStack(DashboardRoute)

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        modifier = modifier.fillMaxSize(),
        entryProvider = entryProvider {
            entry<DashboardRoute> {
                DashboardScreen(
                    viewModel = viewModel,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    onTripClick = { tripId ->
                        viewModel.selectTrip(tripId)
                        backStack.add(TripDetailRoute(tripId))
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            entry<TripDetailRoute> { key ->
                LaunchedEffect(key.tripId) {
                    viewModel.selectTrip(key.tripId)
                }
                TripDetailScreen(
                    viewModel = viewModel,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    onBack = { backStack.removeLastOrNull() },
                    onNavigateToSettlement = { startPartial, preselectedIds ->
                        backStack.add(
                            SettlementRoute(
                                tripId = key.tripId,
                                startInPartialCheckout = startPartial,
                                preselectedParticipantIds = preselectedIds.orEmpty()
                            )
                        )
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            entry<SettlementRoute> { key ->
                LaunchedEffect(key.tripId) {
                    viewModel.selectTrip(key.tripId)
                }
                SettlementScreen(
                    viewModel = viewModel,
                    initialMode = if (key.startInPartialCheckout) 1 else 0,
                    preselectedParticipantIds = key.preselectedParticipantIds,
                    onBack = { backStack.removeLastOrNull() },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    )
}
