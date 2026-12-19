package com.example.rentalapp.ui.landlord.maintenance

import app.cash.turbine.test
import com.example.rentalapp.data.model.MaintenanceRequest
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.data.model.NewMaintenanceRequest
import com.example.rentalapp.data.model.Outcome
import com.example.rentalapp.data.repository.MaintenanceRepository
import com.example.rentalapp.data.repository.RoomNumberRepository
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LandlordMaintenanceListViewModelTest {
    private val maintenance = FakeMaintenanceRepository()
    private val rooms = object : RoomNumberRepository {
        override fun observeRoomNumbers() = flowOf(mapOf("room-1" to "P.101", "room-2" to "P.202"))
    }

    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `shows loading, then empty when there are no requests`() = runTest {
        viewModel().uiState.test {
            assertEquals(LandlordMaintenanceListUiState.Loading, awaitItem())
            assertEquals(LandlordMaintenanceListUiState.Empty, awaitItem())
        }
    }

    @Test
    fun `lists the requests of all rooms in order, with their room number and status`() = runTest {
        maintenance.requests.value = listOf(
            request("a", roomId = "room-2"),
            request("b", roomId = "room-1", status = MaintenanceStatus.COMPLETED)
        )

        val rows = content().requests

        assertEquals(listOf("a", "b"), rows.map { it.id })
        assertEquals(listOf("P.202", "P.101"), rows.map { it.roomNumber })
        assertEquals(
            listOf(MaintenanceStatus.PENDING, MaintenanceStatus.COMPLETED),
            rows.map { it.status }
        )
    }

    @Test
    fun `a request in an unknown room is still listed`() = runTest {
        maintenance.requests.value = listOf(request("a", roomId = "deleted-room"))

        assertEquals(null, content().requests.single().roomNumber)
    }

    @Test
    fun `shows the actual cost, then the estimate, then nothing`() = runTest {
        maintenance.requests.value = listOf(
            request("actual", estimatedCost = 100_000, actualCost = 80_000),
            request("estimate", estimatedCost = 50_000),
            request("unset")
        )

        assertEquals(
            listOf(
                MaintenanceCost(80_000, isEstimate = false),
                MaintenanceCost(50_000, isEstimate = true),
                null
            ),
            content().requests.map { it.cost }
        )
    }

    @Test
    fun `total adds the shown costs and skips unset ones`() = runTest {
        maintenance.requests.value = listOf(
            request("actual", estimatedCost = 100_000, actualCost = 80_000),
            request("estimate", estimatedCost = 50_000),
            request("unset")
        )

        assertEquals(
            MaintenanceTotalCost(130_000, includesEstimates = true, unspecifiedCount = 1),
            content().totalCost
        )
    }

    @Test
    fun `total of actual costs only does not include estimates`() = runTest {
        maintenance.requests.value = listOf(
            request("a", estimatedCost = 100_000, actualCost = 80_000),
            request("b", actualCost = 20_000)
        )

        assertEquals(
            MaintenanceTotalCost(100_000, includesEstimates = false, unspecifiedCount = 0),
            content().totalCost
        )
    }

    @Test
    fun `total is unset when no request has a cost`() = runTest {
        maintenance.requests.value = listOf(request("a"), request("b"))

        assertEquals(null, content().totalCost)
    }

    @Test
    fun `an actual cost of 0 is a cost, not an unset one`() = runTest {
        maintenance.requests.value = listOf(request("a", estimatedCost = 50_000, actualCost = 0))

        val content = content()

        assertEquals(MaintenanceCost(0, isEstimate = false), content.requests.single().cost)
        assertEquals(0L, content.totalCost?.amount)
    }

    @Test
    fun `updates when a request changes`() = runTest {
        maintenance.requests.value = listOf(request("a"))
        viewModel().uiState.test {
            skipItems(2) // Loading, then the first list

            maintenance.requests.value = listOf(request("a", status = MaintenanceStatus.COMPLETED))

            val content = awaitItem() as LandlordMaintenanceListUiState.Content
            assertEquals(MaintenanceStatus.COMPLETED, content.requests.single().status)
        }
    }

    @Test
    fun `shows an error, and retry loads the list again`() = runTest {
        maintenance.failure = IOException("no data")
        maintenance.requests.value = listOf(request("a"))
        val viewModel = viewModel()
        viewModel.uiState.test {
            assertEquals(LandlordMaintenanceListUiState.Loading, awaitItem())
            assertEquals(LandlordMaintenanceListUiState.Error, awaitItem())

            maintenance.failure = null
            viewModel.retry()

            assertEquals(LandlordMaintenanceListUiState.Loading, awaitItem())
            val content = awaitItem() as LandlordMaintenanceListUiState.Content
            assertEquals("a", content.requests.single().id)
        }
    }

    @Test
    fun `shows the error again when retry fails`() = runTest {
        maintenance.failure = IOException("no data")
        val viewModel = viewModel()
        viewModel.uiState.test {
            skipItems(2) // Loading, Error

            viewModel.retry()

            assertEquals(LandlordMaintenanceListUiState.Loading, awaitItem())
            assertEquals(LandlordMaintenanceListUiState.Error, awaitItem())
        }
    }

    private fun viewModel() = LandlordMaintenanceListViewModel(maintenance, rooms)

    private suspend fun content(): LandlordMaintenanceListUiState.Content {
        var content: LandlordMaintenanceListUiState.Content? = null
        viewModel().uiState.test {
            assertEquals(LandlordMaintenanceListUiState.Loading, awaitItem())
            content = awaitItem() as LandlordMaintenanceListUiState.Content
        }
        return checkNotNull(content)
    }

    private fun request(
        id: String,
        roomId: String = "room-1",
        status: MaintenanceStatus = MaintenanceStatus.PENDING,
        estimatedCost: Long? = null,
        actualCost: Long? = null
    ) = MaintenanceRequest(
        id = id,
        roomId = roomId,
        itemId = null,
        itemName = "Ceiling fan",
        itemCondition = null,
        description = "Makes a loud noise",
        createdAt = Instant.EPOCH,
        status = status,
        estimatedCost = estimatedCost,
        actualCost = actualCost
    )
}

private class FakeMaintenanceRepository : MaintenanceRepository {
    val requests = MutableStateFlow(emptyList<MaintenanceRequest>())

    /** Thrown to each new collector while it is set. */
    var failure: Exception? = null

    override fun observeRequests(): Flow<List<MaintenanceRequest>> = flow {
        failure?.let { throw it }
        emitAll(requests)
    }

    override fun observeRequestsForRoom(roomId: String) = error("not used by the list")

    override suspend fun getRequest(id: String) = error("not used by the list")

    override suspend fun addRequest(
        newRequest: NewMaintenanceRequest
    ): Outcome<MaintenanceRequest> = error("not used by the list")

    override suspend fun updateRequest(
        id: String,
        status: MaintenanceStatus,
        actualCost: Long?,
        resolutionNotes: String?
    ): Outcome<MaintenanceRequest> = error("not used by the list")
}
