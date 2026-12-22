package com.example.rentalapp.ui.landlord.maintenance

import androidx.lifecycle.SavedStateHandle
import com.example.rentalapp.data.model.DataError
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.data.model.MaintenanceRequest
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.data.model.NewMaintenanceRequest
import com.example.rentalapp.data.model.Outcome
import com.example.rentalapp.data.model.RoomItem
import com.example.rentalapp.data.repository.InMemoryMaintenanceRepository
import com.example.rentalapp.data.repository.MaintenanceRepository
import com.example.rentalapp.data.repository.RoomItemRepository
import com.example.rentalapp.data.repository.RoomNumberRepository
import com.example.rentalapp.ui.maintenance.ReportedItem
import com.example.rentalapp.ui.maintenance.RoomItemsUi
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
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
class LandlordReportIssueViewModelTest {
    private val repository = ControllableReportRepository(
        InMemoryMaintenanceRepository(
            clock = Clock.fixed(now, ZoneOffset.UTC),
            generateId = { "new-request" },
            initialRequests = emptyList()
        )
    )
    private var roomNumbers = mapOf("room-2" to "P.102", "room-1" to "P.101")
    private var roomFailure: Exception? = null
    private val rooms = object : RoomNumberRepository {
        override fun observeRoomNumbers() = flow {
            roomFailure?.let { throw it }
            emit(roomNumbers)
        }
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
    fun `shows loading, then an empty form with the rooms in order`() = runTest {
        val viewModel = viewModel()
        assertEquals(LandlordReportIssueUiState.Loading, viewModel.uiState.value)

        advanceUntilIdle()

        assertEquals(
            LandlordReportIssueUiState.Content(
                rooms = listOf(RoomOptionUi("room-1", "P.101"), RoomOptionUi("room-2", "P.102"))
            ),
            viewModel.uiState.value
        )
        assertFalse(viewModel.content.hasUnsavedChanges)
    }

    @Test
    fun `without rooms there is nothing to report`() = runTest {
        roomNumbers = emptyMap()

        assertEquals(LandlordReportIssueUiState.NoRooms, loadedViewModel().uiState.value)
    }

    @Test
    fun `shows an error, and retry loads the rooms again`() = runTest {
        roomFailure = IOException("no data")
        val viewModel = loadedViewModel()
        assertEquals(LandlordReportIssueUiState.Error, viewModel.uiState.value)

        roomFailure = null
        viewModel.retry()
        assertEquals(LandlordReportIssueUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()

        assertEquals(2, viewModel.content.rooms.size)
    }

    @Test
    fun `retry does not reload over edits`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.edit { copy(description = "Broken") }

        viewModel.retry()
        advanceUntilIdle()

        assertEquals("Broken", viewModel.content.form.description)
        assertTrue(viewModel.content.hasUnsavedChanges)
    }

    @Test
    fun `choosing a room loads its items`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.edit { copy(roomId = "room-1") }
        assertEquals(RoomItemsUi.Loading, viewModel.content.items)
        advanceUntilIdle()

        assertEquals(RoomItemsUi.Loaded(listOf(fan, key)), viewModel.content.items)
    }

    @Test
    fun `choosing another room clears the item and keeps the rest`() = runTest {
        val viewModel = filledViewModel()

        viewModel.edit { copy(roomId = "room-2") }
        advanceUntilIdle()

        assertEquals(validForm.copy(roomId = "room-2", item = null), viewModel.content.form)
        assertEquals(RoomItemsUi.Loaded(listOf(cooker)), viewModel.content.items)
    }

    @Test
    fun `choosing the same room again keeps the item`() = runTest {
        val viewModel = filledViewModel()

        viewModel.edit { copy(roomId = "room-1") }

        assertEquals(validForm, viewModel.content.form)
    }

    @Test
    fun `slow items of an earlier room do not replace those of the chosen one`() = runTest {
        val gate = CompletableDeferred<Unit>()
        itemGates["room-1"] = gate
        val viewModel = loadedViewModel()
        viewModel.edit { copy(roomId = "room-1") }
        advanceUntilIdle()

        viewModel.edit { copy(roomId = "room-2") }
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(RoomItemsUi.Loaded(listOf(cooker)), viewModel.content.items)
    }

    @Test
    fun `items that fail to load can be retried without losing input`() = runTest {
        itemFailure = IOException("no data")
        val viewModel = loadedViewModel()
        viewModel.edit { copy(roomId = "room-1", description = "Broken") }
        advanceUntilIdle()
        assertEquals(RoomItemsUi.Error, viewModel.content.items)

        itemFailure = null
        viewModel.retryItems()
        advanceUntilIdle()

        assertEquals(RoomItemsUi.Loaded(listOf(fan, key)), viewModel.content.items)
        assertEquals("Broken", viewModel.content.form.description)
    }

    @Test
    fun `saving stores a pending request for the Landlord and that room's Tenant`() = runTest {
        val viewModel = filledViewModel()
        viewModel.edit { copy(estimatedCost = " 50000 ", description = " Makes noise ") }

        viewModel.saveReport()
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
            itemCondition = ItemCondition.DAMAGED,
            description = "Makes noise",
            createdAt = now,
            status = MaintenanceStatus.PENDING,
            estimatedCost = 50_000
        )
        assertEquals(listOf(expected), repository.observeRequests().first())
        assertEquals(listOf(expected), repository.observeRequestsForRoom("room-1").first())
        assertTrue(repository.observeRequestsForRoom("room-2").first().isEmpty())
    }

    @Test
    fun `another item is saved under its entered name`() = runTest {
        val viewModel = filledViewModel()
        viewModel.edit { copy(item = ReportedItem.Other, otherItemName = " Window latch ") }

        viewModel.saveReport()
        advanceUntilIdle()

        val saved = repository.observeRequests().first().single()
        assertEquals(null, saved.itemId)
        assertEquals("Window latch", saved.itemName)
    }

    @Test
    fun `an empty form reports every required field and saves nothing`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.saveReport()
        viewModel.saveReport()
        advanceUntilIdle()

        assertEquals(
            setOf(
                ReportIssueField.ROOM,
                ReportIssueField.ITEM,
                ReportIssueField.CONDITION,
                ReportIssueField.DESCRIPTION
            ),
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

        viewModel.saveReport()

        assertEquals(
            setOf(ReportIssueField.OTHER_ITEM_NAME, ReportIssueField.DESCRIPTION),
            viewModel.content.invalidFields
        )
    }

    @Test
    fun `an error goes away once its field is valid, and the others stay`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.saveReport()

        viewModel.edit { copy(description = "Broken", estimatedCost = "-") }

        assertEquals(
            setOf(ReportIssueField.ROOM, ReportIssueField.ITEM, ReportIssueField.CONDITION),
            viewModel.content.invalidFields
        )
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
    fun `an invalid cost is reported and nothing is saved`() = runTest {
        listOf("-1", "abc", "50.000", "50,000", "1.5", "9223372036854775808").forEach { cost ->
            val viewModel = filledViewModel()
            viewModel.edit { copy(estimatedCost = cost) }

            viewModel.saveReport()
            advanceUntilIdle()

            assertEquals(setOf(ReportIssueField.ESTIMATED_COST), viewModel.content.invalidFields)
            assertEquals(cost, viewModel.content.form.estimatedCost)
        }
        assertEquals(0, repository.addCalls)
    }

    @Test
    fun `a failed save keeps the input, and saving again can succeed`() = runTest {
        val viewModel = filledViewModel()
        repository.addFailure = DataError.NOT_FOUND

        viewModel.saveReport()
        advanceUntilIdle()

        assertEquals(DataError.NOT_FOUND, viewModel.content.saveError)
        assertFalse(viewModel.content.isSaving)
        assertEquals(validForm, viewModel.content.form)
        assertTrue(viewModel.content.hasUnsavedChanges)

        repository.addFailure = null
        viewModel.saveReport()
        assertEquals(null, viewModel.content.saveError)
        advanceUntilIdle()

        assertTrue(viewModel.content.isSaved)
    }

    @Test
    fun `a second save and edits are ignored while saving`() = runTest {
        val viewModel = filledViewModel()
        val gate = CompletableDeferred<Unit>()
        repository.addGate = gate

        viewModel.saveReport()
        viewModel.saveReport()
        viewModel.edit { copy(description = "Changed") }
        advanceUntilIdle()

        assertTrue(viewModel.content.isSaving)
        assertEquals(validForm, viewModel.content.form)

        gate.complete(Unit)
        advanceUntilIdle()
        viewModel.saveReport()
        advanceUntilIdle()

        assertTrue(viewModel.content.isSaved)
        assertEquals(1, repository.addCalls)
    }

    @Test
    fun `input comes back after the process is recreated`() = runTest {
        listOf(
            validForm.copy(estimatedCost = "50000"),
            validForm.copy(item = ReportedItem.Other, otherItemName = "Window latch")
        ).forEach { form ->
            val savedState = SavedStateHandle()
            val viewModel = viewModel(savedState)
            advanceUntilIdle()
            viewModel.enter(form)
            advanceUntilIdle()

            val recreated = viewModel(savedState)
            advanceUntilIdle()

            assertEquals(form, recreated.content.form)
            assertEquals(RoomItemsUi.Loaded(listOf(fan, key)), recreated.content.items)
        }
    }

    @Test
    fun `a restored room that no longer exists has to be chosen again`() = runTest {
        val savedState = SavedStateHandle()
        val viewModel = viewModel(savedState)
        advanceUntilIdle()
        viewModel.enter(validForm)

        roomNumbers = mapOf("room-2" to "P.102")
        val recreated = viewModel(savedState)
        advanceUntilIdle()

        assertEquals(validForm.copy(roomId = null, item = null), recreated.content.form)
    }

    private fun viewModel(savedState: SavedStateHandle = SavedStateHandle()) =
        LandlordReportIssueViewModel(savedState, repository, rooms, items)

    private fun TestScope.loadedViewModel() = viewModel().also { advanceUntilIdle() }

    private fun TestScope.filledViewModel() = loadedViewModel().also {
        it.enter(validForm)
        advanceUntilIdle()
    }

    /** Like the screen: the room first, because choosing it clears the item. */
    private fun LandlordReportIssueViewModel.enter(form: ReportIssueForm) {
        edit { copy(roomId = form.roomId) }
        changeForm(form)
    }

    private suspend fun TestScope.storedCostAfterEntering(cost: String): Long? {
        val viewModel = filledViewModel()
        viewModel.edit { copy(estimatedCost = cost) }
        viewModel.saveReport()
        advanceUntilIdle()
        return repository.observeRequests().first().single().estimatedCost
    }

    private fun LandlordReportIssueViewModel.edit(change: ReportIssueForm.() -> ReportIssueForm) =
        changeForm(content.form.change())

    private val LandlordReportIssueViewModel.content
        get() = uiState.value as LandlordReportIssueUiState.Content
}

private val now = Instant.parse("2026-12-17T03:00:00Z")
private val fan = RoomItem(id = "fan", name = "Ceiling fan")
private val key = RoomItem(id = "key", name = "Room key")
private val cooker = RoomItem(id = "cooker", name = "Rice cooker")
private val validForm = ReportIssueForm(
    roomId = "room-1",
    item = ReportedItem.InRoom(fan),
    condition = ItemCondition.DAMAGED,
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
