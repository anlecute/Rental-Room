package com.example.rentalapp.data.repository

import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Development data: the numbers of the rooms used in [sampleMaintenanceRequests]. */
class SampleRoomNumberRepository @Inject constructor() : RoomNumberRepository {
    override fun observeRoomNumbers(): Flow<Map<String, String>> = flowOf(
        mapOf(
            "room-101" to "P.101",
            "room-201" to "P.201",
            "room-203" to "P.203"
        )
    )
}
