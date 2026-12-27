package com.example.rentalapp.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.rentalapp.ui.theme.RentalAppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ScreenStatesTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun loadingIndicatorIsAnnounced() {
        composeRule.setContent { RentalAppTheme { LoadingIndicator() } }

        composeRule.onNodeWithContentDescription("Loading").assertIsDisplayed()
    }

    @Test
    fun emptyStateShowsItsMessage() {
        composeRule.setContent { RentalAppTheme { EmptyState(message = "Nothing here") } }

        composeRule.onNodeWithText("Nothing here").assertIsDisplayed()
    }

    @Test
    fun errorStateShowsItsMessageAndRetries() {
        var retries = 0
        composeRule.setContent {
            RentalAppTheme { ErrorState(message = "It failed", onRetryClick = { retries++ }) }
        }

        composeRule.onNodeWithText("It failed").assertIsDisplayed()
        composeRule.onNodeWithText("Try Again").performClick()

        assertEquals(1, retries)
    }
}
