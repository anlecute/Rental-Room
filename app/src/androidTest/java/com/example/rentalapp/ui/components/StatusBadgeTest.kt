package com.example.rentalapp.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.rentalapp.ui.theme.RentalAppTheme
import org.junit.Rule
import org.junit.Test

class StatusBadgeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsItsText() {
        composeRule.setContent {
            RentalAppTheme { StatusBadge(text = "Pending", tone = StatusTone.WARNING) }
        }

        composeRule.onNodeWithText("Pending").assertIsDisplayed()
    }
}
