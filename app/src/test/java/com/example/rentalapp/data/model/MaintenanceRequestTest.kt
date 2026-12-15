package com.example.rentalapp.data.model

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class MaintenanceRequestTest {
    private val createdAt = Instant.parse("2026-12-01T00:00:00Z")
    private val request =
        MaintenanceRequest(
            id = "1",
            roomId = "room-a",
            itemId = null,
            itemName = "Other",
            itemCondition = null,
            description = "Leaking tap",
            createdAt = createdAt
        )
    private val newRequest =
        NewMaintenanceRequest(roomId = "room-a", itemName = "Other", description = "Leaking tap")

    @Test
    fun `request defaults to pending with null costs and notes`() {
        assertEquals(MaintenanceStatus.PENDING, request.status)
        assertNull(request.estimatedCost)
        assertNull(request.actualCost)
        assertNull(request.resolutionNotes)
        assertEquals(createdAt, request.updatedAt)
    }

    @Test
    fun `zero costs are kept as zero`() {
        val free = request.copy(estimatedCost = 0, actualCost = 0)

        assertEquals(0L, free.estimatedCost)
        assertEquals(0L, free.actualCost)
        assertEquals(0L, newRequest.copy(estimatedCost = 0).estimatedCost)
    }

    @Test
    fun `negative costs are rejected`() {
        assertRejected { request.copy(estimatedCost = -1) }
        assertRejected { request.copy(actualCost = -1) }
        assertRejected { newRequest.copy(estimatedCost = -1) }
    }

    @Test
    fun `blank required text is rejected`() {
        assertRejected { request.copy(id = " ") }
        assertRejected { request.copy(roomId = " ") }
        assertRejected { request.copy(itemName = " ") }
        assertRejected { request.copy(description = " ") }
        assertRejected { newRequest.copy(roomId = " ") }
        assertRejected { newRequest.copy(itemName = " ") }
        assertRejected { newRequest.copy(description = " ") }
    }

    private fun assertRejected(create: () -> Unit) {
        assertThrows(IllegalArgumentException::class.java) { create() }
    }
}
