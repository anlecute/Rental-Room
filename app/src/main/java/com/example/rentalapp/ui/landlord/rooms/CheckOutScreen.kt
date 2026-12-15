package com.example.rentalapp.ui.landlord.rooms

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.rentalapp.ui.components.AppTextField
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.PrimaryButton
import com.example.rentalapp.ui.theme.AppBackground
import java.math.BigInteger
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun CheckOutScreen(
    room: RoomUiModel = RoomUiModel("", 0, 0),
    onBack: () -> Unit = {},
    onConfirm: (RoomUiModel, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var date by rememberSaveable { mutableStateOf("") }
    var oldElectricity by rememberSaveable(room.number) {
        mutableStateOf(room.electricityReading?.toString() ?: "")
    }
    var oldWater by rememberSaveable(room.number) {
        mutableStateOf(room.waterReading?.toString() ?: "")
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
            oldElectricity != (room.electricityReading?.toString() ?: "") ||
            oldWater != (room.waterReading?.toString() ?: "")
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
        BigInteger.valueOf(room.deposit!!)
            .subtract(
                BigInteger.valueOf(finalE!! - previousE!!).multiply(BigInteger.valueOf(eRate!!))
            )
            .subtract(
                BigInteger.valueOf(finalW!! - previousW!!).multiply(BigInteger.valueOf(wRate!!))
            )
            .subtract(
                BigInteger.valueOf(unpaidValue!!)
            ).subtract(BigInteger.valueOf(deductionsValue!!))
    } else {
        null
    }
    val numeric = KeyboardOptions(keyboardType = KeyboardType.Number)
    Scaffold(modifier = modifier.fillMaxSize(), containerColor = AppBackground, topBar = {
        AppTopBar("Check Out · ${room.number}", onBackClick = requestBack)
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(
                padding
            ).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "${room.number}, Floor ${room.floor}",
                style = MaterialTheme.typography.titleMedium
            )
            Text("Tenant: ${room.tenant ?: "Not available"}")
            Text("Check-in date: ${room.checkInDate ?: "Not available"}")
            Text("Deposit: ${room.deposit?.let(::formatVnd) ?: "Not available"}")
            if (room.deposit ==
                null
            ) {
                Text(
                    "Deposit is unavailable; settlement cannot be calculated.",
                    color = MaterialTheme.colorScheme.error
                )
            }
            AppTextField(
                value = roomDateDigits(date),
                onValueChange = { date = formatRoomDate(it) },
                label = "Check-out date",
                placeholder = "dd/MM/yyyy",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = RoomDateTransformation,
                errorMessage = if (submitted &&
                    !dateOk
                ) {
                    "Enter a valid date on or after check-in"
                } else {
                    null
                }
            )
            Text("Inventory", style = MaterialTheme.typography.titleMedium)
            Text("Inventory conditions will be available when the inventory module is connected.")
            Text("Final Readings", style = MaterialTheme.typography.titleMedium)
            AppTextField(
                oldElectricity,
                {
                    oldElectricity = it
                },
                "Previous electricity (kWh)",
                enabled =
                    room.electricityReading == null,
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    previousE == null
                ) {
                    "Enter a non-negative reading"
                } else {
                    null
                }
            )
            AppTextField(
                electricity,
                {
                    electricity = it
                },
                "Final electricity (kWh)",
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    !eOk
                ) {
                    "Enter a reading at least as high as the previous one"
                } else {
                    null
                }
            )
            AppTextField(
                oldWater,
                { oldWater = it },
                "Previous water (m³)",
                enabled =
                    room.waterReading == null,
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    previousW == null
                ) {
                    "Enter a non-negative reading"
                } else {
                    null
                }
            )
            AppTextField(
                water,
                {
                    water = it
                },
                "Final water (m³)",
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    !wOk
                ) {
                    "Enter a reading at least as high as the previous one"
                } else {
                    null
                }
            )
            Text("Settlement", style = MaterialTheme.typography.titleMedium)
            Text("Enter agreed rates and charges. Do not include the same charge twice.")
            AppTextField(
                electricityRate,
                {
                    electricityRate = it
                },
                "Electricity rate (VND/kWh)",
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    eRate == null
                ) {
                    "Enter a non-negative amount"
                } else {
                    null
                }
            )
            AppTextField(
                waterRate,
                {
                    waterRate = it
                },
                "Water rate (VND/m³)",
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    wRate == null
                ) {
                    "Enter a non-negative amount"
                } else {
                    null
                }
            )
            AppTextField(
                unpaid,
                {
                    unpaid = it
                },
                "Other unpaid charges (VND)",
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    unpaidValue == null
                ) {
                    "Enter a non-negative amount"
                } else {
                    null
                }
            )
            AppTextField(
                deductions,
                {
                    deductions = it
                },
                "Agreed deductions (VND)",
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    deductionsValue == null
                ) {
                    "Enter a non-negative amount"
                } else {
                    null
                }
            )
            if (eOk) Text("Electricity used: ${finalE!! - previousE!!} kWh")
            if (wOk) Text("Water used: ${finalW!! - previousW!!} m³")
            if (eOk &&
                eRate != null
            ) {
                Text(
                    "Electricity cost: ${BigInteger.valueOf(
                        finalE!! - previousE!!
                    ).multiply(BigInteger.valueOf(eRate))} VND"
                )
            }
            if (wOk &&
                wRate != null
            ) {
                Text(
                    "Water cost: ${BigInteger.valueOf(
                        finalW!! - previousW!!
                    ).multiply(BigInteger.valueOf(wRate))} VND"
                )
            }
            if (balance !=
                null
            ) {
                Text(
                    if (balance.signum() >=
                        0
                    ) {
                        "Refund to tenant: $balance VND"
                    } else {
                        "Amount due from tenant: ${balance.abs()} VND"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
            PrimaryButton("Confirm Check-out", enabled = room.occupied, onClick = {
                submitted = true
                if (complete) {
                    showConfirm =
                        true
                }
            })
        }
    }
    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text("Confirm Check-out?") },
            text = {
                Text(
                    "This will save the rental history and mark ${room.number} as vacant on this device."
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
                }) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { showConfirm = false }) { Text("Cancel") } }
        )
    }
}
