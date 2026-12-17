package com.example.rentalapp.data.repository

import com.example.rentalapp.data.model.RoomItem
import kotlinx.coroutines.flow.Flow

/** Read-only lookup of the items in a room, until the Inventory module has its own repository. */
interface RoomItemRepository {
    /** Emits the items of one room, and again after each change. A room without items has none. */
    fun observeItemsForRoom(roomId: String): Flow<List<RoomItem>>
}
