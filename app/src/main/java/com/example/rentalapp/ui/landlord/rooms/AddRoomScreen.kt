package com.example.rentalapp.ui.landlord.rooms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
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
import com.example.rentalapp.ui.components.rememberFormBack
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSpacing

// Predates the detekt limit. Its logic moves to a ViewModel with the target architecture.
@Suppress("CyclomaticComplexMethod")
@Composable
fun AddRoomScreen(
    modifier: Modifier = Modifier,
    existingRooms: List<RoomUiModel> = emptyList(),
    onBack: () -> Unit = {},
    onSave: (RoomUiModel) -> Unit = {},
    roomToEdit: RoomUiModel? = null
) {
    var number by rememberSaveable(roomToEdit?.id) { mutableStateOf(roomToEdit?.number.orEmpty()) }
    var floor by rememberSaveable(roomToEdit?.id) {
        mutableStateOf(roomToEdit?.floor?.toString().orEmpty())
    }
    var area by rememberSaveable(roomToEdit?.id) {
        mutableStateOf(roomToEdit?.area?.toString().orEmpty())
    }
    var rent by rememberSaveable(roomToEdit?.id) {
        mutableStateOf(roomToEdit?.monthlyRent?.toString().orEmpty())
    }
    var description by rememberSaveable(roomToEdit?.id) {
        mutableStateOf(roomToEdit?.description.orEmpty())
    }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val dirty =
        number != roomToEdit?.number.orEmpty() ||
            floor != roomToEdit?.floor?.toString().orEmpty() ||
            area != roomToEdit?.area?.toString().orEmpty() ||
            rent != roomToEdit?.monthlyRent?.toString().orEmpty() ||
            description != roomToEdit?.description.orEmpty()
    val requestBack = rememberFormBack(dirty, onBack)
    val numberError = when {
        number.isBlank() -> stringResource(R.string.room_number_required)

        existingRooms.any {
            it.id != roomToEdit?.id &&
                it.number.equals(number.trim(), ignoreCase = true)
        } -> stringResource(R.string.room_number_exists)

        else -> null
    }
    val floorError = if ((floor.toIntOrNull() ?: -1) < 0) {
        stringResource(R.string.room_floor_invalid)
    } else {
        null
    }
    val areaValue = area.toDoubleOrNull()
    val areaOk = areaValue != null && areaValue.isFinite() && areaValue > 0
    val areaError = if (area.isNotBlank() && !areaOk) {
        stringResource(R.string.room_area_invalid)
    } else {
        null
    }
    val rentError = if ((rent.toLongOrNull() ?: -1) < 0) {
        stringResource(R.string.room_rent_invalid)
    } else {
        null
    }

    Scaffold(modifier = modifier.fillMaxSize(), containerColor = AppBackground, topBar = {
        AppTopBar(
            if (roomToEdit ==
                null
            ) {
                stringResource(R.string.add_room_title)
            } else {
                stringResource(R.string.edit_room_title)
            },
            onBackClick = requestBack
        )
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(
                padding
            ).verticalScroll(rememberScrollState()).padding(AppSpacing.screen).imePadding(),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
        ) {
            AppTextField(
                number,
                {
                    number = it
                },
                stringResource(
                    R.string.room_number
                ),
                placeholder = stringResource(
                    R.string.room_number_placeholder
                ),
                errorMessage = if (submitted) numberError else null
            )
            AppTextField(
                floor,
                {
                    floor = it
                },
                stringResource(R.string.room_floor),
                placeholder = stringResource(R.string.room_floor_placeholder),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number
                ),
                errorMessage = if (submitted) floorError else null
            )
            AppTextField(
                area,
                {
                    area = it
                },
                stringResource(R.string.room_area_label),
                placeholder = stringResource(R.string.optional),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal
                ),
                errorMessage = if (submitted) areaError else null
            )
            AppTextField(
                rent,
                {
                    rent = it
                },
                stringResource(R.string.room_rent_label),
                placeholder = stringResource(R.string.room_rent_placeholder),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number
                ),
                errorMessage = if (submitted) rentError else null
            )
            AppTextField(
                description,
                {
                    description = it
                },
                stringResource(
                    R.string.room_description_label
                ),
                placeholder = stringResource(R.string.optional),
                singleLine = false
            )
            PrimaryButton(stringResource(R.string.room_save), onClick = {
                submitted = true
                if (listOf(numberError, floorError, areaError, rentError).all { it == null }) {
                    onSave(
                        roomToEdit?.copy(
                            number = number.trim(),
                            floor = floor.toInt(),
                            monthlyRent = rent.toLong(),
                            area = areaValue,
                            description = description.trim()
                        )
                            ?: RoomUiModel(
                                number.trim(),
                                floor.toInt(),
                                rent.toLong(),
                                areaValue,
                                description.trim()
                            )
                    )
                }
            })
        }
    }
}
