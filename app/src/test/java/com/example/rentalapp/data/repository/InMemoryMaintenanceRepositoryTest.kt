package com.example.rentalapp.data.repository

import com.example.rentalapp.data.model.DataError
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.data.model.MaintenanceRequest
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.data.model.NewMaintenanceRequest
import com.example.rentalapp.data.model.Outcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class InMemoryMaintenanceRepositoryTest {
    private val older = request(id = "older", roomId = "room-a", createdAt = "2026-12-01T00:00:00Z")
    private val newer = request(id = "newer", roomId = "room-b", createdAt = "2026-12-02T00:00:00Z")
    private val now = Instant.parse("2026-12-10T00:00:00Z")
    private var nextId = 1
    private val repository =
        InMemoryMaintenanceRepository(
            clock = Clock.fixed(now, ZoneOffset.UTC),
            generateId = { "new-${nextId++}" },
            initialRequests = listOf(older, newer),
        )

    @Test
    fun `all requests are listed newest first`() =
        runTest {
            assertEquals(listOf(newer, older), repository.observeRequests().first())
        }

    @Test
    fun `only the room's requests are listed`() =
        runTest {
            assertEquals(listOf(older), repository.observeRequestsForRoom("room-a").first())
            assertEquals(emptyList<MaintenanceRequest>(), repository.observeRequestsForRoom("room-c").first())
        }

    @Test
    fun `get returns the request with that id`() =
        runTest {
            assertEquals(Outcome.Success(older), repository.getRequest("older"))
        }

    @Test
    fun `get reports a missing id`() =
        runTest {
            assertEquals(Outcome.Failure(DataError.NOT_FOUND), repository.getRequest("missing"))
        }

    @Test
    fun `added request is pending and keeps what was reported`() =
        runTest {
            val added =
                repository.addRequest(
                    NewMaintenanceRequest(
                        roomId = "room-a",
                        itemName = "Ceiling fan",
                        description = "Too loud",
                        itemId = "item-1",
                        itemCondition = ItemCondition.DAMAGED,
                        estimatedCost = 50_000,
                    ),
                )

            val expected =
                MaintenanceRequest(
                    id = "new-1",
                    roomId = "room-a",
                    itemId = "item-1",
                    itemName = "Ceiling fan",
                    itemCondition = ItemCondition.DAMAGED,
                    description = "Too loud",
                    createdAt = now,
                    updatedAt = now,
                    status = MaintenanceStatus.PENDING,
                    estimatedCost = 50_000,
                    actualCost = null,
                    resolutionNotes = null,
                )
            assertEquals(Outcome.Success(expected), added)
            assertEquals(listOf(expected, newer, older), repository.observeRequests().first())
            assertEquals(listOf(expected, older), repository.observeRequestsForRoom("room-a").first())
        }

    @Test
    fun `requests added at the same time are listed last added first`() =
        runTest {
            repeat(2) { repository.addRequest(NewMaintenanceRequest("room-c", "Other", "Leaking tap")) }

            val ids = repository.observeRequestsForRoom("room-c").first().map { it.id }

            assertEquals(listOf("new-2", "new-1"), ids)
        }

    @Test
    fun `update replaces the resolution and the updated time only`() =
        runTest {
            val updated = repository.updateRequest("older", MaintenanceStatus.COMPLETED, 80_000, "Replaced the cord")

            val expected =
                older.copy(
                    status = MaintenanceStatus.COMPLETED,
                    actualCost = 80_000,
                    resolutionNotes = "Replaced the cord",
                    updatedAt = now,
                )
            assertEquals(Outcome.Success(expected), updated)
            assertEquals(listOf(newer, expected), repository.observeRequests().first())
        }

    @Test
    fun `update without a cost or notes clears them`() =
        runTest {
            repository.updateRequest("older", MaintenanceStatus.COMPLETED, 0, "Done")
            assertEquals(0L, storedRequest("older").actualCost)

            repository.updateRequest("older", MaintenanceStatus.PENDING, null, " ")

            assertEquals(older.copy(updatedAt = now), storedRequest("older"))
        }

    @Test
    fun `update reports a missing id and changes nothing`() =
        runTest {
            val result = repository.updateRequest("missing", MaintenanceStatus.COMPLETED, 1_000, null)

            assertEquals(Outcome.Failure(DataError.NOT_FOUND), result)
            assertEquals(listOf(newer, older), repository.observeRequests().first())
        }

    @Test
    fun `negative actual cost is rejected even for a missing id`() {
        assertThrows(IllegalArgumentException::class.java) {
            runTest { repository.updateRequest("missing", MaintenanceStatus.COMPLETED, -1, null) }
        }
    }

    @Test
    fun `open observers receive added and updated requests`() =
        runTest {
            val all = mutableListOf<List<MaintenanceRequest>>()
            val room = mutableListOf<List<MaintenanceRequest>>()
            backgroundScope.launch { repository.observeRequests().toList(all) }
            backgroundScope.launch { repository.observeRequestsForRoom("room-a").toList(room) }
            runCurrent()

            repository.addRequest(NewMaintenanceRequest("room-a", "Other", "Leaking tap"))
            runCurrent()
            val added = storedRequest("new-1")
            repository.updateRequest("new-1", MaintenanceStatus.COMPLETED, 1_000, null)
            runCurrent()
            val completed = storedRequest("new-1")

            assertEquals(listOf(listOf(newer, older), listOf(added, newer, older), listOf(completed, newer, older)), all)
            assertEquals(listOf(listOf(older), listOf(added, older), listOf(completed, older)), room)
        }

    @Test
    fun `requests added at the same time from several threads are all kept`() =
        runTest {
            val repository = InMemoryMaintenanceRepository(initialRequests = emptyList())

            withContext(Dispatchers.Default) {
                repeat(1_000) {
                    launch { repository.addRequest(NewMaintenanceRequest("room-a", "Other", "Leaking tap")) }
                }
            }

            assertEquals(1_000, repository.observeRequests().first().size)
        }

    @Test
    fun `room observer receives its own changes and ignores other rooms`() =
        runTest {
            val emissions = mutableListOf<List<MaintenanceRequest>>()
            backgroundScope.launch { repository.observeRequestsForRoom("room-a").toList(emissions) }
            runCurrent()

            repository.updateRequest("newer", MaintenanceStatus.COMPLETED, null, null)
            runCurrent()
            assertEquals(listOf(listOf(older)), emissions)

            repository.updateRequest("older", MaintenanceStatus.COMPLETED, null, null)
            runCurrent()
            assertEquals(2, emissions.size)
            assertEquals(MaintenanceStatus.COMPLETED, emissions.last().single().status)
        }

    @Test
    fun `default repository starts with samples including one without a cost`() =
        runTest {
            val samples = InMemoryMaintenanceRepository().observeRequests().first()

            assertEquals(samples.size, samples.distinctBy { it.id }.size)
            assertEquals(MaintenanceStatus.entries.toSet(), samples.map { it.status }.toSet())
            assertTrue(samples.any { it.estimatedCost == null && it.actualCost == null })
        }

    private suspend fun storedRequest(id: String): MaintenanceRequest =
        (repository.getRequest(id) as Outcome.Success).value

    private fun request(
        id: String,
        roomId: String,
        createdAt: String,
    ) = MaintenanceRequest(
        id = id,
        roomId = roomId,
        itemId = null,
        itemName = "Other",
        itemCondition = null,
        description = "Leaking tap",
        createdAt = Instant.parse(createdAt),
    )
}
