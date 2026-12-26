package com.example.rentalapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class NavigationFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun dashboardTabsSettingsAndTenantPickerRestoreTheirParents() {
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithContentDescription("Tenant view").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Bills").performClick()
        rule.onNodeWithText("Payment Settings").performClick()
        rule.onNodeWithText("Bank Transfer Details").assertIsDisplayed()
        rule.activityRule.scenario.recreate()
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithContentDescription("Go back").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithContentDescription("Go back").performClick()
        rule.onNodeWithText("Payment Settings").assertIsDisplayed()
        rule.onNodeWithText("Dashboard").performClick()
        rule.onNodeWithContentDescription("Tenant view").performClick()
        rule.onNodeWithText("Choose an occupied room").assertIsDisplayed()
        rule.onNodeWithContentDescription("Go back").performClick()
        rule.onNodeWithContentDescription("Tenant view").assertIsDisplayed()
    }
}
