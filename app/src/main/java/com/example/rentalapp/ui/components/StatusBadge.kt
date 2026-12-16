package com.example.rentalapp.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.RentalAppTheme

/** Small colored pill that shows a status. */
@Composable
fun StatusBadge(text: String, tone: StatusTone, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = tone.background,
        contentColor = tone.content
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier
                .widthIn(min = AppSizes.badgeMinWidth)
                .padding(horizontal = AppSpacing.badgeHorizontal, vertical = AppSpacing.small)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun StatusBadgePreview() {
    RentalAppTheme {
        StatusBadge(text = "Pending", tone = StatusTone.WARNING)
    }
}
