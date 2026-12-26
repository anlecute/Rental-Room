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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.rentalapp.R
import com.example.rentalapp.data.model.Meters
import com.example.rentalapp.ui.components.AppTextField
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.LandlordBottomBar
import com.example.rentalapp.ui.components.LandlordTab
import com.example.rentalapp.ui.components.PrimaryButton
import com.example.rentalapp.ui.components.formatVnd
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.ErrorText
import com.example.rentalapp.ui.theme.TextSecondary
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun UtilityRatesScreen(
    rates: List<UtilityRateUi>,
    onBackClick: () -> Unit,
    onTabSelected: (LandlordTab) -> Unit,
    onSaveRates: (String, Meters) -> Unit,
    modifier: Modifier = Modifier
) {
    var period by rememberSaveable { mutableStateOf("") }
    var electricity by rememberSaveable { mutableStateOf("") }
    var water by rememberSaveable { mutableStateOf("") }
    var validationError by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.utility_rates_title),
                onBackClick = onBackClick
            )
        },
        bottomBar = {
            LandlordBottomBar(LandlordTab.UTILITIES, onTabSelected)
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(AppSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.compact)) {
                    Text(
                        stringResource(R.string.utility_rates_effective_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    AppTextField(
                        value = period,
                        onValueChange = {
                            period = it
                            validationError = false
                        },
                        label = stringResource(R.string.utility_rates_period),
                        placeholder = stringResource(R.string.period_hint)
                    )
                    AppTextField(
                        value = electricity,
                        onValueChange = {
                            electricity = it
                            validationError = false
                        },
                        label = stringResource(R.string.utility_rates_electricity),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        )
                    )
                    AppTextField(
                        value = water,
                        onValueChange = {
                            water = it
                            validationError = false
                        },
                        label = stringResource(R.string.utility_rates_water),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        )
                    )
                    if (validationError) {
                        Text(
                            stringResource(R.string.utility_rates_invalid),
                            color = ErrorText,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    PrimaryButton(
                        text = stringResource(R.string.utility_rates_save),
                        onClick = {
                            val month = runCatching {
                                YearMonth.parse(period, DateTimeFormatter.ofPattern("MM/uuuu"))
                            }.getOrNull()
                            val parsedRates = runCatching {
                                Meters(electricity.toLong(), water.toLong())
                            }.getOrNull()
                            if (month == null || month.year < 1 || parsedRates == null) {
                                validationError = true
                            } else {
                                onSaveRates(month.toString(), parsedRates)
                            }
                        }
                    )
                }
            }
            item {
                Text(
                    stringResource(R.string.utility_rates_history),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(rates, key = UtilityRateUi::period) { rate ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CardBackground)
                ) {
                    Column(
                        modifier = Modifier.padding(AppSpacing.screen),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
                    ) {
                        Text(
                            com.example.rentalapp.ui.bills.formatBillingMonth(rate.period),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            stringResource(
                                R.string.utility_rates_values,
                                formatVnd(rate.electricity),
                                formatVnd(rate.water)
                            ),
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}
