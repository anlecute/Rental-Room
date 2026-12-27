package com.example.rentalapp.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.rentalapp.ui.theme.RentalAppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DiscardChangesTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var leaves = 0

    @Test
    fun withoutChangesItLeavesAtOnce() {
        show(isDirty = false)

        composeRule.onNodeWithText("Back").performClick()

        assertEquals(1, leaves)
        composeRule.onNodeWithText("Discard changes?").assertDoesNotExist()
    }

    @Test
    fun keepEditingStaysOnTheForm() {
        show(isDirty = true)

        composeRule.onNodeWithText("Back").performClick()
        composeRule.onNodeWithText("Discard changes?").assertIsDisplayed()
        composeRule.onNodeWithText("Keep Editing").performClick()

        composeRule.onNodeWithText("Discard changes?").assertDoesNotExist()
        assertEquals(0, leaves)
    }

    @Test
    fun discardLeaves() {
        show(isDirty = true)

        composeRule.onNodeWithText("Back").performClick()
        composeRule.onNodeWithText("Discard").performClick()

        assertEquals(1, leaves)
    }

    @Test
    fun systemBackAlsoAsks() {
        show(isDirty = true)

        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }

        composeRule.onNodeWithText("Discard changes?").assertIsDisplayed()
        assertEquals(0, leaves)
    }

    @Test
    fun whileSavingItStays() {
        show(isDirty = true, isSaving = true)

        composeRule.onNodeWithText("Back").performClick()

        composeRule.onNodeWithText("Discard changes?").assertDoesNotExist()
        assertEquals(0, leaves)
    }

    private fun show(isDirty: Boolean, isSaving: Boolean = false) {
        composeRule.setContent {
            RentalAppTheme {
                val requestBack =
                    rememberFormBack(isDirty = isDirty, onBack = { leaves++ }, isSaving = isSaving)
                TextButton(onClick = requestBack) { Text("Back") }
            }
        }
    }
}
