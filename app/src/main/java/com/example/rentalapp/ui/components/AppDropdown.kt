package com.example.rentalapp.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.tooling.preview.Preview
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.RentalAppTheme
import com.example.rentalapp.ui.theme.TextPlaceholder
import com.example.rentalapp.ui.theme.TextSecondary

/**
 * Read-only field that opens a menu with the given options.
 * States: closed, open, error, disabled.
 */
@Composable
fun <T> AppDropdown(
    label: String,
    options: List<T>,
    selectedOption: T?,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    optionLabel: (T) -> String = { it.toString() },
    placeholder: String? = null,
    errorMessage: String? = null,
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current

    AppFieldContainer(label = label, errorMessage = errorMessage, modifier = modifier) {
        Box {
            OutlinedTextField(
                value = selectedOption?.let(optionLabel).orEmpty(),
                onValueChange = {},
                modifier = Modifier.fillMaxWidth().heightIn(min = AppSizes.inputHeight),
                readOnly = true,
                enabled = enabled,
                isError = errorMessage != null,
                singleLine = true,
                shape = RoundedCornerShape(AppSizes.inputRadius),
                textStyle = MaterialTheme.typography.bodyMedium,
                placeholder = if (placeholder != null) {
                    {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPlaceholder
                        )
                    }
                } else {
                    null
                },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(AppSizes.chevron)
                    )
                },
                colors = appTextFieldColors()
            )
            // The read-only field does not open the menu by itself.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable(enabled = enabled) {
                        keyboardController?.hide()
                        expanded = true
                    }
            )
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = optionLabel(option),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        onClick = {
                            onOptionSelected(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AppDropdownPreview() {
    var selected by remember { mutableStateOf("Good") }
    RentalAppTheme {
        AppDropdown(
            label = "Condition",
            options = listOf("Good", "Damaged", "Lost"),
            selectedOption = selected,
            onOptionSelected = { selected = it },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
