package com.example.rentalapp.ui.tenant

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.rentalapp.R
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.EmptyState
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.TextPrimary
import com.example.rentalapp.ui.theme.TextSecondary

@Composable
fun TenantDemoRoomPicker(
    rooms: List<TenantDemoRoomUi>,
    onRoomSelect: (String) -> Unit,
    onBackToLandlord: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.tenant_demo_choose_room),
                onBackClick = onBackToLandlord
            )
        }
    ) { padding ->
        if (rooms.isEmpty()) {
            EmptyState(
                message = stringResource(R.string.tenant_demo_no_occupied_rooms),
                modifier = Modifier.padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(AppSpacing.screen),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
            ) {
                item {
                    Text(
                        stringResource(R.string.tenant_demo_disclaimer),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                items(rooms, key = TenantDemoRoomUi::roomId) { room ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable {
                            onRoomSelect(room.roomId)
                        },
                        colors = CardDefaults.cardColors(containerColor = CardBackground)
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(AppSpacing.screen),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
                        ) {
                            Text(
                                stringResource(R.string.tenant_demo_room_label, room.roomNumber),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(room.tenantName, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TenantDemoNoActiveRental(
    onChooseAnotherRoom: () -> Unit,
    onBackToLandlord: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.tenant_demo_title),
                onBackClick = onBackToLandlord,
                actions = {
                    androidx.compose.material3.TextButton(onClick = onChooseAnotherRoom) {
                        Text(
                            stringResource(R.string.tenant_demo_choose_room),
                            color = CardBackground
                        )
                    }
                }
            )
        }
    ) { padding ->
        EmptyState(
            message = stringResource(R.string.tenant_demo_rental_ended),
            modifier = Modifier.padding(padding)
        )
    }
}
