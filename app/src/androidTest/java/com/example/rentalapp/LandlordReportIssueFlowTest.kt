package com.example.rentalapp

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test

/** Reports an issue from the Maintenance list, in the real app with its sample data. */
class LandlordReportIssueFlowTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun aSavedReportShowsInTheListAsPending() {
        openReportIssue()
        choose("Select a room", "P.101")
        choose("Select an item", "Other")
        type("e.g. Window latch", "Balcony door")
        choose("Select", "Lost")
        type("Describe the problem", "The handle is gone")
        composeRule.onNodeWithText("Save Report").performSemanticsAction(SemanticsActions.OnClick)

        composeRule.onNodeWithText("Balcony door").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("P.101").assertExists()
        composeRule.onNodeWithText("Pending").assertExists()
    }

    @Test
    fun inputSurvivesRecreationButNotDiscard() {
        openReportIssue()
        type("Describe the problem", "Makes a loud noise")

        composeRule.activityRule.scenario.recreate()
        composeRule.onNodeWithText("Makes a loud noise").assertExists()

        composeRule.onNodeWithContentDescription("Go back").performClick()
        composeRule.onNodeWithText("Discard").performClick()
        composeRule.onNodeWithText("Report Issue").performClick()
        composeRule.onNodeWithText("Describe the problem").assertExists()
        composeRule.onNodeWithText("Makes a loud noise").assertDoesNotExist()
    }

    private fun openReportIssue() {
        composeRule.onNodeWithText("Maintenance").performClick()
        composeRule.onNodeWithText("Report Issue").performClick()
    }

    private fun choose(placeholder: String, option: String) {
        composeRule.onNodeWithText(placeholder).performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(option).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(option).performClick()
    }

    private fun type(placeholder: String, text: String) {
        composeRule.onNodeWithText(placeholder).performScrollTo().performTextInput(text)
    }
}
