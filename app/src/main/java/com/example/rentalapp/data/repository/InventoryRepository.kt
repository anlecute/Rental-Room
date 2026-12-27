package com.example.rentalapp.data.repository

import com.example.rentalapp.data.model.DataError
import com.example.rentalapp.data.model.InventoryItem
import com.example.rentalapp.data.model.InventoryItemInput
import com.example.rentalapp.data.model.Outcome
import kotlinx.coroutines.flow.Flow

/** The single source of inventory items for every room. */
interface InventoryRepository {
    /** Emits the items of one room, in stored order, and again after each change to them. */
    fun observeItemsForRoom(roomId: String): Flow<List<InventoryItem>>

    /** Emits the items of every room, in stored order, and again after each change. */
    fun observeAllItems(): Flow<List<InventoryItem>>

    /** Returns the item, or [DataError.NOT_FOUND]. */
    suspend fun getItem(id: String): Outcome<InventoryItem>

    /** Stores a new item in the room and returns it. */
    suspend fun addItem(roomId: String, input: InventoryItemInput): Outcome<InventoryItem>

    /**
     * Replaces the item's fields and returns the updated item or [DataError.NOT_FOUND].
     * Blank owner or notes are stored as `null`.
     */
    suspend fun updateItem(id: String, input: InventoryItemInput): Outcome<InventoryItem>

    /**
     * Removes an item with no history, or deactivates it when a repair or settlement references it.
     * Returns [DataError.NOT_FOUND] when the item is no longer active.
     */
    suspend fun deleteItem(id: String): Outcome<Unit>
}
