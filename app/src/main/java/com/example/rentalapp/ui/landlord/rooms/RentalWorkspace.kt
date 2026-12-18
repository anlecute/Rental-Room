package com.example.rentalapp.ui.landlord.rooms

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.rentalapp.R
import com.example.rentalapp.data.model.Meters
import com.example.rentalapp.data.repository.RentalRepository
import com.example.rentalapp.data.repository.RentalSnapshot
import com.example.rentalapp.data.repository.newId
import com.example.rentalapp.ui.components.ErrorState
import com.example.rentalapp.ui.components.LandlordTab
import com.example.rentalapp.ui.components.LoadingIndicator
import com.example.rentalapp.ui.landlord.maintenance.LandlordMaintenanceListScreen
import com.example.rentalapp.ui.landlord.maintenance.LandlordMaintenanceListViewModel
import com.example.rentalapp.ui.landlord.maintenance.LandlordReportIssueScreen
import com.example.rentalapp.ui.landlord.maintenance.LandlordReportIssueViewModel
import com.example.rentalapp.ui.landlord.maintenance.MaintenanceDetailsScreen
import com.example.rentalapp.ui.landlord.maintenance.MaintenanceDetailsViewModel
import com.example.rentalapp.ui.landlord.utilities.RoomUtilityRowUi
import com.example.rentalapp.ui.landlord.utilities.UtilitiesListScreen
import com.example.rentalapp.ui.landlord.utilities.UtilityReadingsScreen
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal class RentalWorkspaceModel(val repository: RentalRepository) : ViewModel() {
    var failed by mutableStateOf(false)
        private set
    var saving by mutableStateOf(false)

    init {
        reload()
    }

    fun reload() {
        failed = false
        viewModelScope.launch {
            try {
                repository.load()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                failed = true
            }
        }
    }
}

@Composable
internal fun RentalWorkspace() {
    val context = LocalContext.current
    val model = viewModel { RentalWorkspaceModel(RentalRepository.shared(context)) }
    val data by model.repository.snapshots.collectAsStateWithLifecycle(initialValue = null)
    val state = data
    when {
        model.failed -> ErrorState(
            context.getString(R.string.rooms_load_failed_title),
            model::reload
        )

        state == null -> LoadingIndicator()

        else -> RentalRoutes(model, state)
    }
}

private enum class Page {
    ROOMS,
    ADD,
    DETAILS,
    EDIT,
    CHECK_IN,
    CHECK_OUT,
    HISTORY,
    INVENTORY,
    UTILITIES,
    READING,
    BILLS,
    ROOM_BILLS,
    MAINTENANCE,
    ROOM_REPAIRS,
    UPDATE,
    REPORT,
    DASHBOARD
}

@Composable
private fun RentalRoutes(model: RentalWorkspaceModel, state: RentalSnapshot) {
    val repository = model.repository
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var toast by remember { mutableStateOf<Toast?>(null) }
    var path by rememberSaveable { mutableStateOf(arrayListOf(Page.ROOMS.name)) }
    var roomId by rememberSaveable { mutableStateOf("") }
    var requestId by rememberSaveable { mutableStateOf("") }
    var visit by rememberSaveable { mutableStateOf("") }
    val room = state.rooms.find { it.id == roomId }
    val page = Page.valueOf(path.last())
    fun message(id: Int) {
        toast?.cancel()
        toast = Toast.makeText(context, id, Toast.LENGTH_SHORT).also { it.show() }
    }
    fun open(next: Page) {
        if (model.saving) return
        if (next == Page.UPDATE || next == Page.REPORT) visit = newId()
        path = ArrayList(path + next.name)
    }
    fun back() {
        if (!model.saving && path.size > 1) path = ArrayList(path.dropLast(1))
    }
    fun save(success: Int, action: suspend () -> Unit) {
        if (model.saving) return
        model.saving = true
        scope.launch {
            try {
                action()
                model.saving = false
                message(success)
                back()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                message(R.string.save_failed)
            } finally {
                model.saving = false
            }
        }
    }
    val onTab: (LandlordTab) -> Unit = { tab ->
        if (!model.saving) {
            path = arrayListOf(Page.ROOMS.name)
            if (tab != LandlordTab.ROOMS) open(Page.valueOf(tab.name))
        }
    }
    val update: (String) -> Unit = {
        requestId = it
        open(Page.UPDATE)
    }
    BackHandler(path.size > 1) { back() }
    when (page) {
        Page.ROOMS -> RoomListScreen(
            rooms = state.rooms,
            onAddRoom = { open(Page.ADD) },
            onRoomClick = {
                roomId = it.id
                open(Page.DETAILS)
            },
            onTabSelected = onTab
        )

        Page.ADD, Page.EDIT -> AddRoomScreen(
            existingRooms = state.rooms,
            roomToEdit = if (page == Page.EDIT) room else null,
            onBack = ::back,
            onSave = { edited ->
                save(if (page == Page.ADD) R.string.room_added else R.string.room_updated) {
                    repository.saveRoom(edited, page == Page.ADD)
                }
            }
        )

        Page.DASHBOARD -> OccupancySummary(state, onTab)

        Page.UTILITIES -> UtilityOverview(state, onTab) {
            roomId = it
            open(Page.READING)
        }

        Page.BILLS, Page.ROOM_BILLS -> RoomBills(
            state,
            if (page == Page.ROOM_BILLS) roomId else null,
            ::back,
            onPayment = { id -> save(R.string.ledger_paid) { repository.confirmPayment(id) } }
        )

        Page.MAINTENANCE -> LandlordMaintenanceListScreen(
            onRequestClick = update,
            onReportIssueClick = {
                open(Page.REPORT)
            },
            onTabSelected = onTab,
            viewModel = viewModel { LandlordMaintenanceListViewModel(repository, repository) }
        )

        Page.UPDATE -> MaintenanceDetailsScreen(
            requestId,
            ::back,
            {
                message(R.string.maintenance_request_updated)
                back()
            },
            viewModel = viewModel(key = visit) {
                MaintenanceDetailsViewModel(
                    requestId,
                    createSavedStateHandle(),
                    repository,
                    repository
                )
            }
        )

        Page.REPORT -> LandlordReportIssueScreen(
            onBackClick = ::back,
            onSaveSuccess = {
                message(R.string.report_issue_saved)
                back()
            },
            viewModel = viewModel(key = visit) {
                LandlordReportIssueViewModel(
                    createSavedStateHandle(),
                    repository,
                    repository,
                    repository
                )
            }
        )

        else -> if (room == null) {
            ErrorState(context.getString(R.string.rooms_load_failed_title), ::back)
        } else {
            when (page) {
                Page.DETAILS -> RoomDetailsScreen(
                    room = room, onBack = ::back, onCheckIn = { open(Page.CHECK_IN) },
                    onCheckOut = { open(Page.CHECK_OUT) }, onEdit = { open(Page.EDIT) },
                    hasHistory = state.rentals.any { it.roomId == roomId && it.checkOut != null },
                    onHistory = { open(Page.HISTORY) },
                    onDelete = {
                        if (state.inventory[room.id].orEmpty().isNotEmpty() ||
                            state.repairs.any { it.request.roomId == room.id }
                        ) {
                            message(R.string.ledger_linked)
                        } else {
                            save(R.string.room_deleted) { repository.deleteRoom(room.id) }
                        }
                    },
                    onSectionClick = { section ->
                        open(
                            when (section) {
                                RoomSection.INVENTORY -> Page.INVENTORY
                                RoomSection.BILLS -> Page.ROOM_BILLS
                                RoomSection.UTILITIES -> Page.READING
                                RoomSection.MAINTENANCE -> Page.ROOM_REPAIRS
                            }
                        )
                    },
                    onTabSelected = onTab
                )

                Page.CHECK_IN -> CheckInScreen(
                    room = room,
                    onBack = ::back,
                    onConfirm = { checked ->
                        save(R.string.ledger_checked_in) { repository.checkIn(checked) }
                    }
                )

                Page.CHECK_OUT -> SettlementForm(state, room, ::back, model.saving) { settlement ->
                    save(R.string.ledger_checked_out) { repository.checkOut(settlement) }
                }

                Page.READING -> RoomReading(state, room, ::back) { leaseId, date, meters ->
                    save(R.string.ledger_reading_saved) {
                        repository.recordReading(leaseId, date, meters)
                    }
                }

                Page.HISTORY -> LeaseHistory(state, room, ::back)

                Page.INVENTORY -> RoomInventory(state, room, ::back)

                Page.ROOM_REPAIRS -> RoomRepairs(state, room, ::back, update)

                else -> Unit
            }
        }
    }
}

private val monthFormat = DateTimeFormatter.ofPattern("MM/uuuu")

@Composable
private fun UtilityOverview(
    state: RentalSnapshot,
    onTab: (LandlordTab) -> Unit,
    onSelect: (String) -> Unit
) {
    val month = YearMonth.now()
    val context = LocalContext.current
    val rows = state.rooms.map { room ->
        val lease = state.active(room.id)
        val reading = lease?.let { state.readings[it.rentalId]?.lastOrNull() }
        RoomUtilityRowUi(
            room.id,
            room.number,
            reading != null && YearMonth.from(reading.date) == month,
            room.tenant ?: context.getString(R.string.room_status_vacant)
        )
    }
    UtilitiesListScreen(
        billingMonth = month.format(monthFormat),
        recordedCount = rows.count { it.isRecorded },
        totalCount = rows.size,
        rooms = rows,
        onRoomClick = onSelect,
        onTabSelected = onTab
    )
}

@Composable
private fun RoomReading(
    state: RentalSnapshot,
    room: RoomUiModel,
    back: () -> Unit,
    save: (String, LocalDate, Meters) -> Unit
) {
    val today = LocalDate.now()
    val month = YearMonth.from(today)
    val lease = state.active(room.id)
    val readings = state.readings[lease?.rentalId].orEmpty()
    val previous = readings.lastOrNull { YearMonth.from(it.date) < month }?.meters ?: lease?.initial
    val recorded = readings.lastOrNull { YearMonth.from(it.date) == month }
    val paid = state.bills.any {
        it.rentalId == lease?.rentalId && it.period == month.toString() &&
            it.paid
    }
    var editing by rememberSaveable(room.id) { mutableStateOf(false) }
    if (lease == null || previous == null || paid || (recorded != null && !editing)) {
        ReadingSummary(room, recorded?.meters ?: previous, back, recorded != null && !paid) {
            editing =
                true
        }
        return
    }
    val rates = recorded?.rates ?: state.rates(today)
    UtilityReadingsScreen(
        roomNumber = room.number,
        billingMonth = month.format(monthFormat),
        previousElectricityReading = previous.electricity,
        previousWaterReading = previous.water,
        electricityRate = rates.electricity,
        waterRate = rates.water,
        onBackClick = back,
        onSaveReadingsClick = { electricity, water, _ ->
            save(lease.rentalId, today, Meters(electricity, water))
        }
    )
}
