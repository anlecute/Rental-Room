package com.example.rentalapp.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.BorderLight
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.ErrorText
import com.example.rentalapp.ui.theme.InputBorder
import com.example.rentalapp.ui.theme.Primary
import com.example.rentalapp.ui.theme.RentalAppTheme
import com.example.rentalapp.ui.theme.SubCardBackground
import com.example.rentalapp.ui.theme.TextPlaceholder
import com.example.rentalapp.ui.theme.TextPrimary
import com.example.rentalapp.ui.theme.TextSecondary

/**
 * Text input with a label above the field, single-line by default.
 * States: default, focused, error, disabled, readOnly.
 *
 * @param minLines height of the empty field in lines. Above 1 it needs `singleLine = false`.
 */
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    errorMessage: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    trailingIcon: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    AppFieldContainer(label = label, errorMessage = errorMessage, modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth().heightIn(min = AppSizes.inputHeight),
            enabled = enabled,
            readOnly = readOnly,
            isError = errorMessage != null,
            singleLine = singleLine,
            minLines = minLines,
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            trailingIcon = trailingIcon,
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
            colors = appTextFieldColors()
        )
    }
}

/** Label above the field, error message below it. Shared with AppDropdown. */
@Composable
internal fun AppFieldContainer(
    label: String,
    errorMessage: String?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(AppSpacing.medium))
        content()
        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(AppSpacing.small))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.labelSmall,
                color = ErrorText
            )
        }
    }
}

/** Colors of a text field in every state, taken from the shared palette. */
@Composable
internal fun appTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = CardBackground,
    unfocusedContainerColor = CardBackground,
    disabledContainerColor = SubCardBackground,
    errorContainerColor = CardBackground,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    disabledTextColor = TextSecondary,
    errorTextColor = TextPrimary,
    cursorColor = Primary,
    focusedBorderColor = Primary,
    unfocusedBorderColor = InputBorder,
    disabledBorderColor = BorderLight,
    errorBorderColor = ErrorText
)

@Preview(showBackground = true)
@Composable
private fun AppTextFieldPreview() {
    var text by remember { mutableStateOf("") }
    RentalAppTheme {
        Column {
            AppTextField(
                value = text,
                onValueChange = { text = it },
                label = "Room number",
                placeholder = "e.g. A101"
            )
            Spacer(modifier = Modifier.height(AppSpacing.cardGap))
            AppTextField(
                value = "",
                onValueChange = {},
                label = "Monthly rent (VND)",
                errorMessage = "Monthly rent is required"
            )
        }
    }
}
