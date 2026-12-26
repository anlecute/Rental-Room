package com.example.rentalapp.data.repository

import com.example.rentalapp.data.model.DataError
import com.example.rentalapp.data.model.InventoryItem
import com.example.rentalapp.data.model.InventoryItemInput
import com.example.rentalapp.data.model.Outcome
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet

/** Keeps inventory items only while the app runs, until the team chooses a database or backend. */
class InMemoryInventoryRepository(
    private val generateId: () -> String = { UUID.randomUUID().toString() },
    initialItems: List<InventoryItem> = sampleInventoryItems()
) : InventoryRepository {
    private val items = MutableStateFlow(initialItems)

    override fun observeItemsForRoom(roomId: String): Flow<List<InventoryItem>> = items
        .map { all -> all.filter { it.roomId == roomId } }
        .distinctUntilChanged()

    override fun observeAllItems(): Flow<List<InventoryItem>> = items.asStateFlow()

    override suspend fun getItem(id: String): Outcome<InventoryItem> = items.value.outcomeFor(id)

    override suspend fun addItem(
        roomId: String,
        input: InventoryItemInput
    ): Outcome<InventoryItem> {
        val item = InventoryItem(
            id = generateId(),
            roomId = roomId,
            itemName = input.itemName,
            quantity = input.quantity,
            itemCondition = input.itemCondition,
            owner = input.owner?.takeIf { it.isNotBlank() },
            notes = input.notes?.takeIf { it.isNotBlank() }
        )
        items.update { current -> current + item }
        return Outcome.Success(item)
    }

    override suspend fun updateItem(id: String, input: InventoryItemInput): Outcome<InventoryItem> =
        items
            .updateAndGet { current ->
                current.map { item ->
                    if (item.id == id) {
                        item.copy(
                            itemName = input.itemName,
                            quantity = input.quantity,
                            itemCondition = input.itemCondition,
                            owner = input.owner?.takeIf { it.isNotBlank() },
                            notes = input.notes?.takeIf { it.isNotBlank() }
                        )
                    } else {
                        item
                    }
                }
            }.outcomeFor(id)

    override suspend fun deleteItem(id: String): Outcome<Unit> {
        if (items.value.none { it.id == id }) return Outcome.Failure(DataError.NOT_FOUND)
        items.update { current -> current.filterNot { it.id == id } }
        return Outcome.Success(Unit)
    }

    private fun List<InventoryItem>.outcomeFor(id: String): Outcome<InventoryItem> =
        find { it.id == id }?.let { Outcome.Success(it) } ?: Outcome.Failure(DataError.NOT_FOUND)
}
