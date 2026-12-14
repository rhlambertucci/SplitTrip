package com.rhlambertucci.splittrip

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class SplitTripSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun dashboardRendersSplitTripAndOpensNewTripSheet() {
        composeRule.onNodeWithText("SplitTrip").assertIsDisplayed()
        composeRule.onNodeWithText("Nova viagem").performClick()
        composeRule.onNodeWithText("Criar viagem").assertIsDisplayed()
    }
}
