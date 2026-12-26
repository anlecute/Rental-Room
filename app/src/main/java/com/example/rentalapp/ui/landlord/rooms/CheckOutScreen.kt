package com.example.rentalapp.ui.landlord.rooms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.input.KeyboardType
import com.example.rentalapp.R
import com.example.rentalapp.ui.components.AppTextField
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.PrimaryButton
import com.example.rentalapp.ui.components.formatVnd
import com.example.rentalapp.ui.components.rememberFormBack
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSpacing
import java.math.BigInteger
import java.text.SimpleDateFormat
import java.util.Locale

// Predates the detekt limit. Its logic moves to a ViewModel with the target architecture.
@Suppress("CyclomaticComplexMethod")
@Composable
fun CheckOutScreen(
    modifier: Modifier = Modifier,
    room: RoomUiModel = RoomUiModel("", 0, 0),
    onBack: () -> Unit = {},
    onConfirm: (RoomUiModel, String) -> Unit = { _, _ -> }
) {
    var date by rememberSaveable { mutableStateOf("") }
    var oldElectricity by rememberSaveable(room.number) {
        mutableStateOf(room.electricityReading?.toString().orEmpty())
    }
    var oldWater by rememberSaveable(room.number) {
        mutableStateOf(room.waterReading?.toString().orEmpty())
    }
    var electricity by rememberSaveable { mutableStateOf("") }
    var water by rememberSaveable { mutableStateOf("") }
    var electricityRate by rememberSaveable { mutableStateOf("") }
    var waterRate by rememberSaveable { mutableStateOf("") }
    var unpaid by rememberSaveable { mutableStateOf("") }
    var deductions by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var showConfirm by rememberSaveable { mutableStateOf(false) }
    val dirty =
        listOf(date, electricity, water, electricityRate, waterRate, unpaid, deductions).any {
            it.isNotEmpty()
        } ||
            oldElectricity != room.electricityReading?.toString().orEmpty() ||
            oldWater != room.waterReading?.toString().orEmpty()
    val requestBack = rememberFormBack(dirty, onBack)
    fun amount(s: String): Long? = s.toLongOrNull()?.takeIf { it >= 0 }
    val previousE = amount(oldElectricity)
    val previousW = amount(oldWater)
    val finalE = amount(electricity)
    val finalW = amount(water)
    val eRate = amount(electricityRate)
    val wRate = amount(waterRate)
    val unpaidValue = amount(unpaid)
    val deductionsValue = amount(deductions)
    val eOk = previousE != null && finalE != null && finalE >= previousE
    val wOk = previousW != null && finalW != null && finalW >= previousW
    val format = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }
    val dateOk =
        validRoomDate(date) &&
            (
                room.checkInDate == null || !validRoomDate(room.checkInDate) ||
                    !format.parse(date)!!.before(format.parse(room.checkInDate))
                )
    val complete =
        room.occupied && dateOk && eOk && wOk && eRate != null && wRate != null &&
            unpaidValue != null &&
            deductionsValue != null &&
            room.deposit != null
    val balance = if (complete) {
        BigInteger.valueOf(room.deposit)
            .subtract(
                BigInteger.valueOf(finalE - previousE).multiply(BigInteger.valueOf(eRate))
            )
            .subtract(
                BigInteger.valueOf(finalW - previousW).multiply(BigInteger.valueOf(wRate))
            )
            .subtract(
                BigInteger.valueOf(unpaidValue)
            ).subtract(BigInteger.valueOf(deductionsValue))
    } else {
        null
    }
    val numeric = KeyboardOptions(keyboardType = KeyboardType.Number)
    Scaffold(modifier = modifier.fillMaxSize(), containerColor = AppBackground, topBar = {
        AppTopBar(
            stringResource(R.string.check_out_room_title, room.number),
            onBackClick = requestBack
        )
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(
                padding
            ).verticalScroll(rememberScrollState()).padding(AppSpacing.screen).imePadding(),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
        ) {
            Text(
                stringResource(R.string.room_number_and_floor, room.number, room.floor),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                stringResource(
                    R.string.tenant_value,
                    room.tenant ?: stringResource(R.string.not_available)
                )
            )
            Text(
                stringResource(
                    R.string.check_in_date_value,
                    room.checkInDate ?: stringResource(R.string.not_available)
                )
            )
            Text(
                stringResource(
                    R.string.deposit_value,
                    room.deposit?.let(::formatVnd) ?: stringResource(R.string.not_available)
                )
            )
            if (room.deposit ==
                null
            ) {
                Text(
                    stringResource(R.string.check_out_deposit_missing),
                    color = MaterialTheme.colorScheme.error
                )
            }
            AppTextField(
                value = roomDateDigits(date),
                onValueChange = { date = formatRoomDate(it) },
                label = stringResource(R.string.check_out_date),
                placeholder = stringResource(R.string.date_placeholder),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = RoomDateTransformation,
                errorMessage = if (submitted &&
                    !dateOk
                ) {
                    stringResource(R.string.check_out_date_invalid)
                } else {
                    null
                }
            )
            Text(
                stringResource(R.string.inventory_list_title),
                style = MaterialTheme.typography.titleMedium
            )
            Text(stringResource(R.string.check_out_inventory_unavailable))
            Text(
                stringResource(R.string.check_out_readings_section),
                style = MaterialTheme.typography.titleMedium
            )
            AppTextField(
                oldElectricity,
                {
                    oldElectricity = it
                },
                stringResource(R.string.check_out_previous_electricity),
                enabled =
                    room.electricityReading == null,
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    previousE == null
                ) {
                    stringResource(R.string.reading_invalid)
                } else {
                    null
                }
            )
            AppTextField(
                electricity,
                {
                    electricity = it
                },
                stringResource(R.string.check_out_final_electricity),
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    !eOk
                ) {
                    stringResource(R.string.reading_too_low)
                } else {
                    null
                }
            )
            AppTextField(
                oldWater,
                { oldWater = it },
                stringResource(R.string.check_out_previous_water),
                enabled =
                    room.waterReading == null,
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    previousW == null
                ) {
                    stringResource(R.string.reading_invalid)
                } else {
                    null
                }
            )
            AppTextField(
                water,
                {
                    water = it
                },
                stringResource(R.string.check_out_final_water),
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    !wOk
                ) {
                    stringResource(R.string.reading_too_low)
                } else {
                    null
                }
            )
            Text(
                stringResource(R.string.check_out_settlement),
                style = MaterialTheme.typography.titleMedium
            )
            Text(stringResource(R.string.check_out_settlement_hint))
            AppTextField(
                electricityRate,
                {
                    electricityRate = it
                },
                stringResource(R.string.electricity_rate_label),
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    eRate == null
                ) {
                    stringResource(R.string.amount_invalid)
                } else {
                    null
                }
            )
            AppTextField(
                waterRate,
                {
                    waterRate = it
                },
                stringResource(R.string.water_rate_label),
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    wRate == null
                ) {
                    stringResource(R.string.amount_invalid)
                } else {
                    null
                }
            )
            AppTextField(
                unpaid,
                {
                    unpaid = it
                },
                stringResource(R.string.check_out_unpaid_label),
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    unpaidValue == null
                ) {
                    stringResource(R.string.amount_invalid)
                } else {
                    null
                }
            )
            AppTextField(
                deductions,
                {
                    deductions = it
                },
                stringResource(R.string.check_out_deductions_label),
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    deductionsValue == null
                ) {
                    stringResource(R.string.amount_invalid)
                } else {
                    null
                }
            )
            if (eOk) {
                Text(
                    stringResource(R.string.electricity_used, (finalE - previousE).toString())
                )
            }
            if (wOk) Text(stringResource(R.string.water_used, (finalW - previousW).toString()))
            if (eOk &&
                eRate != null
            ) {
                Text(
                    stringResource(
                        R.string.electricity_cost,
                        BigInteger.valueOf(
                            finalE - previousE
                        ).multiply(BigInteger.valueOf(eRate)).toString()
                    )
                )
            }
            if (wOk &&
                wRate != null
            ) {
                Text(
                    stringResource(
                        R.string.water_cost,
                        BigInteger.valueOf(
                            finalW - previousW
                        ).multiply(BigInteger.valueOf(wRate)).toString()
                    )
                )
            }
            if (balance !=
                null
            ) {
                Text(
                    if (balance.signum() >=
                        0
                    ) {
                        stringResource(R.string.check_out_refund, balance.toString())
                    } else {
                        stringResource(R.string.check_out_amount_due, balance.abs().toString())
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
            PrimaryButton(
                stringResource(
                    R.string.check_out_confirm
                ),
                enabled = room.occupied,
                onClick = {
                    submitted = true
                    if (complete) {
                        showConfirm =
                            true
                    }
                }
            )
        }
    }
    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text(stringResource(R.string.check_out_confirm_title)) },
            text = {
                Text(
                    stringResource(R.string.check_out_confirm_message, room.number)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showConfirm = false
                    onConfirm(
                        room.copy(
                            tenant = null,
                            phone = null,
                            nationalId = null,
                            checkInDate = null,
                            deposit = null,
                            paymentStatus = null,
                            electricityReading = finalE,
                            waterReading = finalW
                        ),
                        date
                    )
                }) { Text(stringResource(R.string.confirm)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showConfirm = false
                }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
