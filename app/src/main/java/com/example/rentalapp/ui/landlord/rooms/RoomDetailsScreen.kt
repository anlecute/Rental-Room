package com.example.rentalapp.ui.landlord.rooms

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.rentalapp.R
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.DestructiveButton
import com.example.rentalapp.ui.components.LandlordBottomBar
import com.example.rentalapp.ui.components.LandlordTab
import com.example.rentalapp.ui.components.PrimaryButton
import com.example.rentalapp.ui.components.SecondaryButton
import com.example.rentalapp.ui.components.formatVnd
import com.example.rentalapp.ui.components.moduleRoomTitle
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.TextSecondary

// Predates the detekt limit. Its logic moves to a ViewModel with the target architecture.
@Suppress("CyclomaticComplexMethod")
@Composable
fun RoomDetailsScreen(
    modifier: Modifier = Modifier,
    room: RoomUiModel = RoomUiModel("", 0, 0),
    onBack: () -> Unit = {},
    onCheckIn: () -> Unit = {},
    onCheckOut: () -> Unit = {},
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
    tenantAccountUsername: String? = null,
    onManageTenantAccount: () -> Unit = {},
    onHistory: () -> Unit = {},
    hasHistory: Boolean = false,
    onSectionClick: (RoomSection) -> Unit = {},
    onTabSelected: (LandlordTab) -> Unit = {}
) {
    var confirmDelete by rememberSaveable(room.id) { mutableStateOf(false) }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            AppTopBar(
                moduleRoomTitle(stringResource(R.string.nav_rooms), room.number),
                onBackClick = onBack,
                actions = {
                    Text(
                        if (room.occupied) {
                            stringResource(
                                R.string.room_status_occupied
                            )
                        } else {
                            stringResource(R.string.room_status_vacant)
                        },
                        modifier = Modifier.padding(end = AppSpacing.screen)
                    )
                }
            )
        },
        bottomBar = { LandlordBottomBar(LandlordTab.ROOMS, onTabSelected) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(
                padding
            ).verticalScroll(rememberScrollState()).padding(AppSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
        ) {
            Column(
                Modifier.fillMaxWidth().background(
                    CardBackground,
                    RoundedCornerShape(AppSizes.cardRadius)
                ).padding(AppSpacing.screen),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.rowVertical)
            ) {
                DetailRow(
                    stringResource(R.string.tenant),
                    room.tenant ?: stringResource(R.string.room_status_vacant)
                )
                DetailRow(stringResource(R.string.room_rent), formatVnd(room.monthlyRent))
                room.area?.let {
                    DetailRow(
                        stringResource(R.string.room_area),
                        stringResource(R.string.room_area_value, it.toString())
                    )
                }
                if (room.description.isNotBlank()) {
                    DetailRow(
                        stringResource(R.string.room_amenities),
                        room.description
                    )
                }
                if (room.occupied) {
                    DetailRow(
                        stringResource(R.string.check_in_date),
                        room.checkInDate ?: stringResource(R.string.not_available)
                    )
                    DetailRow(
                        stringResource(R.string.deposit),
                        room.deposit?.let(::formatVnd) ?: stringResource(R.string.not_available)
                    )
                    DetailRow(
                        stringResource(R.string.payment_status),
                        room.paymentStatus ?: stringResource(R.string.not_available)
                    )
                    DetailRow(
                        stringResource(R.string.tenant_account_section),
                        tenantAccountUsername ?: stringResource(R.string.tenant_account_missing)
                    )
                }
            }
            Column(
                Modifier.fillMaxWidth().background(
                    CardBackground,
                    RoundedCornerShape(AppSizes.cardRadius)
                ).padding(AppSpacing.screen)
            ) {
                Text(
                    stringResource(R.string.room_management),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = AppSpacing.medium)
                )
                RoomSection.entries.forEach { section ->
                    val label = stringResource(section.labelRes)
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            onSectionClick(section)
                        }.padding(vertical = AppSpacing.rowVertical),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label)
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = stringResource(R.string.room_open_section, label),
                            tint = TextSecondary
                        )
                    }
                }
            }
            if (room.occupied) {
                SecondaryButton(
                    stringResource(R.string.tenant_account_manage),
                    onClick = onManageTenantAccount
                )
                SecondaryButton(stringResource(R.string.check_out), onClick = onCheckOut)
            } else {
                PrimaryButton(stringResource(R.string.check_in), onClick = onCheckIn)
            }
            SecondaryButton(stringResource(R.string.edit_room_title), onClick = onEdit)
            SecondaryButton(stringResource(R.string.rental_history), onClick = onHistory)
            DestructiveButton(
                stringResource(R.string.room_delete),
                onClick = { confirmDelete = true },
                enabled =
                    !room.occupied && !hasHistory
            )
            if (room.occupied) {
                Text(stringResource(R.string.room_delete_occupied), color = TextSecondary)
            } else if (hasHistory) {
                Text(stringResource(R.string.room_delete_has_history), color = TextSecondary)
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.room_delete_title)) },
            text = { Text(stringResource(R.string.room_delete_message, room.number)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    confirmDelete = false
                }) { Text(stringResource(R.string.cancel)) }
            }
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
