package com.example.rentalapp.ui.landlord.utilities

/** One room in the Utilities list. */
data class RoomUtilityRowUi(
    val roomId: String,
    val roomNumber: String,
    val isRecorded: Boolean,
    val summaryText: String,
    val isOccupied: Boolean = true
)
