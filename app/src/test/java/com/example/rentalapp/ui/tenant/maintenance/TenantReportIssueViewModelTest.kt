package com.example.rentalapp.ui.tenant.maintenance

import androidx.lifecycle.SavedStateHandle
import com.example.rentalapp.data.model.DataError
import com.example.rentalapp.data.model.MaintenanceRequest
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.data.model.NewMaintenanceRequest
import com.example.rentalapp.data.model.Outcome
import com.example.rentalapp.data.model.RoomItem
import com.example.rentalapp.data.repository.InMemoryMaintenanceRepository
import com.example.rentalapp.data.repository.MaintenanceRepository
import com.example.rentalapp.data.repository.RoomItemRepository
import com.example.rentalapp.data.repository.RoomNumberRepository
import com.example.rentalapp.data.repository.TenantRoomRepository
import com.example.rentalapp.ui.maintenance.ReportedItem
import com.example.rentalapp.ui.maintenance.RoomItemsUi
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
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
class TenantReportIssueViewModelTest {
    private val repository = ControllableReportRepository(
        InMemoryMaintenanceRepository(
            clock = Clock.fixed(now, ZoneOffset.UTC),
            generateId = { "new-request" },
            initialRequests = emptyList()
        )
    )
    private val tenantRoomId = MutableStateFlow<String?>("room-1")
    private var roomFailure: Exception? = null
    private val tenantRooms = object : TenantRoomRepository {
        override fun observeTenantRoomId(): Flow<String?> = tenantRoomId
    }
    private val roomNumbers = MutableStateFlow(mapOf("room-1" to "P.101", "room-2" to "P.102"))
    private val rooms = object : RoomNumberRepository {
        override fun observeRoomNumbers(): Flow<Map<String, String>> =
            roomNumbers.onEach { roomFailure?.let { failure -> throw failure } }
    }
    private var itemFailure: Exception? = null
    private val itemGates = mutableMapOf<String, CompletableDeferred<Unit>>()
    private val items = object : RoomItemRepository {
        override fun observeItemsForRoom(roomId: String) = flow {
            itemGates[roomId]?.await()
            itemFailure?.let { throw it }
            emit(if (roomId == "room-1") listOf(fan, key) else listOf(cooker))
        }
    }

    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `shows loading, then an empty form for the Tenant's room and its items`() = runTest {
        val viewModel = viewModel()
        assertEquals(TenantReportIssueUiState.Loading, viewModel.uiState.value)

        advanceUntilIdle()

        assertEquals(
            TenantReportIssueUiState.Content(
                room = TenantRoomUi("room-1", "P.101"),
                items = RoomItemsUi.Loaded(listOf(fan, key))
            ),
            viewModel.uiState.value
        )
        assertFalse(viewModel.content.hasUnsavedChanges)
    }

    @Test
    fun `a room without a number is still the Tenant's room`() = runTest {
        roomNumbers.value = emptyMap()

        assertEquals(TenantRoomUi("room-1", null), loadedViewModel().content.room)
    }

    @Test
    fun `without a linked room there is nothing to report`() = runTest {
        tenantRoomId.value = null

        assertEquals(TenantReportIssueUiState.NoLinkedRoom, loadedViewModel().uiState.value)
    }

    @Test
    fun `shows an error, and retry loads the room again`() = runTest {
        roomFailure = IOException("no data")
        val viewModel = loadedViewModel()
        assertEquals(TenantReportIssueUiState.Error, viewModel.uiState.value)

        roomFailure = null
        viewModel.retry()
        assertEquals(TenantReportIssueUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()

        assertEquals(TenantRoomUi("room-1", "P.101"), viewModel.content.room)
    }

    @Test
    fun `input entered before an error comes back after retry`() = runTest {
        val viewModel = filledViewModel()
        roomFailure = IOException("no data")
        roomNumbers.value = roomNumbers.value + ("room-3" to "P.103")
        advanceUntilIdle()
        assertEquals(TenantReportIssueUiState.Error, viewModel.uiState.value)

        roomFailure = null
        viewModel.retry()
        advanceUntilIdle()

        assertEquals(validForm, viewModel.content.form)
    }

    @Test
    fun `items that fail to load can be retried without losing input`() = runTest {
        itemFailure = IOException("no data")
        val viewModel = loadedViewModel()
        viewModel.edit { copy(description = "Broken") }
        assertEquals(RoomItemsUi.Error, viewModel.content.items)

        itemFailure = null
        viewModel.retryItems()
        assertEquals(RoomItemsUi.Loading, viewModel.content.items)
        advanceUntilIdle()

        assertEquals(RoomItemsUi.Loaded(listOf(fan, key)), viewModel.content.items)
        assertEquals("Broken", viewModel.content.form.description)
    }

    @Test
    fun `another room clears the item and keeps the rest`() = runTest {
        val viewModel = filledViewModel()

        tenantRoomId.value = "room-2"
        advanceUntilIdle()

        assertEquals(TenantRoomUi("room-2", "P.102"), viewModel.content.room)
        assertEquals(validForm.copy(item = null), viewModel.content.form)
        assertEquals(RoomItemsUi.Loaded(listOf(cooker)), viewModel.content.items)
    }

    @Test
    fun `a new room number keeps the input`() = runTest {
        val viewModel = filledViewModel()

        roomNumbers.value = mapOf("room-1" to "P.111")
        advanceUntilIdle()

        assertEquals(TenantRoomUi("room-1", "P.111"), viewModel.content.room)
        assertEquals(validForm, viewModel.content.form)
    }

    @Test
    fun `slow items of an earlier room do not replace those of the current one`() = runTest {
        val gate = CompletableDeferred<Unit>()
        itemGates["room-1"] = gate
        val viewModel = loadedViewModel()

        tenantRoomId.value = "room-2"
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(RoomItemsUi.Loaded(listOf(cooker)), viewModel.content.items)
    }

    @Test
    fun `losing the room shows that there is no room`() = runTest {
        val viewModel = filledViewModel()

        tenantRoomId.value = null
        advanceUntilIdle()

        assertEquals(TenantReportIssueUiState.NoLinkedRoom, viewModel.uiState.value)
    }

    @Test
    fun `submitting stores a pending request for the Tenant's room`() = runTest {
        val viewModel = filledViewModel()
        viewModel.edit { copy(description = " Makes noise ") }

        viewModel.submitRequest()
        assertTrue(viewModel.content.isSaving)
        advanceUntilIdle()

        assertTrue(viewModel.content.isSaved)
        assertFalse(viewModel.content.isSaving)
        assertFalse(viewModel.content.hasUnsavedChanges)
        val expected = MaintenanceRequest(
            id = "new-request",
            roomId = "room-1",
            itemId = fan.id,
            itemName = fan.name,
            itemCondition = null,
            description = "Makes noise",
            createdAt = now,
            status = MaintenanceStatus.PENDING,
            estimatedCost = null
        )
        assertEquals(listOf(expected), repository.observeRequests().first())
        assertEquals(listOf(expected), repository.observeRequestsForRoom("room-1").first())
    }

    @Test
    fun `another item is stored under its entered name`() = runTest {
        val viewModel = filledViewModel()
        viewModel.edit { copy(item = ReportedItem.Other, otherItemName = " Window latch ") }

        viewModel.submitRequest()
        advanceUntilIdle()

        val saved = repository.observeRequests().first().single()
        assertEquals(null, saved.itemId)
        assertEquals("Window latch", saved.itemName)
    }

    @Test
    fun `an empty form reports every required field and saves nothing`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.submitRequest()
        viewModel.submitRequest()
        advanceUntilIdle()

        assertEquals(
            setOf(TenantReportIssueField.ITEM, TenantReportIssueField.DESCRIPTION),
            viewModel.content.invalidFields
        )
        assertEquals(2, viewModel.content.rejectedSaves)
        assertEquals(0, repository.addCalls)
    }

    @Test
    fun `blank text does not count as entered`() = runTest {
        val viewModel = filledViewModel()
        viewModel.edit {
            copy(item = ReportedItem.Other, otherItemName = "  ", description = " \n ")
        }

        viewModel.submitRequest()

        assertEquals(
            setOf(TenantReportIssueField.OTHER_ITEM_NAME, TenantReportIssueField.DESCRIPTION),
            viewModel.content.invalidFields
        )
        assertEquals(0, repository.addCalls)
    }

    @Test
    fun `an error goes away once its field is valid, and the others stay`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.submitRequest()

        viewModel.edit { copy(description = "Broken") }

        assertEquals(setOf(TenantReportIssueField.ITEM), viewModel.content.invalidFields)
    }

    @Test
    fun `a failed submit keeps the input, and submitting again can succeed`() = runTest {
        val viewModel = filledViewModel()
        repository.addFailure = DataError.NOT_FOUND

        viewModel.submitRequest()
        advanceUntilIdle()

        assertEquals(DataError.NOT_FOUND, viewModel.content.saveError)
        assertFalse(viewModel.content.isSaving)
        assertEquals(validForm, viewModel.content.form)
        assertTrue(viewModel.content.hasUnsavedChanges)

        repository.addFailure = null
        viewModel.submitRequest()
        assertEquals(null, viewModel.content.saveError)
        advanceUntilIdle()

        assertTrue(viewModel.content.isSaved)
    }

    @Test
    fun `a second submit, edits and room changes are ignored while saving`() = runTest {
        val viewModel = filledViewModel()
        val gate = CompletableDeferred<Unit>()
        repository.addGate = gate

        viewModel.submitRequest()
        viewModel.submitRequest()
        viewModel.edit { copy(description = "Changed") }
        tenantRoomId.value = "room-2"
        advanceUntilIdle()

        assertTrue(viewModel.content.isSaving)
        assertEquals(validForm, viewModel.content.form)
        assertEquals("room-1", viewModel.content.room.id)

        gate.complete(Unit)
        advanceUntilIdle()
        viewModel.submitRequest()
        advanceUntilIdle()

        assertTrue(viewModel.content.isSaved)
        assertEquals(1, repository.addCalls)
        assertEquals("room-1", repository.observeRequests().first().single().roomId)
    }

    @Test
    fun `input comes back after the process is recreated`() = runTest {
        listOf(
            validForm,
            validForm.copy(item = ReportedItem.Other, otherItemName = "Window latch")
        ).forEach { form ->
            val savedState = SavedStateHandle()
            val viewModel = viewModel(savedState)
            advanceUntilIdle()
            viewModel.changeForm(form)

            val recreated = viewModel(savedState)
            advanceUntilIdle()

            assertEquals(form, recreated.content.form)
        }
    }

    @Test
    fun `a restored item of another room has to be chosen again`() = runTest {
        val savedState = SavedStateHandle()
        val viewModel = viewModel(savedState)
        advanceUntilIdle()
        viewModel.changeForm(validForm)

        tenantRoomId.value = "room-2"
        val recreated = viewModel(savedState)
        advanceUntilIdle()

        assertEquals(validForm.copy(item = null), recreated.content.form)
    }

    private fun viewModel(savedState: SavedStateHandle = SavedStateHandle()) =
        TenantReportIssueViewModel(savedState, repository, tenantRooms, rooms, items)

    private fun TestScope.loadedViewModel() = viewModel().also { advanceUntilIdle() }

    private fun TestScope.filledViewModel() = loadedViewModel().also { it.changeForm(validForm) }

    private fun TenantReportIssueViewModel.edit(
        change: TenantReportIssueForm.() -> TenantReportIssueForm
    ) = changeForm(content.form.change())

    private val TenantReportIssueViewModel.content
        get() = uiState.value as TenantReportIssueUiState.Content
}

private val now = Instant.parse("2026-12-20T03:00:00Z")
private val fan = RoomItem(id = "fan", name = "Ceiling fan")
private val key = RoomItem(id = "key", name = "Room key")
private val cooker = RoomItem(id = "cooker", name = "Rice cooker")
private val validForm = TenantReportIssueForm(
    item = ReportedItem.InRoom(fan),
    description = "Makes a loud noise"
)

/** Stores requests like the app does, and can delay or fail a new one. */
private class ControllableReportRepository(private val delegate: MaintenanceRepository) :
    MaintenanceRepository by delegate {
    var addCalls = 0
    var addFailure: DataError? = null
    var addGate: CompletableDeferred<Unit>? = null

    override suspend fun addRequest(
        newRequest: NewMaintenanceRequest
    ): Outcome<MaintenanceRequest> {
        addCalls++
        addGate?.await()
        addFailure?.let { return Outcome.Failure(it) }
        return delegate.addRequest(newRequest)
    }
}
