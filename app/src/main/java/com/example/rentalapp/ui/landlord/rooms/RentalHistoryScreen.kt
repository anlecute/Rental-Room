package com.example.rentalapp.ui.landlord.rooms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.rentalapp.R
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.formatVnd
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.TextSecondary

@Composable
fun RentalHistoryScreen(
    room: RoomUiModel,
    history: List<RentalHistory>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(modifier = modifier, containerColor = AppBackground, topBar = {
        AppTopBar(
            stringResource(R.string.rental_history_room_title, room.number),
            onBackClick = onBack
        )
    }) { padding ->
        if (history.isEmpty()) {
            Text(
                stringResource(R.string.rental_history_empty),
                color = TextSecondary,
                modifier = Modifier.padding(padding).padding(AppSpacing.screen)
            )
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(AppSpacing.screen),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.compact)
            ) {
                items(history.reversed()) { rental ->
                    Column(
                        Modifier.fillMaxWidth().background(
                            CardBackground,
                            RoundedCornerShape(AppSizes.compactCardRadius)
                        ).padding(AppSpacing.screen),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
                    ) {
                        Text(rental.tenant, style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(
                                R.string.rental_history_check_in,
                                rental.checkInDate ?: stringResource(R.string.not_available)
                            )
                        )
                        Text(stringResource(R.string.rental_history_check_out, rental.checkOutDate))
                        Text(
                            stringResource(
                                R.string.rental_history_deposit,
                                rental.deposit?.let(::formatVnd)
                                    ?: stringResource(R.string.not_available)
                            )
                        )
                    }
                }
            }
        }
    }
}
