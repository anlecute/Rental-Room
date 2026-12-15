package com.example.rentalapp.data.repository

import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.data.model.MaintenanceRequest
import com.example.rentalapp.data.model.MaintenanceStatus
import java.time.Instant

/**
 * Development data from the mockups. The room ids are placeholders: they match no stored room until
 * rooms have stable ids.
 */
internal fun sampleMaintenanceRequests(): List<MaintenanceRequest> =
    listOf(
        MaintenanceRequest(
            id = "sample-room-key",
            roomId = "room-203",
            itemId = null,
            itemName = "Room key",
            itemCondition = ItemCondition.LOST,
            description = "Lost 1 key, needs a replacement",
            createdAt = Instant.parse("2026-12-05T02:00:00Z"),
            estimatedCost = 60_000,
        ),
        MaintenanceRequest(
            id = "sample-ceiling-fan",
            roomId = "room-203",
            itemId = null,
            itemName = "Ceiling fan",
            itemCondition = ItemCondition.DAMAGED,
            description = "Spins slowly and makes a loud noise",
            createdAt = Instant.parse("2026-12-03T08:30:00Z"),
            estimatedCost = 50_000,
        ),
        MaintenanceRequest(
            id = "sample-rice-cooker",
            roomId = "room-201",
            itemId = null,
            itemName = "Rice cooker",
            itemCondition = ItemCondition.DAMAGED,
            description = "Doesn't turn on",
            createdAt = Instant.parse("2026-12-02T04:15:00Z"),
        ),
        MaintenanceRequest(
            id = "sample-mini-fridge",
            roomId = "room-101",
            itemId = null,
            itemName = "Mini fridge",
            itemCondition = ItemCondition.DAMAGED,
            description = "Door doesn't close",
            createdAt = Instant.parse("2026-11-20T03:00:00Z"),
            updatedAt = Instant.parse("2026-11-22T09:00:00Z"),
            status = MaintenanceStatus.COMPLETED,
            estimatedCost = 100_000,
            actualCost = 80_000,
            resolutionNotes = "Replaced the door seal",
        ),
    )
