package com.beyond.companion

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class BeyondNavigationUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun guestOnboardingAndPrimaryNavigationJourney() {
        // Complete guest onboarding if shown on fresh install
        runCatching {
            composeRule.onNodeWithText("Continue as Guest (Local Offline Mode)").performClick()
        }

        composeRule.onNodeWithText("Explore").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Watch Path").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Statistics").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("My Library").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Home").assertIsDisplayed().performClick()
    }
}
