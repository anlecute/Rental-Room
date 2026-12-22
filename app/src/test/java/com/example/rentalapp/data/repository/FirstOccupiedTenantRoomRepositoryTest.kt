package com.example.rentalapp.data.repository

import app.cash.turbine.test
import com.example.rentalapp.ui.landlord.rooms.RoomUiModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class FirstOccupiedTenantRoomRepositoryTest {
    private val snapshots = MutableStateFlow<RentalSnapshot?>(null)
    private val repository = FirstOccupiedTenantRoomRepository(snapshots.filterNotNull())

    @Test
    fun `links the occupied room with the lowest number`() = runTest {
        snapshots.value = snapshot(
            room("vacant", "P.101", tenant = null),
            room("second", "P.202", tenant = "Binh"),
            room("first", "P.102", tenant = "An")
        )

        repository.observeTenantRoomId().test {
            assertEquals("first", awaitItem())
        }
    }

    @Test
    fun `compares room numbers as text`() = runTest {
        snapshots.value = snapshot(room("nine", "P.9", "An"), room("ten", "P.10", "Binh"))

        repository.observeTenantRoomId().test {
            assertEquals("ten", awaitItem())
        }
    }

    @Test
    fun `links no room when every room is vacant`() = runTest {
        snapshots.value = snapshot(room("vacant", "P.101", tenant = null))

        repository.observeTenantRoomId().test {
            assertEquals(null, awaitItem())
        }
    }

    @Test
    fun `follows check-out, and ignores changes that keep the same room`() = runTest {
        snapshots.value = snapshot(room("a", "P.101", "An"), room("b", "P.102", "Binh"))
        repository.observeTenantRoomId().test {
            assertEquals("a", awaitItem())

            snapshots.value = snapshot(
                room("a", "P.101", "An", rent = 4_000_000),
                room("b", "P.102", "Binh")
            )
            expectNoEvents()

            snapshots.value = snapshot(room("a", "P.101", null), room("b", "P.102", "Binh"))
            assertEquals("b", awaitItem())
        }
    }

    private fun room(id: String, number: String, tenant: String?, rent: Long = 3_000_000) =
        RoomUiModel(number = number, floor = 1, monthlyRent = rent, tenant = tenant, id = id)

    private fun snapshot(vararg rooms: RoomUiModel) = RentalSnapshot(
        rooms = rooms.toList(),
        rentals = emptyList(),
        inventory = emptyMap(),
        readings = emptyMap(),
        bills = emptyList(),
        repairs = emptyList(),
        receipts = emptyMap(),
        tariffs = emptyMap()
    )
}
