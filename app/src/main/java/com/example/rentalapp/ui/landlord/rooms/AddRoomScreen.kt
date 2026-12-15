package com.example.rentalapp.ui.landlord.rooms

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.rentalapp.ui.components.AppTextField
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.PrimaryButton
import com.example.rentalapp.ui.theme.AppBackground

@Composable
fun AddRoomScreen(
    existingRooms: List<RoomUiModel> = emptyList(),
    onBack: () -> Unit = {},
    onSave: (RoomUiModel) -> Unit = {},
    modifier: Modifier = Modifier,
    roomToEdit: RoomUiModel? = null
) {
    var number by rememberSaveable(roomToEdit?.id) { mutableStateOf(roomToEdit?.number ?: "") }
    var floor by rememberSaveable(roomToEdit?.id) {
        mutableStateOf(roomToEdit?.floor?.toString() ?: "")
    }
    var area by rememberSaveable(roomToEdit?.id) {
        mutableStateOf(roomToEdit?.area?.toString() ?: "")
    }
    var rent by rememberSaveable(roomToEdit?.id) {
        mutableStateOf(roomToEdit?.monthlyRent?.toString() ?: "")
    }
    var description by rememberSaveable(roomToEdit?.id) {
        mutableStateOf(roomToEdit?.description ?: "")
    }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val dirty =
        number != (roomToEdit?.number ?: "") || floor != (roomToEdit?.floor?.toString() ?: "") ||
            area != (roomToEdit?.area?.toString() ?: "") ||
            rent != (roomToEdit?.monthlyRent?.toString() ?: "") ||
            description != (roomToEdit?.description ?: "")
    val requestBack = rememberFormBack(dirty, onBack)
    val numberError = when {
        number.isBlank() -> "Room number is required"

        existingRooms.any {
            it.id != roomToEdit?.id &&
                it.number.equals(number.trim(), ignoreCase = true)
        } -> "Room number already exists"

        else -> null
    }
    val floorError = if (floor.toIntOrNull() == null ||
        floor.toIntOrNull()!! < 0
    ) {
        "Enter a valid floor"
    } else {
        null
    }
    val areaValue = area.toDoubleOrNull()
    val areaError = if (area.isNotBlank() &&
        (areaValue == null || !areaValue.isFinite() || areaValue <= 0)
    ) {
        "Enter an area greater than zero"
    } else {
        null
    }
    val rentError = if (rent.toLongOrNull() == null ||
        rent.toLongOrNull()!! < 0
    ) {
        "Enter a valid rent"
    } else {
        null
    }

    Scaffold(modifier = modifier.fillMaxSize(), containerColor = AppBackground, topBar = {
        AppTopBar(
            if (roomToEdit ==
                null
            ) {
                "Add Room"
            } else {
                "Edit Room"
            },
            onBackClick = requestBack
        )
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(
                padding
            ).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AppTextField(number, {
                number = it
            }, "Room number", placeholder = "e.g. P.101", errorMessage = if (submitted) numberError else null)
            AppTextField(
                floor,
                {
                    floor = it
                },
                "Floor",
                placeholder = "e.g. 1",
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
                "Area (m²)",
                placeholder = "Optional",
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
                "Monthly rent (VND)",
                placeholder = "e.g. 3000000",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number
                ),
                errorMessage = if (submitted) rentError else null
            )
            AppTextField(description, {
                description = it
            }, "Description / Amenities", placeholder = "Optional", singleLine = false)
            PrimaryButton("Save Room", onClick = {
                submitted = true
                if (numberError == null && floorError == null && areaError == null &&
                    rentError == null
                ) {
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
