package com.example.rentalapp.ui.tenant.maintenance

import app.cash.turbine.test
import com.example.rentalapp.data.model.MaintenanceRequest
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.data.repository.InMemoryMaintenanceRepository
import com.example.rentalapp.data.repository.MaintenanceRepository
import com.example.rentalapp.data.repository.TenantRoomRepository
import com.example.rentalapp.ui.maintenance.MaintenanceCost
import com.example.rentalapp.ui.maintenance.MaintenanceTotalCost
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TenantMaintenanceListViewModelTest {
    private val tenantRoom = FakeTenantRoomRepository("room-1")

    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `shows loading, then empty when the room has no requests`() = runTest {
        val maintenance = repository(request("other", roomId = "room-2"))

        viewModel(maintenance).uiState.test {
            assertEquals(TenantMaintenanceListUiState.Loading, awaitItem())
            assertEquals(TenantMaintenanceListUiState.Empty, awaitItem())
        }
    }

    @Test
    fun `lists only the requests of the tenant's room, newest first`() = runTest {
        val maintenance = repository(
            request("old", createdAt = 1),
            request("other room", roomId = "room-2", createdAt = 2),
            request("new", createdAt = 3)
        )

        assertEquals(listOf("new", "old"), content(maintenance).requests.map { it.id })
    }

    @Test
    fun `shows the actual cost, then the estimate, then nothing, and their total`() = runTest {
        val maintenance = repository(
            request("actual", estimatedCost = 100_000, actualCost = 80_000, createdAt = 3),
            request("estimate", estimatedCost = 50_000, createdAt = 2),
            request("unset", createdAt = 1)
        )

        val content = content(maintenance)

        assertEquals(
            listOf(
                MaintenanceCost(80_000, isEstimate = false),
                MaintenanceCost(50_000, isEstimate = true),
                null
            ),
            content.requests.map { it.cost }
        )
        assertEquals(
            MaintenanceTotalCost(130_000, includesEstimates = true, unspecifiedCount = 1),
            content.totalCost
        )
    }

    @Test
    fun `total is unset when no request has a cost`() = runTest {
        assertEquals(null, content(repository(request("a"))).totalCost)
    }

    @Test
    fun `shows the landlord's update to a request`() = runTest {
        val maintenance = repository(request("a", estimatedCost = 50_000))
        viewModel(maintenance).uiState.test {
            skipItems(2) // Loading, then the first list

            maintenance.updateRequest(
                id = "a",
                status = MaintenanceStatus.COMPLETED,
                actualCost = 40_000,
                resolutionNotes = "Replaced the switch"
            )

            val row = (awaitItem() as TenantMaintenanceListUiState.Content).requests.single()
            assertEquals(MaintenanceStatus.COMPLETED, row.status)
            assertEquals(MaintenanceCost(40_000, isEstimate = false), row.cost)
        }
    }

    @Test
    fun `a tenant without a room sees that no room is linked`() = runTest {
        tenantRoom.roomId.value = null

        viewModel(repository(request("a"))).uiState.test {
            assertEquals(TenantMaintenanceListUiState.Loading, awaitItem())
            assertEquals(TenantMaintenanceListUiState.NoLinkedRoom, awaitItem())
        }
    }

    @Test
    fun `switches to the new room's requests when the tenant's room changes`() = runTest {
        val maintenance = repository(request("a"), request("b", roomId = "room-2"))
        viewModel(maintenance).uiState.test {
            skipItems(2) // Loading, then room-1's list

            tenantRoom.roomId.value = "room-2"

            assertEquals(TenantMaintenanceListUiState.Loading, awaitItem())
            val content = awaitItem() as TenantMaintenanceListUiState.Content
            assertEquals(listOf("b"), content.requests.map { it.id })
        }
    }

    @Test
    fun `shows an error, and retry loads the list again`() = runTest {
        val maintenance = FailingMaintenanceRepository(repository(request("a")))
        maintenance.failure = IOException("no data")
        val viewModel = viewModel(maintenance)
        viewModel.uiState.test {
            assertEquals(TenantMaintenanceListUiState.Loading, awaitItem())
            assertEquals(TenantMaintenanceListUiState.Error, awaitItem())

            maintenance.failure = null
            viewModel.retry()

            assertEquals(TenantMaintenanceListUiState.Loading, awaitItem())
            val content = awaitItem() as TenantMaintenanceListUiState.Content
            assertEquals("a", content.requests.single().id)
        }
    }

    @Test
    fun `shows the error again when retry fails`() = runTest {
        val maintenance = FailingMaintenanceRepository(repository())
        maintenance.failure = IOException("no data")
        val viewModel = viewModel(maintenance)
        viewModel.uiState.test {
            skipItems(2) // Loading, Error

            viewModel.retry()

            assertEquals(TenantMaintenanceListUiState.Loading, awaitItem())
            assertEquals(TenantMaintenanceListUiState.Error, awaitItem())
        }
    }

    private fun viewModel(maintenance: MaintenanceRepository) =
        TenantMaintenanceListViewModel(maintenance, tenantRoom)

    private suspend fun content(
        maintenance: MaintenanceRepository
    ): TenantMaintenanceListUiState.Content {
        var content: TenantMaintenanceListUiState.Content? = null
        viewModel(maintenance).uiState.test {
            assertEquals(TenantMaintenanceListUiState.Loading, awaitItem())
            content = awaitItem() as TenantMaintenanceListUiState.Content
        }
        return checkNotNull(content)
    }

    private fun repository(vararg requests: MaintenanceRequest) =
        InMemoryMaintenanceRepository(initialRequests = requests.toList())

    private fun request(
        id: String,
        roomId: String = "room-1",
        estimatedCost: Long? = null,
        actualCost: Long? = null,
        createdAt: Long = 0
    ) = MaintenanceRequest(
        id = id,
        roomId = roomId,
        itemId = null,
        itemName = "Ceiling fan",
        itemCondition = null,
        description = "Makes a loud noise",
        createdAt = Instant.ofEpochSecond(createdAt),
        estimatedCost = estimatedCost,
        actualCost = actualCost
    )
}

private class FakeTenantRoomRepository(roomId: String?) : TenantRoomRepository {
    val roomId = MutableStateFlow(roomId)

    override fun observeTenantRoomId(): Flow<String?> = roomId
}

/** Fails each new collector of a room's requests while [failure] is set. */
private class FailingMaintenanceRepository(private val delegate: MaintenanceRepository) :
    MaintenanceRepository by delegate {
    var failure: Exception? = null

    override fun observeRequestsForRental(
        roomId: String,
        rentalId: String
    ): Flow<List<MaintenanceRequest>> = flow {
        failure?.let { throw it }
        emitAll(delegate.observeRequestsForRental(roomId, rentalId))
    }
}
