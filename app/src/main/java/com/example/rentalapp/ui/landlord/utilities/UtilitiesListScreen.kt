package com.example.rentalapp.ui.landlord.utilities

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.rentalapp.R
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.LandlordBottomBar
import com.example.rentalapp.ui.components.LandlordTab
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.Primary
import com.example.rentalapp.ui.theme.RentalAppTheme
import com.example.rentalapp.ui.theme.SuccessBackground
import com.example.rentalapp.ui.theme.SuccessText
import com.example.rentalapp.ui.theme.TextPrimary
import com.example.rentalapp.ui.theme.TextSecondary
import com.example.rentalapp.ui.theme.WarningBackground
import com.example.rentalapp.ui.theme.WarningText

@Composable
fun UtilitiesListScreen(
    modifier: Modifier = Modifier,
    billingMonth: String = "12/2026",
    recordedCount: Int = 1,
    totalCount: Int = 3,
    rooms: List<RoomUtilityRowUi> = sampleRooms(),
    onRoomClick: (roomId: String) -> Unit = {},
    onTabSelected: (LandlordTab) -> Unit = {},
    onRatesClick: () -> Unit = {}
) {
    val cardShape = RoundedCornerShape(AppSizes.cardRadius)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.utilities_list_title),
                actions = {
                    TextButton(onClick = onRatesClick) {
                        Text(stringResource(R.string.utility_rates_open))
                    }
                }
            )
        },
        bottomBar = {
            LandlordBottomBar(
                selectedTab = LandlordTab.UTILITIES,
                onTabSelected = onTabSelected
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(AppSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = cardShape,
                    colors = CardDefaults.cardColors(containerColor = CardBackground)
                ) {
                    Column(modifier = Modifier.padding(AppSpacing.screen)) {
                        Text(
                            text = stringResource(R.string.utilities_month, billingMonth),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(AppSpacing.small))
                        Text(
                            text = pluralStringResource(
                                R.plurals.utilities_recorded_count,
                                totalCount,
                                recordedCount,
                                totalCount
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = Primary
                        )
                    }
                }
            }

            items(rooms, key = { it.roomId }) { room ->
                val badgeBg = when {
                    !room.isOccupied -> WarningBackground
                    room.isRecorded -> SuccessBackground
                    else -> WarningBackground
                }
                val badgeTextColor = when {
                    !room.isOccupied -> WarningText
                    room.isRecorded -> SuccessText
                    else -> WarningText
                }
                val badgeText = when {
                    !room.isOccupied -> stringResource(R.string.utilities_status_vacant)
                    room.isRecorded -> stringResource(R.string.utilities_status_recorded)
                    else -> stringResource(R.string.utilities_status_pending)
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (room.isOccupied) {
                                Modifier.clickable {
                                    onRoomClick(room.roomId)
                                }
                            } else {
                                Modifier
                            }
                        ),
                    shape = cardShape,
                    colors = CardDefaults.cardColors(containerColor = CardBackground)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppSpacing.screen),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(
                                    R.string.utilities_room_label,
                                    room.roomNumber
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(AppSpacing.small))
                            Text(
                                text = room.summaryText,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }

                        Spacer(modifier = Modifier.width(AppSpacing.medium))

                        Box(
                            modifier = Modifier
                                .background(badgeBg, RoundedCornerShape(AppSizes.inputRadius))
                                .padding(
                                    horizontal = AppSpacing.badgeHorizontal,
                                    vertical = AppSpacing.small
                                )
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeTextColor
                            )
                        }

                        Spacer(modifier = Modifier.width(AppSpacing.small))

                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(AppSizes.chevron)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun sampleRooms(): List<RoomUtilityRowUi> = listOf(
    RoomUtilityRowUi(
        roomId = "101",
        roomNumber = "101",
        isRecorded = true,
        summaryText = stringResource(R.string.utilities_sample_recorded_summary)
    ),
    RoomUtilityRowUi(
        roomId = "102",
        roomNumber = "102",
        isRecorded = false,
        summaryText = stringResource(R.string.utilities_sample_not_recorded)
    ),
    RoomUtilityRowUi(
        roomId = "201",
        roomNumber = "201",
        isRecorded = false,
        summaryText = stringResource(R.string.utilities_sample_not_recorded)
    )
)

@Preview(showBackground = true)
@Composable
private fun UtilitiesListScreenPreview() {
    RentalAppTheme {
        UtilitiesListScreen()
    }
}
