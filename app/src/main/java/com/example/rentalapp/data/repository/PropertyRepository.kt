package com.example.rentalapp.data.repository

import com.example.rentalapp.data.model.MonthlyElectricity
import com.example.rentalapp.data.model.RoomBill
import com.example.rentalapp.data.model.RoomSummary
import kotlinx.coroutines.flow.Flow

/** Read-only room, bill and utility data for the Dashboard and Tenant Home. */
interface PropertyRepository {
    /** Emits every room, in display order. */
    fun observeRooms(): Flow<List<RoomSummary>>

    /** Emits the current bill of every room, in display order. */
    fun observeCurrentBills(): Flow<List<RoomBill>>

    /** Emits the building's electricity use for the last five months, oldest first. */
    fun observeBuildingElectricity(): Flow<List<MonthlyElectricity>>

    /** Emits one room's electricity use for the last five months, oldest first. */
    fun observeRoomElectricity(roomId: String): Flow<List<MonthlyElectricity>>
}
