package com.example.rentalapp.data.model

/**
 * An item in one room's inventory.
 *
 * @property roomId id of the room, not its display number.
 * @property quantity number of items, at least 1.
 * @property owner who owns the item, or `null` when not specified.
 * @property notes extra notes, or `null` when not specified.
 * @throws IllegalArgumentException if the id, room id or item name is blank, or quantity is less
 * than 1.
 */
data class InventoryItem(
    val id: String,
    val roomId: String,
    val itemName: String,
    val quantity: Int,
    val itemCondition: ItemCondition,
    val owner: String? = null,
    val notes: String? = null
) {
    init {
        require(id.isNotBlank()) { "id is blank" }
        require(roomId.isNotBlank()) { "roomId is blank" }
        require(itemName.isNotBlank()) { "itemName is blank" }
        require(quantity >= 1) { "quantity is less than 1" }
    }
}

/**
 * What a Landlord enters to add or update an inventory item.
 *
 * @throws IllegalArgumentException if the item name is blank or quantity is less than 1.
 */
data class InventoryItemInput(
    val itemName: String,
    val quantity: Int,
    val itemCondition: ItemCondition,
    val owner: String? = null,
    val notes: String? = null
) {
    init {
        require(itemName.isNotBlank()) { "itemName is blank" }
        require(quantity >= 1) { "quantity is less than 1" }
    }
}
