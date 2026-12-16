package com.example.rentalapp.ui.landlord.maintenance

import androidx.lifecycle.SavedStateHandle
import com.example.rentalapp.data.model.DataError
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.data.model.MaintenanceRequest
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.data.model.Outcome
import com.example.rentalapp.data.repository.InMemoryMaintenanceRepository
import com.example.rentalapp.data.repository.MaintenanceRepository
import com.example.rentalapp.data.repository.RoomNumberRepository
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MaintenanceDetailsViewModelTest {
    private val repository =
        ControllableMaintenanceRepository(
            InMemoryMaintenanceRepository(initialRequests = listOf(stored))
        )
    private var roomFailure: Exception? = null
    private val rooms = object : RoomNumberRepository {
        override fun observeRoomNumbers() = flow {
            roomFailure?.let { throw it }
            emit(mapOf("room-1" to "P.101"))
        }
    }

    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `shows loading, then the request and its stored resolution`() = runTest {
        val viewModel = viewModel()
        assertEquals(MaintenanceDetailsUiState.Loading, viewModel.uiState.value)

        advanceUntilIdle()

        assertEquals(
            MaintenanceDetailsUiState.Content(
                request = MaintenanceRequestInfoUi(
                    roomNumber = "P.101",
                    itemName = "Ceiling fan",
                    itemCondition = ItemCondition.DAMAGED,
                    description = "Makes a loud noise",
                    estimatedCost = 50_000,
                    createdAt = Instant.EPOCH
                ),
                savedForm = MaintenanceUpdateForm(MaintenanceStatus.PENDING, "", "")
            ),
            viewModel.uiState.value
        )
        assertFalse(viewModel.content.hasUnsavedChanges)
    }

    @Test
    fun `a request that does not exist is not found`() = runTest {
        val viewModel = viewModel(requestId = "missing")
        advanceUntilIdle()

        assertEquals(MaintenanceDetailsUiState.NotFound, viewModel.uiState.value)
    }

    @Test
    fun `a request in an unknown room has no room number`() = runTest {
        val elsewhere = stored.copy(roomId = "deleted-room")
        val viewModel = MaintenanceDetailsViewModel(
            elsewhere.id,
            SavedStateHandle(),
            InMemoryMaintenanceRepository(initialRequests = listOf(elsewhere)),
            rooms
        )
        advanceUntilIdle()

        assertEquals(null, viewModel.content.request.roomNumber)
    }

    @Test
    fun `shows an error, and retry loads the request again`() = runTest {
        roomFailure = IOException("no data")
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(MaintenanceDetailsUiState.Error, viewModel.uiState.value)

        roomFailure = null
        viewModel.retry()
        assertEquals(MaintenanceDetailsUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()

        assertEquals("P.101", viewModel.content.request.roomNumber)
    }

    @Test
    fun `retry does not reload over edits`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.changeResolutionNotes("New blades")

        viewModel.retry()
        advanceUntilIdle()

        assertEquals("New blades", viewModel.content.form.resolutionNotes)
    }

    @Test
    fun `an edit is an unsaved change until it is undone`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.changeStatus(MaintenanceStatus.COMPLETED)
        assertTrue(viewModel.content.hasUnsavedChanges)

        viewModel.changeStatus(MaintenanceStatus.PENDING)
        assertFalse(viewModel.content.hasUnsavedChanges)
    }

    @Test
    fun `update stores the status, cost and notes for every observer`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.changeStatus(MaintenanceStatus.COMPLETED)
        viewModel.changeActualCost(" 80000 ")
        viewModel.changeResolutionNotes(" New blades ")

        viewModel.updateRequest()
        assertTrue(viewModel.content.isSaving)
        advanceUntilIdle()

        assertTrue(viewModel.content.isSaved)
        assertFalse(viewModel.content.isSaving)
        assertFalse(viewModel.content.hasUnsavedChanges)
        val forLandlord = repository.observeRequests().first().single()
        val forTenant = repository.observeRequestsForRoom("room-1").first().single()
        assertEquals(MaintenanceStatus.COMPLETED, forLandlord.status)
        assertEquals(80_000L, forLandlord.actualCost)
        assertEquals("New blades", forLandlord.resolutionNotes)
        assertEquals(forLandlord, forTenant)
    }

    @Test
    fun `an empty cost is stored as not specified`() = runTest {
        assertEquals(null, storedCostAfterEntering("  "))
    }

    @Test
    fun `a cost of 0 is stored as 0`() = runTest {
        assertEquals(0L, storedCostAfterEntering("0"))
    }

    @Test
    fun `the largest amount is stored exactly`() = runTest {
        assertEquals(Long.MAX_VALUE, storedCostAfterEntering("9223372036854775807"))
    }

    @Test
    fun `an invalid cost is reported and nothing is saved`() = runTest {
        listOf("-1", "abc", "80.000", "80,000", "1.5", "9223372036854775808").forEach { cost ->
            val viewModel = loadedViewModel()
            viewModel.changeActualCost(cost)

            viewModel.updateRequest()
            advanceUntilIdle()

            assertTrue(cost, viewModel.content.isActualCostInvalid)
            assertEquals(cost, viewModel.content.form.actualCost)
            assertFalse(cost, viewModel.content.isSaved)
        }
        assertEquals(0, repository.updateCalls)
    }

    @Test
    fun `editing the cost clears its error`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.changeActualCost("-1")
        viewModel.updateRequest()

        viewModel.changeActualCost("1")

        assertFalse(viewModel.content.isActualCostInvalid)
    }

    @Test
    fun `a failed save keeps the input, and saving again can succeed`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.changeActualCost("80000")
        viewModel.changeResolutionNotes("New blades")
        repository.updateFailure = DataError.NOT_FOUND

        viewModel.updateRequest()
        advanceUntilIdle()

        assertEquals(DataError.NOT_FOUND, viewModel.content.saveError)
        assertFalse(viewModel.content.isSaving)
        assertEquals(
            MaintenanceUpdateForm(MaintenanceStatus.PENDING, "80000", "New blades"),
            viewModel.content.form
        )
        assertTrue(viewModel.content.hasUnsavedChanges)

        repository.updateFailure = null
        viewModel.updateRequest()
        assertEquals(null, viewModel.content.saveError)
        advanceUntilIdle()

        assertTrue(viewModel.content.isSaved)
    }

    @Test
    fun `a second update and edits are ignored while saving`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.changeActualCost("80000")
        val gate = CompletableDeferred<Unit>()
        repository.updateGate = gate

        viewModel.updateRequest()
        viewModel.updateRequest()
        viewModel.changeActualCost("1")
        advanceUntilIdle()

        assertTrue(viewModel.content.isSaving)
        assertEquals("80000", viewModel.content.form.actualCost)

        gate.complete(Unit)
        advanceUntilIdle()
        viewModel.updateRequest()
        advanceUntilIdle()

        assertTrue(viewModel.content.isSaved)
        assertEquals(1, repository.updateCalls)
    }

    @Test
    fun `edits come back after the process is recreated`() = runTest {
        val savedState = SavedStateHandle()
        val viewModel = viewModel(savedState = savedState)
        advanceUntilIdle()
        viewModel.changeStatus(MaintenanceStatus.COMPLETED)
        viewModel.changeActualCost("80000")
        viewModel.changeResolutionNotes("New blades")

        val recreated = viewModel(savedState = savedState)
        advanceUntilIdle()

        assertEquals(
            MaintenanceUpdateForm(MaintenanceStatus.COMPLETED, "80000", "New blades"),
            recreated.content.form
        )
        assertEquals(
            MaintenanceUpdateForm(MaintenanceStatus.PENDING, "", ""),
            recreated.content.savedForm
        )
        assertTrue(recreated.content.hasUnsavedChanges)
    }

    private fun viewModel(
        requestId: String = stored.id,
        savedState: SavedStateHandle = SavedStateHandle()
    ) = MaintenanceDetailsViewModel(requestId, savedState, repository, rooms)

    private fun TestScope.loadedViewModel() = viewModel().also { advanceUntilIdle() }

    private suspend fun TestScope.storedCostAfterEntering(cost: String): Long? {
        repository.updateRequest(stored.id, MaintenanceStatus.PENDING, 5, null)
        val viewModel = loadedViewModel()
        viewModel.changeActualCost(cost)
        viewModel.updateRequest()
        advanceUntilIdle()
        assertTrue(viewModel.content.isSaved)
        return repository.observeRequests().first().single().actualCost
    }

    private val MaintenanceDetailsViewModel.content
        get() = uiState.value as MaintenanceDetailsUiState.Content
}

private val stored = MaintenanceRequest(
    id = "fan",
    roomId = "room-1",
    itemId = null,
    itemName = "Ceiling fan",
    itemCondition = ItemCondition.DAMAGED,
    description = "Makes a loud noise",
    createdAt = Instant.EPOCH,
    estimatedCost = 50_000
)

/** Stores requests like the app does, and can delay or fail an update. */
private class ControllableMaintenanceRepository(private val delegate: MaintenanceRepository) :
    MaintenanceRepository by delegate {
    var updateCalls = 0
    var updateFailure: DataError? = null
    var updateGate: CompletableDeferred<Unit>? = null

    override suspend fun updateRequest(
        id: String,
        status: MaintenanceStatus,
        actualCost: Long?,
        resolutionNotes: String?
    ): Outcome<MaintenanceRequest> {
        updateCalls++
        updateGate?.await()
        updateFailure?.let { return Outcome.Failure(it) }
        return delegate.updateRequest(id, status, actualCost, resolutionNotes)
    }
}
