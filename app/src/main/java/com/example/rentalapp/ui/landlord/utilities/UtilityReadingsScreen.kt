package com.example.rentalapp.ui.landlord.utilities

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.example.rentalapp.R
import com.example.rentalapp.ui.components.AppTextField
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.PrimaryButton
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.Primary
import com.example.rentalapp.ui.theme.RentalAppTheme
import com.example.rentalapp.ui.theme.TextPrimary
import com.example.rentalapp.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale

@Composable
@ReadOnlyComposable
private fun formatVnd(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US)
    return stringResource(R.string.utility_vnd_format, formatter.format(amount))
}

// Predates the detekt limit. Its logic moves to a ViewModel with the target architecture.
@Suppress("CyclomaticComplexMethod")
@Composable
fun UtilityReadingsScreen(
    modifier: Modifier = Modifier,
    roomNumber: String = "203",
    billingMonth: String = "12/2026",
    previousElectricityReading: Long = 1245L,
    previousWaterReading: Long = 87L,
    electricityRate: Long = 3500L,
    waterRate: Long = 18000L,
    onBackClick: () -> Unit = {},
    onSaveReadingsClick: (
        currentElectricity: Long,
        currentWater: Long,
        totalUtilityCost: Long
    ) -> Unit = { _, _, _ -> }
) {
    var currentElectricityInput by rememberSaveable(roomNumber) {
        mutableStateOf("")
    }

    var currentWaterInput by rememberSaveable(roomNumber) {
        mutableStateOf("")
    }

    var electricityError by rememberSaveable(roomNumber) {
        mutableStateOf<String?>(null)
    }
    var waterError by rememberSaveable(roomNumber) {
        mutableStateOf<String?>(null)
    }

    val currentElectricity = currentElectricityInput.toLongOrNull()
    val currentWater = currentWaterInput.toLongOrNull()

    val electricityUsage = if (currentElectricity != null &&
        currentElectricity >= previousElectricityReading
    ) {
        currentElectricity - previousElectricityReading
    } else {
        0L
    }

    val waterUsage = if (currentWater != null && currentWater >= previousWaterReading) {
        currentWater - previousWaterReading
    } else {
        0L
    }

    val electricityCost = electricityUsage * electricityRate
    val waterCost = waterUsage * waterRate
    val totalUtilityCost = electricityCost + waterCost

    val cardShape = RoundedCornerShape(AppSizes.cardRadius)
    val formattedElectricityRate = formatVnd(electricityRate)
    val formattedWaterRate = formatVnd(waterRate)

    val missingElectricityMsg = stringResource(R.string.utility_readings_error_missing_electricity)
    val lowElectricityMsg = stringResource(
        R.string.utility_readings_error_low_electricity,
        previousElectricityReading
    )
    val missingWaterMsg = stringResource(R.string.utility_readings_error_missing_water)
    val lowWaterMsg = stringResource(
        R.string.utility_readings_error_low_water,
        previousWaterReading
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.utility_readings_room_title, roomNumber),
                onBackClick = onBackClick,
                actions = {
                    Text(
                        text = billingMonth,
                        color = CardBackground,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(end = AppSpacing.screen)
                    )
                }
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
            // Card 1: Electricity
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = cardShape,
                    colors = CardDefaults.cardColors(containerColor = CardBackground)
                ) {
                    Column(
                        modifier = Modifier.padding(AppSpacing.screen),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
                    ) {
                        Text(
                            text = stringResource(R.string.electricity),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.medium)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                AppTextField(
                                    value = previousElectricityReading.toString(),
                                    onValueChange = {},
                                    label = stringResource(R.string.utility_readings_previous),
                                    readOnly = true
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                AppTextField(
                                    value = currentElectricityInput,
                                    onValueChange = { input ->
                                        currentElectricityInput =
                                            input.filter { ch -> ch.isDigit() }
                                        electricityError = null
                                    },
                                    label = stringResource(R.string.utility_readings_new),
                                    placeholder = stringResource(R.string.utility_readings_enter),
                                    errorMessage = electricityError,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number
                                    )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.utility_electricity_usage_rate,
                                    electricityUsage.toString(),
                                    formattedElectricityRate
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = formatVnd(electricityCost),
                                style = MaterialTheme.typography.titleMedium,
                                color = Primary
                            )
                        }
                    }
                }
            }

            // Card 2: Water
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = cardShape,
                    colors = CardDefaults.cardColors(containerColor = CardBackground)
                ) {
                    Column(
                        modifier = Modifier.padding(AppSpacing.screen),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
                    ) {
                        Text(
                            text = stringResource(R.string.water),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.medium)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                AppTextField(
                                    value = previousWaterReading.toString(),
                                    onValueChange = {},
                                    label = stringResource(R.string.utility_readings_previous),
                                    readOnly = true
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                AppTextField(
                                    value = currentWaterInput,
                                    onValueChange = { input ->
                                        currentWaterInput = input.filter { ch -> ch.isDigit() }
                                        waterError = null
                                    },
                                    label = stringResource(R.string.utility_readings_new),
                                    placeholder = stringResource(R.string.utility_readings_enter),
                                    errorMessage = waterError,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number
                                    )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.utility_water_usage_rate,
                                    waterUsage.toString(),
                                    formattedWaterRate
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = formatVnd(waterCost),
                                style = MaterialTheme.typography.titleMedium,
                                color = Primary
                            )
                        }
                    }
                }
            }

            // Card 3: Total Utility Cost
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = cardShape,
                    colors = CardDefaults.cardColors(containerColor = CardBackground)
                ) {
                    Column(
                        modifier = Modifier.padding(AppSpacing.screen),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
                    ) {
                        Text(
                            text = stringResource(R.string.utility_summary_section),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )

                        SummaryLine(
                            label = stringResource(
                                R.string.utility_summary_electricity,
                                electricityUsage
                            ),
                            value = formatVnd(electricityCost)
                        )
                        SummaryLine(
                            label = stringResource(R.string.utility_summary_water, waterUsage),
                            value = formatVnd(waterCost)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.utility_summary_total),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = formatVnd(totalUtilityCost),
                                style = MaterialTheme.typography.titleMedium,
                                color = Primary
                            )
                        }
                    }
                }
            }

            // Save Readings Button
            item {
                PrimaryButton(
                    text = stringResource(R.string.utility_save_readings),
                    onClick = {
                        electricityError = when {
                            currentElectricity == null -> missingElectricityMsg
                            currentElectricity < previousElectricityReading -> lowElectricityMsg
                            else -> null
                        }

                        waterError = when {
                            currentWater == null -> missingWaterMsg
                            currentWater < previousWaterReading -> lowWaterMsg
                            else -> null
                        }

                        val valid = electricityError == null && waterError == null
                        if (valid && currentElectricity != null && currentWater != null) {
                            onSaveReadingsClick(currentElectricity, currentWater, totalUtilityCost)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun UtilityReadingsScreenPreview() {
    RentalAppTheme {
        UtilityReadingsScreen()
    }
}
