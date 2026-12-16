package com.example.rentalapp.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.height
import com.example.rentalapp.ui.theme.RentalAppTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AppTextFieldTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun minLinesMakesTheFieldTaller() {
        composeRule.setContent {
            RentalAppTheme {
                Column {
                    AppTextField(value = "One line", onValueChange = {}, label = "Short")
                    AppTextField(
                        value = "Three lines",
                        onValueChange = {},
                        label = "Tall",
                        singleLine = false,
                        minLines = 3
                    )
                }
            }
        }

        val short = composeRule.onNodeWithText("One line").getUnclippedBoundsInRoot().height
        val tall = composeRule.onNodeWithText("Three lines").getUnclippedBoundsInRoot().height
        assertTrue("$tall is taller than $short", tall > short)
    }
}
