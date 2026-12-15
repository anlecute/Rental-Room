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
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale

internal fun validRoomDate(value: String): Boolean {
    if (!value.matches(Regex("""\d{2}/\d{2}/\d{4}"""))) return false
    val format = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }
    val pos = ParsePosition(0)
    return format.parse(value, pos) != null && pos.index == value.length
}

@Composable
fun CheckInScreen(
    room: RoomUiModel = RoomUiModel("", 0, 0),
    onBack: () -> Unit = {},
    onConfirm: (RoomUiModel) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var nationalId by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf("") }
    var electricity by rememberSaveable { mutableStateOf("") }
    var water by rememberSaveable { mutableStateOf("") }
    var deposit by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val requestBack =
        rememberFormBack(
            listOf(name, phone, nationalId, date, electricity, water, deposit).any {
                it.isNotEmpty()
            },
            onBack
        )
    fun nonNegative(value: String) = value.toLongOrNull()?.let { it >= 0 } == true
    val nameOk = name.isNotBlank()
    val phoneOk = phone.isNotBlank()
    val idOk = nationalId.isNotBlank()
    val dateOk = validRoomDate(date)
    val electricityOk = nonNegative(electricity)
    val waterOk = nonNegative(water)
    val depositOk = nonNegative(deposit)
    val numeric = KeyboardOptions(keyboardType = KeyboardType.Number)
    Scaffold(modifier = modifier.fillMaxSize(), containerColor = AppBackground, topBar = {
        AppTopBar("Check In · ${room.number}", onBackClick = requestBack)
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(
                padding
            ).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Tenant Information", style = MaterialTheme.typography.titleMedium)
            AppTextField(
                name,
                { name = it },
                "Full name",
                errorMessage = if (submitted &&
                    !nameOk
                ) {
                    "Full name is required"
                } else {
                    null
                }
            )
            AppTextField(
                phone,
                {
                    phone = it
                },
                "Phone number",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                errorMessage = if (submitted &&
                    !phoneOk
                ) {
                    "Phone number is required"
                } else {
                    null
                }
            )
            AppTextField(
                nationalId,
                {
                    nationalId = it
                },
                "National ID",
                errorMessage = if (submitted &&
                    !idOk
                ) {
                    "National ID is required"
                } else {
                    null
                }
            )
            AppTextField(
                value = roomDateDigits(date),
                onValueChange = { date = formatRoomDate(it) },
                label = "Check-in date",
                placeholder = "dd/MM/yyyy",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = RoomDateTransformation,
                errorMessage = if (submitted && !dateOk) "Enter a valid date (dd/MM/yyyy)" else null
            )
            Text("Initial Readings and Deposit", style = MaterialTheme.typography.titleMedium)
            AppTextField(
                electricity,
                {
                    electricity = it
                },
                "Electricity (kWh)",
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    !electricityOk
                ) {
                    "Enter a non-negative number"
                } else {
                    null
                }
            )
            AppTextField(
                water,
                {
                    water = it
                },
                "Water (m³)",
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    !waterOk
                ) {
                    "Enter a non-negative number"
                } else {
                    null
                }
            )
            AppTextField(
                deposit,
                {
                    deposit = it
                },
                "Security deposit (VND)",
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    !depositOk
                ) {
                    "Enter a non-negative amount"
                } else {
                    null
                }
            )
            if (room.occupied) {
                Text(
                    "This room is already occupied.",
                    color = MaterialTheme.colorScheme.error
                )
            }
            PrimaryButton("Confirm Check-in", enabled = !room.occupied, onClick = {
                submitted = true
                if (nameOk && phoneOk && idOk && dateOk && electricityOk && waterOk && depositOk) {
                    onConfirm(
                        room.copy(
                            tenant = name.trim(),
                            phone = phone.trim(),
                            nationalId = nationalId.trim(),
                            checkInDate = date,
                            electricityReading = electricity.toLong(),
                            waterReading = water.toLong(),
                            deposit = deposit.toLong(),
                            paymentStatus = null
                        )
                    )
                }
            })
        }
    }
}
