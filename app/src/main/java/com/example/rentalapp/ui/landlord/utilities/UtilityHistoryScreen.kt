package com.example.rentalapp.ui.landlord.utilities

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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.rentalapp.R
import com.example.rentalapp.data.model.MeterChange
import com.example.rentalapp.data.model.Meters
import com.example.rentalapp.data.model.Utility
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.moduleRoomTitle
import com.example.rentalapp.ui.components.EmptyState
import com.example.rentalapp.ui.components.LandlordBottomBar
import com.example.rentalapp.ui.components.LandlordTab
import com.example.rentalapp.ui.components.formatVnd
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.TextSecondary

data class UtilityLeaseHistoryUi(
    val rentalId: String,
    val tenant: String,
    val checkIn: String,
    val checkOut: String,
    val readings: List<UtilityReadingHistoryUi>
)

data class UtilityReadingHistoryUi(
    val period: String,
    val date: String,
    val meters: Meters,
    val electricityUsage: Long?,
    val waterUsage: Long?,
    val rates: Meters,
    val electricityCost: Long?,
    val waterCost: Long?,
    val changes: List<MeterChange> = emptyList(),
    val editablePeriod: String? = null
)

@Composable
fun UtilityHistoryScreen(
    roomNumber: String,
    rentals: List<UtilityLeaseHistoryUi>,
    onBackClick: () -> Unit,
    onTabSelected: (LandlordTab) -> Unit,
    onEdit: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            AppTopBar(
                title = moduleRoomTitle(stringResource(R.string.nav_utilities), roomNumber),
                onBackClick = onBackClick
            )
        },
        bottomBar = { LandlordBottomBar(LandlordTab.UTILITIES, onTabSelected) }
    ) { padding ->
        if (rentals.isEmpty()) {
            EmptyState(
                message = stringResource(R.string.utility_history_empty),
                modifier = Modifier.padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(AppSpacing.screen),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
            ) {
                items(rentals, key = UtilityLeaseHistoryUi::rentalId) { rental ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CardBackground)
                    ) {
                        Column(
                            modifier = Modifier.padding(AppSpacing.screen),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
                        ) {
                            Text(
                                stringResource(
                                    R.string.utility_history_tenant,
                                    rental.tenant
                                ),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                stringResource(
                                    R.string.utility_history_lease_dates,
                                    rental.checkIn,
                                    rental.checkOut
                                ),
                                color = TextSecondary
                            )
                            if (rental.readings.isEmpty()) {
                                Text(
                                    stringResource(R.string.utility_history_no_readings),
                                    color = TextSecondary
                                )
                            } else {
                                rental.readings.forEach { reading ->
                                    Text(
                                        stringResource(
                                            R.string.utility_history_reading,
                                            reading.period,
                                            reading.date,
                                            reading.meters.electricity,
                                            reading.meters.water
                                        ),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    reading.changes.forEach { change ->
                                        val label = if (change.utility ==
                                            Utility.ELECTRICITY
                                        ) {
                                            R.string.electricity
                                        } else {
                                            R.string.water
                                        }
                                        Text(
                                            stringResource(
                                                R.string.meter_change_line,
                                                stringResource(label),
                                                change.oldFinal,
                                                change.newInitial
                                            )
                                        )
                                    }
                                    if (reading.editablePeriod != null) {
                                        TextButton(onClick = {
                                            onEdit(rental.rentalId, reading.editablePeriod)
                                        }) {
                                            Text(stringResource(R.string.ledger_edit_reading))
                                        }
                                    } else {
                                        Text(
                                            stringResource(R.string.reading_locked),
                                            color = TextSecondary
                                        )
                                    }
                                    val complete = reading.electricityUsage != null &&
                                        reading.waterUsage != null
                                    if (complete && reading.electricityCost != null &&
                                        reading.waterCost != null
                                    ) {
                                        Text(
                                            stringResource(
                                                R.string.utility_history_usage_cost,
                                                reading.electricityUsage,
                                                reading.waterUsage,
                                                formatVnd(reading.electricityCost),
                                                formatVnd(reading.waterCost)
                                            ),
                                            color = TextSecondary
                                        )
                                        Text(
                                            stringResource(
                                                R.string.utility_history_rates,
                                                formatVnd(reading.rates.electricity),
                                                formatVnd(reading.rates.water)
                                            ),
                                            color = TextSecondary
                                        )
                                    } else {
                                        Text(
                                            stringResource(R.string.utility_history_incomplete),
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
