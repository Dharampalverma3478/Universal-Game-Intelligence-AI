package com.ugi.gameintelligence

import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class MainActivityUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainScreenExposesCoreActionsAndHistoricalDisclaimer() {
        composeRule.onNodeWithText("Universal Game Intelligence AI").assertExists()
        composeRule.onNodeWithText("Save observation").assertExists()
        composeRule.onNodeWithText("Capture screen once & read text").assertExists()
        composeRule.onNodeWithText(
            "These statistics describe past recorded results only. They do not predict or guarantee the next game outcome."
        ).assertExists()
        composeRule.onNodeWithText("Export CSV").assertExists()
        composeRule.onNodeWithText("Restore CSV").assertExists()
    }
}
