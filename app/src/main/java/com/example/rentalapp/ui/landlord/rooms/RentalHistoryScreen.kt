package com.example.rentalapp.ui.landlord.rooms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.TextSecondary

@Composable
fun RentalHistoryScreen(room: RoomUiModel, history: List<RentalHistory>, onBack: () -> Unit) {
    Scaffold(containerColor = AppBackground, topBar = {
        AppTopBar("Rental History · ${room.number}", onBackClick = onBack)
    }) { padding ->
        if (history.isEmpty()) {
            Text(
                "No previous rentals.",
                color = TextSecondary,
                modifier = Modifier.padding(padding).padding(16.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(history.reversed()) { rental ->
                    Column(
                        Modifier.fillMaxWidth().background(
                            CardBackground,
                            RoundedCornerShape(16.dp)
                        ).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(rental.tenant, style = MaterialTheme.typography.titleMedium)
                        Text("Check-in: ${rental.checkInDate ?: "Not available"}")
                        Text("Check-out: ${rental.checkOutDate}")
                        Text(
                            "Security deposit: ${rental.deposit?.let(
                                ::formatVnd
                            ) ?: "Not available"}"
                        )
                    }
                }
            }
        }
    }
}
