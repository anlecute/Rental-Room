package com.example.rentalapp.data.repository

import com.example.rentalapp.data.model.InventoryItem
import com.example.rentalapp.data.model.ItemCondition

/** Development data from the mockups. Room ids match the sample rooms. */
internal fun sampleInventoryItems(): List<InventoryItem> = listOf(
    InventoryItem(
        id = "sample-mini-fridge",
        roomId = "room-203",
        itemName = "Mini fridge",
        quantity = 1,
        itemCondition = ItemCondition.GOOD
    ),
    InventoryItem(
        id = "sample-ceiling-fan",
        roomId = "room-203",
        itemName = "Ceiling fan",
        quantity = 1,
        itemCondition = ItemCondition.DAMAGED
    ),
    InventoryItem(
        id = "sample-room-key",
        roomId = "room-203",
        itemName = "Room key",
        quantity = 2,
        itemCondition = ItemCondition.LOST
    ),
    InventoryItem(
        id = "sample-rice-cooker-203",
        roomId = "room-203",
        itemName = "Rice cooker",
        quantity = 1,
        itemCondition = ItemCondition.GOOD
    ),
    InventoryItem(
        id = "sample-folding-chair",
        roomId = "room-203",
        itemName = "Folding chair",
        quantity = 3,
        itemCondition = ItemCondition.GOOD
    ),
    InventoryItem(
        id = "sample-rice-cooker-201",
        roomId = "room-201",
        itemName = "Rice cooker",
        quantity = 1,
        itemCondition = ItemCondition.DAMAGED
    ),
    InventoryItem(
        id = "sample-mini-fridge-101",
        roomId = "room-101",
        itemName = "Mini fridge",
        quantity = 1,
        itemCondition = ItemCondition.GOOD
    )
)
