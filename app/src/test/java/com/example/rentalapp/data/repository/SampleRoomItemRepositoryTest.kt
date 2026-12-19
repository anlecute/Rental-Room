package com.example.rentalapp.data.repository

import com.example.rentalapp.data.model.RoomItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SampleRoomItemRepositoryTest {
    private val repository = SampleRoomItemRepository()

    @Test
    fun `every sample room has its own items`() = runTest {
        val rooms = SampleRoomNumberRepository().observeRoomNumbers().first().keys

        val itemsByRoom = rooms.map { repository.observeItemsForRoom(it).first() }

        assertTrue(itemsByRoom.all { it.isNotEmpty() })
        val ids = itemsByRoom.flatten().map { it.id }
        assertEquals(ids.distinct(), ids)
    }

    @Test
    fun `an unknown room has no items`() = runTest {
        assertEquals(emptyList<RoomItem>(), repository.observeItemsForRoom("missing").first())
    }
}
