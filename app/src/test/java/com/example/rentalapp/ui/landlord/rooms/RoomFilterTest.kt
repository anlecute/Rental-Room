package com.example.rentalapp.ui.landlord.rooms

import org.junit.Assert.assertEquals
import org.junit.Test

class RoomFilterTest {
    private val occupied = RoomUiModel("P.101", floor = 1, monthlyRent = 3_000_000, tenant = "An")
    private val vacant = RoomUiModel("P.102", floor = 1, monthlyRent = 3_000_000)
    private val rooms = listOf(occupied, vacant)

    @Test
    fun `each filter keeps only its rooms`() {
        assertEquals(rooms, rooms.filter(RoomFilter.ALL::matches))
        assertEquals(listOf(occupied), rooms.filter(RoomFilter.OCCUPIED::matches))
        assertEquals(listOf(vacant), rooms.filter(RoomFilter.VACANT::matches))
    }
}
