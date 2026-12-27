package com.example.rentalapp.data.repository

import kotlinx.coroutines.flow.Flow

/** Read-only lookup of room display numbers, until the Rooms module has its own repository. */
interface RoomNumberRepository {
    /** Emits the display number of every room by room id, and again after each change. */
    fun observeRoomNumbers(): Flow<Map<String, String>>
}
