package com.example.rentalapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.rentalapp.R
import com.example.rentalapp.ui.theme.AppSpacing

/** Temporary placeholder, to be replaced by each screen owner. */
@Composable
fun ScreenPlaceholder(title: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(AppSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
    ) {
        Text(text = title, style = MaterialTheme.typography.headlineSmall)
        Text(
            text = stringResource(R.string.screen_placeholder_message),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
