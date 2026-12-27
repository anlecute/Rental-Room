package com.example.rentalapp.data.repository

import com.example.rentalapp.data.model.DataError
import com.example.rentalapp.data.model.InventoryItem
import com.example.rentalapp.data.model.InventoryItemInput
import com.example.rentalapp.data.model.Outcome
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Inventory backed by the same database as rooms, maintenance and checkout. */
class SqliteInventoryRepository(private val repository: RentalRepository) : InventoryRepository {
    override fun observeAllItems() = repository.snapshots.map { state ->
        state.inventory.flatMap { (roomId, items) ->
            items.map { item ->
                InventoryItem(
                    item.id,
                    roomId,
                    item.name,
                    item.quantity,
                    item.condition,
                    item.owner,
                    item.notes
                )
            }
        }
    }.distinctUntilChanged()

    override fun observeItemsForRoom(roomId: String) = observeAllItems().map { items ->
        items.filter { it.roomId == roomId }
    }.distinctUntilChanged()

    override suspend fun getItem(id: String): Outcome<InventoryItem> =
        observeAllItems().first().find { it.id == id }?.let { Outcome.Success(it) }
            ?: Outcome.Failure(DataError.NOT_FOUND)

    override suspend fun addItem(
        roomId: String,
        input: InventoryItemInput
    ): Outcome<InventoryItem> = getItem(repository.addInventoryItem(roomId, input))

    override suspend fun updateItem(id: String, input: InventoryItemInput): Outcome<InventoryItem> =
        if (repository.updateInventoryItem(
                id,
                input
            )
        ) {
            getItem(id)
        } else {
            Outcome.Failure(DataError.NOT_FOUND)
        }

    override suspend fun deleteItem(id: String): Outcome<Unit> =
        if (repository.deleteInventoryItem(id)) {
            Outcome.Success(Unit)
        } else {
            Outcome.Failure(DataError.NOT_FOUND)
        }
}
