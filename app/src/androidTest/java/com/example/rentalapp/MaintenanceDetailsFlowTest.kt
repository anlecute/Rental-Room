package com.example.rentalapp

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test

/** Opens Maintenance Details from the list, in the real app with its sample data. */
class MaintenanceDetailsFlowTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun editsSurviveRecreationButNotDiscard() {
        composeRule.onNodeWithText("Maintenance").performClick()
        composeRule.onNodeWithText("Rice cooker").performClick()
        costField().performScrollTo().performTextInput("12345")

        composeRule.activityRule.scenario.recreate()
        composeRule.onNodeWithText("12345").assertExists()

        composeRule.onNodeWithContentDescription("Go back").performClick()
        composeRule.onNodeWithText("Discard").performClick()
        composeRule.onNodeWithText("Total Repair Cost").assertIsDisplayed()

        composeRule.onNodeWithText("Rice cooker").performClick()
        costField().assertExists()
        composeRule.onNodeWithText("12345").assertDoesNotExist()
    }

    @Test
    fun anUpdateShowsInTheListAndTheRequestCanBeOpenedAgain() {
        composeRule.onNodeWithText("Maintenance").performClick()
        composeRule.onNodeWithText("Ceiling fan").performClick()
        costField().performScrollTo().performTextInput("45000")
        clickUpdateRequest()

        composeRule.onNodeWithText("45,000 VND", substring = true).assertIsDisplayed()

        composeRule.onNodeWithText("Ceiling fan").performClick()
        composeRule.onNodeWithText("45000").assertExists()
    }

    /** Doesn't tap a position, because the opening keyboard still moves the button. */
    private fun clickUpdateRequest() {
        composeRule.onNodeWithText(
            "Update Request"
        ).performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun costField() = composeRule.onNode(hasSetTextAction() and hasText("Not specified"))
}
