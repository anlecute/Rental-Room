package com.example.rentalapp.data.repository

import com.example.rentalapp.data.model.RoomItem
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Development data from the mockups, for the rooms of [SampleRoomNumberRepository]. */
class SampleRoomItemRepository @Inject constructor() : RoomItemRepository {
    override fun observeItemsForRoom(roomId: String): Flow<List<RoomItem>> =
        flowOf(sampleItems[roomId].orEmpty())
}

private val sampleItems = mapOf(
    "room-101" to listOf(
        RoomItem("item-101-fridge", "Mini fridge"),
        RoomItem("item-101-key", "Room key")
    ),
    "room-201" to listOf(
        RoomItem("item-201-cooker", "Rice cooker"),
        RoomItem("item-201-key", "Room key")
    ),
    "room-203" to listOf(
        RoomItem("item-203-fan", "Ceiling fan"),
        RoomItem("item-203-chair", "Folding chair"),
        RoomItem("item-203-key", "Room key")
    )
)
