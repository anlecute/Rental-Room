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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.example.rentalapp.R
import com.example.rentalapp.data.model.MeterChange
import com.example.rentalapp.data.model.Meters
import com.example.rentalapp.data.model.Utility
import com.example.rentalapp.data.model.chargeAt
import com.example.rentalapp.data.model.usageTo
import com.example.rentalapp.ui.components.AppTextField
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.InfoCard
import com.example.rentalapp.ui.components.PrimaryButton
import com.example.rentalapp.ui.components.formatVnd
import com.example.rentalapp.ui.components.rememberFormBack
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.ErrorText
import com.example.rentalapp.ui.theme.Primary
import com.example.rentalapp.ui.theme.RentalAppTheme
import com.example.rentalapp.ui.theme.TextPrimary
import com.example.rentalapp.ui.theme.TextSecondary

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
    onHistoryClick: (() -> Unit)? = null,
    savedMeters: Meters? = null,
    savedChanges: List<MeterChange> = emptyList(),
    saving: Boolean = false,
    onSaveReadingsClick: (
        currentElectricity: Long,
        currentWater: Long,
        changes: List<MeterChange>
    ) -> Unit = { _, _, _ -> }
) {
    var currentElectricityInput by rememberSaveable(roomNumber) {
        mutableStateOf(savedMeters?.electricity?.toString().orEmpty())
    }

    var currentWaterInput by rememberSaveable(roomNumber) {
        mutableStateOf(savedMeters?.water?.toString().orEmpty())
    }

    var electricityError by rememberSaveable(roomNumber) {
        mutableStateOf<String?>(null)
    }
    var waterError by rememberSaveable(roomNumber) {
        mutableStateOf<String?>(null)
    }

    val currentElectricity = currentElectricityInput.toLongOrNull()
    val currentWater = currentWaterInput.toLongOrNull()

    val original = savedChanges.map { "${it.utility}:${it.oldFinal}:${it.newInitial}" }
    var segments by rememberSaveable(
        stateSaver = listSaver<List<String>, String>(save = { it }, restore = { it })
    ) { mutableStateOf(original) }
    val dirty = segments != original ||
        currentElectricityInput != savedMeters?.electricity?.toString().orEmpty() ||
        currentWaterInput != savedMeters?.water?.toString().orEmpty()
    val back = rememberFormBack(dirty, onBackClick, saving)
    val changes = segments.mapNotNull { row ->
        val (kind, old, start) = row.split(':')
        MeterChange(
            Utility.valueOf(kind),
            old.toLongOrNull() ?: return@mapNotNull null,
            start.toLongOrNull() ?: return@mapNotNull null
        )
    }
    val usage = runCatching {
        require(changes.size == segments.size)
        val previous = Meters(previousElectricityReading, previousWaterReading)
        val end = Meters(requireNotNull(currentElectricity), requireNotNull(currentWater))
        previous.usageTo(end, changes).also { it.chargeAt(Meters(electricityRate, waterRate)) }
    }.getOrNull()
    val electricityUsage = usage?.electricity ?: 0L
    val waterUsage = usage?.water ?: 0L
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
                onBackClick = back,
                actions = {
                    Text(
                        text = billingMonth,
                        color = CardBackground,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(end = AppSpacing.screen)
                    )
                    if (onHistoryClick != null) {
                        TextButton(onClick = onHistoryClick) {
                            Text(
                                stringResource(R.string.utility_history_open),
                                color = CardBackground
                            )
                        }
                    }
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
            item { MeterChangeEditor(segments) { segments = it } }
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

            val filled = currentElectricity != null && currentWater != null
            if (usage == null && (segments.isNotEmpty() || filled)) {
                item { Text(stringResource(R.string.meter_invalid), color = ErrorText) }
            }
            // Save Readings Button
            item {
                PrimaryButton(
                    text = stringResource(R.string.utility_save_readings),
                    isLoading = saving,
                    enabled = !saving,
                    onClick = {
                        electricityError = when {
                            currentElectricity == null -> missingElectricityMsg

                            changes.none { it.utility == Utility.ELECTRICITY } &&
                                currentElectricity < previousElectricityReading -> lowElectricityMsg

                            else -> null
                        }

                        waterError = when {
                            currentWater == null -> missingWaterMsg

                            changes.none { it.utility == Utility.WATER } &&
                                currentWater < previousWaterReading -> lowWaterMsg

                            else -> null
                        }

                        val valid = electricityError == null && waterError == null && usage != null
                        if (valid && currentElectricity != null &&
                            currentWater != null
                        ) {
                            onSaveReadingsClick(currentElectricity, currentWater, changes)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MeterChangeEditor(rows: List<String>, onChange: (List<String>) -> Unit) {
    InfoCard(stringResource(R.string.meter_replacements)) {
        if (rows.isNotEmpty()) {
            Text(
                stringResource(R.string.meter_instructions),
                style = MaterialTheme.typography.bodySmall
            )
        }
        rows.forEachIndexed { index, row ->
            val (type, old, start) = row.split(':')
            val label = if (type ==
                Utility.ELECTRICITY.name
            ) {
                R.string.electricity
            } else {
                R.string.water
            }
            Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
            fun update(value: String) = onChange(
                rows.mapIndexed { i, text ->
                    if (i ==
                        index
                    ) {
                        value
                    } else {
                        text
                    }
                }
            )
            AppTextField(
                old,
                { update("$type:${it.filter(Char::isDigit)}:$start") },
                stringResource(R.string.meter_final),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            AppTextField(
                start,
                { update("$type:$old:${it.filter(Char::isDigit)}") },
                stringResource(R.string.meter_initial),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            TextButton(onClick = { onChange(rows.filterIndexed { i, _ -> i != index }) }) {
                Text(stringResource(R.string.meter_remove))
            }
        }
        Utility.entries.forEach { type ->
            TextButton(onClick = { onChange(rows + "$type::") }) {
                Text(
                    stringResource(
                        if (type ==
                            Utility.ELECTRICITY
                        ) {
                            R.string.replace_electricity
                        } else {
                            R.string.replace_water
                        }
                    )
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
