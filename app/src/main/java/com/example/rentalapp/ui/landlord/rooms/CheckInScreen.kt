package com.example.rentalapp.ui.landlord.rooms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.rentalapp.R
import com.example.rentalapp.ui.components.AppTextField
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.PrimaryButton
import com.example.rentalapp.ui.components.moduleRoomTitle
import com.example.rentalapp.ui.components.rememberFormBack
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSpacing
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale

internal fun validRoomDate(value: String): Boolean {
    if (!value.matches(Regex("""\d{2}/\d{2}/\d{4}"""))) return false
    val format = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }
    val pos = ParsePosition(0)
    return format.parse(value, pos) != null && pos.index == value.length
}

// Predates the detekt limit. Its logic moves to a ViewModel with the target architecture.
@Suppress("CyclomaticComplexMethod")
@Composable
fun CheckInScreen(
    modifier: Modifier = Modifier,
    room: RoomUiModel = RoomUiModel("", 0, 0),
    onBack: () -> Unit = {},
    onConfirm: (RoomUiModel, String, String) -> Unit = { _, _, _ -> }
) {
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var nationalId by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf("") }
    var electricity by rememberSaveable { mutableStateOf("") }
    var water by rememberSaveable { mutableStateOf("") }
    var deposit by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val requestBack =
        rememberFormBack(
            listOf(name, phone, nationalId, date, electricity, water, deposit, username, password).any {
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
    val usernameOk = username.trim().matches(Regex("[a-zA-Z0-9._-]{3,32}"))
    val passwordOk = password.length >= 8
    val formOk =
        listOf(
            nameOk, phoneOk, idOk, dateOk, electricityOk, waterOk, depositOk,
            usernameOk, passwordOk
        ).all { it }
    val numeric = KeyboardOptions(keyboardType = KeyboardType.Number)
    Scaffold(modifier = modifier.fillMaxSize(), containerColor = AppBackground, topBar = {
        AppTopBar(
            moduleRoomTitle(stringResource(R.string.check_in), room.number),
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
                stringResource(R.string.tenant_information),
                style = MaterialTheme.typography.titleMedium
            )
            AppTextField(
                name,
                { name = it },
                stringResource(R.string.tenant_name),
                errorMessage = if (submitted &&
                    !nameOk
                ) {
                    stringResource(R.string.tenant_name_required)
                } else {
                    null
                }
            )
            AppTextField(
                phone,
                {
                    phone = it
                },
                stringResource(R.string.tenant_phone),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                errorMessage = if (submitted &&
                    !phoneOk
                ) {
                    stringResource(R.string.tenant_phone_required)
                } else {
                    null
                }
            )
            AppTextField(
                nationalId,
                {
                    nationalId = it
                },
                stringResource(R.string.tenant_national_id),
                errorMessage = if (submitted &&
                    !idOk
                ) {
                    stringResource(R.string.tenant_national_id_required)
                } else {
                    null
                }
            )
            Text(
                stringResource(R.string.tenant_account_section),
                style = MaterialTheme.typography.titleMedium
            )
            Text(stringResource(R.string.tenant_account_share_credentials))
            AppTextField(
                value = username,
                onValueChange = { username = it.trim().lowercase() },
                label = stringResource(R.string.login_username),
                errorMessage = if (submitted && !usernameOk) {
                    stringResource(R.string.tenant_account_username_invalid)
                } else null
            )
            AppTextField(
                value = password,
                onValueChange = { password = it },
                label = stringResource(R.string.login_password),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                errorMessage = if (submitted && !passwordOk) {
                    stringResource(R.string.tenant_account_password_invalid)
                } else null
            )
            AppTextField(
                value = roomDateDigits(date),
                onValueChange = { date = formatRoomDate(it) },
                label = stringResource(R.string.check_in_date),
                placeholder = stringResource(R.string.date_placeholder),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = RoomDateTransformation,
                errorMessage = if (submitted &&
                    !dateOk
                ) {
                    stringResource(R.string.date_invalid)
                } else {
                    null
                }
            )
            Text(
                stringResource(R.string.check_in_readings_section),
                style = MaterialTheme.typography.titleMedium
            )
            AppTextField(
                electricity,
                {
                    electricity = it
                },
                stringResource(R.string.electricity_kwh_label),
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    !electricityOk
                ) {
                    stringResource(R.string.number_invalid)
                } else {
                    null
                }
            )
            AppTextField(
                water,
                {
                    water = it
                },
                stringResource(R.string.water_m3_label),
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    !waterOk
                ) {
                    stringResource(R.string.number_invalid)
                } else {
                    null
                }
            )
            AppTextField(
                deposit,
                {
                    deposit = it
                },
                stringResource(R.string.deposit_label),
                keyboardOptions = numeric,
                errorMessage = if (submitted &&
                    !depositOk
                ) {
                    stringResource(R.string.amount_invalid)
                } else {
                    null
                }
            )
            if (room.occupied) {
                Text(
                    stringResource(R.string.check_in_room_occupied),
                    color = MaterialTheme.colorScheme.error
                )
            }
            PrimaryButton(
                stringResource(
                    R.string.check_in_confirm
                ),
                enabled = !room.occupied,
                onClick = {
                    submitted = true
                    if (formOk) {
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
                            ),
                            username.trim().lowercase(),
                            password
                        )
                    }
                }
            )
        }
    }
}
