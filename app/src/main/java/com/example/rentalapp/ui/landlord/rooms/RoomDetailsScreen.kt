package com.example.rentalapp.ui.landlord.rooms

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.rentalapp.ui.components.*
import com.example.rentalapp.ui.theme.*

@Composable
fun RoomDetailsScreen(
    room: RoomUiModel = RoomUiModel("", 0, 0),
    onBack: () -> Unit = {},
    onCheckIn: () -> Unit = {},
    onCheckOut: () -> Unit = {},
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
    onHistory: () -> Unit = {},
    hasHistory: Boolean = false,
    onSectionClick: (String) -> Unit = {},
    onTabSelected: (LandlordTab) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var confirmDelete by rememberSaveable(room.id) { mutableStateOf(false) }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            AppTopBar("${room.number}, Floor ${room.floor}", onBackClick = onBack, actions = {
                Text(
                    if (room.occupied) "Occupied" else "Vacant",
                    modifier = Modifier.padding(end = 16.dp)
                )
            })
        },
        bottomBar = { LandlordBottomBar(LandlordTab.ROOMS, onTabSelected) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(
                padding
            ).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                Modifier.fillMaxWidth().background(
                    CardBackground,
                    RoundedCornerShape(20.dp)
                ).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DetailRow("Tenant", room.tenant ?: "Vacant")
                DetailRow("Monthly rent", formatVnd(room.monthlyRent))
                room.area?.let { DetailRow("Area", "$it m²") }
                if (room.description.isNotBlank()) DetailRow("Amenities", room.description)
                if (room.occupied) {
                    DetailRow("Check-in date", room.checkInDate ?: "Not available")
                    DetailRow("Security deposit", room.deposit?.let(::formatVnd) ?: "Not available")
                    DetailRow("Payment status", room.paymentStatus ?: "Not available")
                }
            }
            Column(
                Modifier.fillMaxWidth().background(
                    CardBackground,
                    RoundedCornerShape(20.dp)
                ).padding(16.dp)
            ) {
                Text(
                    "Room Management",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                listOf("Inventory", "Utilities", "Bills", "Maintenance").forEach { section ->
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            onSectionClick(section)
                        }.padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(section)
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = "Open $section",
                            tint = TextSecondary
                        )
                    }
                }
            }
            if (room.occupied) {
                SecondaryButton("Check Out", onClick = onCheckOut)
            } else {
                PrimaryButton("Check In", onClick = onCheckIn)
            }
            SecondaryButton("Edit Room", onClick = onEdit)
            SecondaryButton("Rental History", onClick = onHistory)
            DestructiveButton(
                "Delete Room",
                onClick = { confirmDelete = true },
                enabled =
                    !room.occupied && !hasHistory
            )
            if (room.occupied) {
                Text("Occupied rooms cannot be deleted.", color = TextSecondary)
            } else if (hasHistory) {
                Text("Rooms with rental history cannot be deleted.", color = TextSecondary)
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete room?") },
            text = { Text("Delete ${room.number}? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = TextSecondary, modifier = Modifier.weight(1f))
        Text(value, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
    }
}
