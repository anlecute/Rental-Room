package com.example.rentalapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.ErrorText
import com.example.rentalapp.ui.theme.Primary
import com.example.rentalapp.ui.theme.RentalAppTheme

/** Primary action: blue background, white text. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    fullWidth: Boolean = true
) {
    Button(
        onClick = onClick,
        modifier = modifier.then(
            if (fullWidth) Modifier.fillMaxWidth() else Modifier
        ).heightIn(min = AppSizes.buttonHeight),
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(AppSizes.buttonRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = Primary,
            contentColor = CardBackground,
            disabledContainerColor = Primary.copy(alpha = 0.38f),
            disabledContentColor = CardBackground.copy(alpha = 0.70f)
        ),
        contentPadding = PaddingValues(
            horizontal = AppSizes.buttonHorizontalPadding,
            vertical = AppSizes.buttonVerticalPadding
        )
    ) {
        AppButtonContent(text = text, isLoading = isLoading)
    }
}

/** Secondary action: white background, blue border and text. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    fullWidth: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.then(
            if (fullWidth) Modifier.fillMaxWidth() else Modifier
        ).heightIn(min = AppSizes.buttonHeight),
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(AppSizes.buttonRadius),
        border = BorderStroke(
            width = AppSizes.buttonBorder,
            color = if (enabled) Primary else Primary.copy(alpha = 0.38f)
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = CardBackground,
            contentColor = Primary,
            disabledContainerColor = CardBackground,
            disabledContentColor = Primary.copy(alpha = 0.38f)
        ),
        contentPadding = PaddingValues(
            horizontal = AppSizes.buttonHorizontalPadding,
            vertical = AppSizes.buttonVerticalPadding
        )
    ) {
        AppButtonContent(text = text, isLoading = isLoading)
    }
}

/** Destructive action: red background, white text. */
@Composable
fun DestructiveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    fullWidth: Boolean = true
) {
    Button(
        onClick = onClick,
        modifier = modifier.then(
            if (fullWidth) Modifier.fillMaxWidth() else Modifier
        ).heightIn(min = AppSizes.buttonHeight),
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(AppSizes.buttonRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = ErrorText,
            contentColor = CardBackground,
            disabledContainerColor = ErrorText.copy(alpha = 0.38f),
            disabledContentColor = CardBackground.copy(alpha = 0.70f)
        ),
        contentPadding = PaddingValues(
            horizontal = AppSizes.buttonHorizontalPadding,
            vertical = AppSizes.buttonVerticalPadding
        )
    ) {
        AppButtonContent(text = text, isLoading = isLoading)
    }
}

@Composable
private fun AppButtonContent(text: String, isLoading: Boolean) {
    if (isLoading) {
        CircularProgressIndicator(
            modifier = Modifier.size(AppSizes.buttonProgress),
            strokeWidth = AppSizes.buttonProgressStroke,
            color = LocalContentColor.current
        )
    } else {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Preview(showBackground = true)
@Composable
private fun PrimaryButtonPreview() {
    RentalAppTheme {
        PrimaryButton(text = "Save Room", onClick = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun ButtonStatesPreview() {
    RentalAppTheme {
        PrimaryButton(text = "Loading", onClick = {}, isLoading = true)
    }
}
