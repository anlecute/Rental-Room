package com.example.rentalapp.data.repository

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SampleRoomNumberRepositoryTest {
    @Test
    fun `every sample request has a room number`() = runTest {
        val roomNumbers = SampleRoomNumberRepository().observeRoomNumbers().first()

        val missing = sampleMaintenanceRequests().map { it.roomId } - roomNumbers.keys

        assertEquals(emptyList<String>(), missing)
        assertEquals("P.203", roomNumbers["room-203"])
    }
}
