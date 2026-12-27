package com.example.rentalapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.example.rentalapp.R
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.Primary
import com.example.rentalapp.ui.theme.RentalAppTheme
import com.example.rentalapp.ui.theme.TextPrimary
import com.example.rentalapp.ui.theme.TextSecondary

/** Fills the available space while a screen's data loads. */
@Composable
fun LoadingIndicator(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.loading)
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            color = Primary,
            modifier = Modifier.semantics { contentDescription = description }
        )
    }
}

/** Fills the available space when a screen has nothing to show. */
@Composable
fun EmptyState(message: String, modifier: Modifier = Modifier) {
    CenteredMessage(modifier) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

/** Fills the available space when loading failed, and offers to try again. */
@Composable
fun ErrorState(message: String, onRetryClick: () -> Unit, modifier: Modifier = Modifier) {
    CenteredMessage(modifier) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        PrimaryButton(
            text = stringResource(R.string.try_again),
            onClick = onRetryClick,
            fullWidth = false
        )
    }
}

@Composable
private fun CenteredMessage(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(AppSpacing.large),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.screen, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        content()
    }
}

@Preview(showBackground = true)
@Composable
private fun LoadingIndicatorPreview() {
    RentalAppTheme { LoadingIndicator() }
}

@Preview(showBackground = true)
@Composable
private fun EmptyStatePreview() {
    RentalAppTheme { EmptyState(message = "No maintenance requests yet.") }
}

@Preview(showBackground = true)
@Composable
private fun ErrorStatePreview() {
    RentalAppTheme {
        ErrorState(message = "Could not load maintenance requests.", onRetryClick = {})
    }
}
