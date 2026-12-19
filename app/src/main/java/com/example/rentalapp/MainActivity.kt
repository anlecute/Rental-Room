package com.example.rentalapp

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.LandlordTab
import com.example.rentalapp.ui.components.ScreenPlaceholder
import com.example.rentalapp.ui.components.TenantTab
import com.example.rentalapp.ui.landlord.bills.LandlordBillListScreen
import com.example.rentalapp.ui.landlord.dashboard.LandlordDashboardScreen
import com.example.rentalapp.ui.landlord.inventory.InventoryItemFormScreen
import com.example.rentalapp.ui.landlord.inventory.InventoryItemFormViewModel
import com.example.rentalapp.ui.landlord.inventory.InventoryListScreen
import com.example.rentalapp.ui.landlord.inventory.InventoryListViewModel
import com.example.rentalapp.ui.landlord.maintenance.LandlordMaintenanceListScreen
import com.example.rentalapp.ui.landlord.maintenance.LandlordReportIssueScreen
import com.example.rentalapp.ui.landlord.maintenance.MaintenanceDetailsScreen
import com.example.rentalapp.ui.landlord.maintenance.MaintenanceDetailsViewModel
import com.example.rentalapp.ui.landlord.rooms.AddRoomScreen
import com.example.rentalapp.ui.landlord.rooms.CheckInScreen
import com.example.rentalapp.ui.landlord.rooms.CheckOutScreen
import com.example.rentalapp.ui.landlord.rooms.LocalRoomStore
import com.example.rentalapp.ui.landlord.rooms.RentalHistory
import com.example.rentalapp.ui.landlord.rooms.RentalHistoryScreen
import com.example.rentalapp.ui.landlord.rooms.RentalWorkspace
import com.example.rentalapp.ui.landlord.rooms.RoomData
import com.example.rentalapp.ui.landlord.rooms.RoomDetailsScreen
import com.example.rentalapp.ui.landlord.rooms.RoomListScreen
import com.example.rentalapp.ui.landlord.rooms.RoomSection
import com.example.rentalapp.ui.landlord.rooms.RoomUiModel
import com.example.rentalapp.ui.landlord.utilities.RoomUtilityRowUi
import com.example.rentalapp.ui.landlord.utilities.UtilitiesListScreen
import com.example.rentalapp.ui.landlord.utilities.UtilityReadingsScreen
import com.example.rentalapp.ui.tenant.home.TenantHomeScreen
import com.example.rentalapp.ui.tenant.home.TenantHomeViewModel
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.RentalAppTheme
import dagger.hilt.android.AndroidEntryPoint
import java.util.UUID

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { RentalAppTheme { RentalWorkspace() } }
    }
}

/** Local entry point until the team integrates its shared navigation and data source. */
// Temporary entry point: Navigation Compose will replace it.
@Suppress("CyclomaticComplexMethod")
@Composable
@Deprecated("Legacy JSON entry point. Use RentalWorkspace for the shared database.")
internal fun RoomsApp() {
    val context = LocalContext.current
    val resources = LocalResources.current
    val store = remember { LocalRoomStore(context.applicationContext) }
    val loaded = remember { runCatching { store.load() } }
    if (loaded.isFailure) {
        Column(
            Modifier.fillMaxSize().padding(AppSpacing.large),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                stringResource(R.string.rooms_load_failed_title),
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                stringResource(R.string.rooms_load_failed_message)
            )
        }
        return
    }
    var data by remember { mutableStateOf(loaded.getOrThrow()) }
    var screen by rememberSaveable { mutableStateOf("dashboard") }
    var previousScreen by rememberSaveable { mutableStateOf("dashboard") }
    var selectedId by rememberSaveable { mutableStateOf("") }
    var selectedItemId by rememberSaveable { mutableStateOf("") }
    var selectedRequestId by rememberSaveable { mutableStateOf("") }
    val selected = data.rooms.find { it.id == selectedId }
    fun toast(message: String, duration: Int = Toast.LENGTH_SHORT) =
        Toast.makeText(context, message, duration).show()
    fun unavailable(@StringRes name: Int) =
        toast(resources.getString(R.string.feature_unavailable, resources.getString(name)))
    val onTab: (LandlordTab) -> Unit = { tab ->
        when (tab) {
            LandlordTab.DASHBOARD -> screen = "dashboard"
            LandlordTab.ROOMS -> screen = "list"
            LandlordTab.UTILITIES -> screen = "utilities_list"
            LandlordTab.BILLS -> unavailable(R.string.nav_bills)
            LandlordTab.MAINTENANCE -> screen = "maintenance_list"
        }
    }
    fun back() {
        screen = when (screen) {
            "add", "details" -> "list"
            "dashboard" -> "list"
            "inventory_list" -> previousScreen
            "inventory_form" -> "inventory_list"
            "tenant_home" -> "dashboard"
            "utility_readings" -> previousScreen
            "utilities_list" -> "list"
            "maintenance_details", "report_issue" -> "maintenance_list"
            else -> "list"
        }
    }
    fun persist(next: RoomData): Boolean = try {
        store.save(next)
        data = next
        true
    } catch (_: Exception) {
        toast(resources.getString(R.string.save_failed), Toast.LENGTH_LONG)
        false
    }
    fun updateRoom(room: RoomUiModel): Boolean {
        if (data.rooms.none { it.id == room.id }) return false
        return persist(data.copy(rooms = data.rooms.map { if (it.id == room.id) room else it }))
    }
    BackHandler(enabled = screen != "list" && screen != "dashboard") { back() }
    when (screen) {
        "dashboard" -> LandlordDashboardScreen(
            onBillClick = { unavailable(R.string.landlord_bill_details_title) },
            onUtilityRoomClick = { roomId ->
                selectedId = roomId
                previousScreen = "dashboard"
                screen = "utility_readings"
            },
            onItemClick = { roomId, _ ->
                selectedId = roomId
                previousScreen = "dashboard"
                screen = "inventory_list"
            },
            onTenantViewClick = { screen = "tenant_home" },
            onTabSelected = onTab
        )

        "tenant_home" -> {
            val visitId = rememberSaveable { UUID.randomUUID().toString() }
            TenantHomeScreen(
                roomId = LINKED_TENANT_ROOM_ID,
                onViewBillClick = { unavailable(R.string.tenant_bill_details_title) },
                onReportIssueClick = { unavailable(R.string.tenant_report_issue_title) },
                onTabSelected = { tab ->
                    when (tab) {
                        TenantTab.HOME -> Unit
                        TenantTab.BILLS -> unavailable(R.string.nav_bills)
                        TenantTab.MAINTENANCE -> unavailable(R.string.nav_maintenance)
                    }
                },
                viewModel = hiltViewModel<
                    TenantHomeViewModel,
                    TenantHomeViewModel.Factory
                    >(key = visitId) { factory -> factory.create(LINKED_TENANT_ROOM_ID) }
            )
        }

        "inventory_list" -> if (selected != null) {
            val visitId = rememberSaveable { UUID.randomUUID().toString() }
            InventoryListScreen(
                roomId = selected.id,
                roomNumber = selected.number,
                onBackClick = { back() },
                onAddItemClick = {
                    selectedItemId = ""
                    screen = "inventory_form"
                },
                onItemClick = { itemId ->
                    selectedItemId = itemId
                    screen = "inventory_form"
                },
                viewModel = hiltViewModel<
                    InventoryListViewModel,
                    InventoryListViewModel.Factory
                    >(key = visitId) { factory -> factory.create(selected.id) }
            )
        } else {
            RoomListScreen(rooms = data.rooms, onAddRoom = { screen = "add" }, onRoomClick = {
                selectedId = it.id
                screen = "details"
            }, onTabSelected = onTab)
        }

        "inventory_form" -> if (selected != null) {
            val visitId = rememberSaveable { UUID.randomUUID().toString() }
            InventoryItemFormScreen(
                roomId = selected.id,
                roomNumber = selected.number,
                itemId = selectedItemId,
                onBackClick = { back() },
                onSaveSuccess = {
                    toast(resources.getString(R.string.inventory_item_saved))
                    back()
                },
                viewModel = hiltViewModel<
                    InventoryItemFormViewModel,
                    InventoryItemFormViewModel.Factory
                    >(key = visitId) { factory ->
                    factory.create(selected.id, selectedItemId)
                }
            )
        } else {
            RoomListScreen(rooms = data.rooms, onAddRoom = { screen = "add" }, onRoomClick = {
                selectedId = it.id
                screen = "details"
            }, onTabSelected = onTab)
        }

        "add" -> AddRoomScreen(existingRooms = data.rooms, onBack = { back() }, onSave = { room ->
            if (persist(data.copy(rooms = data.rooms + room))) {
                screen = "list"
                toast(resources.getString(R.string.room_added))
            }
        })

        "edit" -> if (selected != null) {
            AddRoomScreen(existingRooms = data.rooms, roomToEdit = selected, onBack = {
                back()
            }, onSave = {
                if (updateRoom(it)) {
                    screen = "details"
                    toast(resources.getString(R.string.room_updated))
                }
            })
        }

        "details" -> if (selected != null) {
            RoomDetailsScreen(
                room = selected,
                onBack = { back() },
                onCheckIn = { screen = "checkin" },
                onCheckOut = { screen = "checkout" },
                onEdit = { screen = "edit" },
                hasHistory = data.history.any { it.roomId == selected.id },
                onHistory = { screen = "history" },
                onDelete = {
                    val room = data.rooms.find { it.id == selectedId }
                    if (room != null && !room.occupied &&
                        data.history.none { it.roomId == room.id }
                    ) {
                        if (persist(data.copy(rooms = data.rooms.filterNot { it.id == room.id }))) {
                            selectedId = ""
                            screen = "list"
                            toast(resources.getString(R.string.room_deleted))
                        }
                    } else {
                        toast(resources.getString(R.string.room_delete_blocked))
                    }
                },
                onSectionClick = { section ->
                    previousScreen = "details"
                    screen = when (section) {
                        RoomSection.INVENTORY -> "inventory_list"
                        RoomSection.UTILITIES -> "utility_readings"
                        else -> section.name
                    }
                },
                onTabSelected = onTab
            )
        } else {
            RoomListScreen(rooms = data.rooms, onAddRoom = { screen = "add" }, onRoomClick = {
                selectedId = it.id
                screen = "details"
            }, onTabSelected = onTab)
        }

        "history" -> if (selected != null) {
            RentalHistoryScreen(
                selected,
                data.history.filter {
                    it.roomId == selected.id
                },
                onBack = { back() }
            )
        }

        "checkin" -> if (selected != null) {
            CheckInScreen(room = selected, onBack = { back() }, onConfirm = { updated ->
                if (!selected.occupied && updateRoom(updated)) screen = "details"
            })
        }

        "checkout" -> if (selected != null) {
            CheckOutScreen(room = selected, onBack = { back() }, onConfirm = { updated, date ->
                val current = data.rooms.find { it.id == updated.id }
                if (current != null && current.tenant != null) {
                    val record =
                        RentalHistory(
                            current.id,
                            current.tenant,
                            current.checkInDate,
                            date,
                            current.deposit
                        )
                    val next = data.copy(
                        rooms = data.rooms.map {
                            if (it.id == updated.id) updated else it
                        },
                        history = data.history + record
                    )
                    if (persist(next)) screen = "details"
                }
            })
        }

        "utilities_list" -> UtilitiesListScreen(
            rooms = if (data.rooms.isNotEmpty()) {
                data.rooms.map { room ->
                    RoomUtilityRowUi(
                        roomId = room.id,
                        roomNumber = room.number,
                        isRecorded = false,
                        summaryText = if (room.occupied) {
                            stringResource(R.string.tenant_value, room.tenant.orEmpty())
                        } else {
                            stringResource(R.string.room_status_vacant)
                        }
                    )
                }
            } else {
                listOf(
                    RoomUtilityRowUi(
                        "101",
                        "101",
                        true,
                        stringResource(R.string.utilities_sample_recorded_summary)
                    ),
                    RoomUtilityRowUi(
                        "102",
                        "102",
                        false,
                        stringResource(R.string.utilities_sample_not_recorded)
                    ),
                    RoomUtilityRowUi(
                        "201",
                        "201",
                        false,
                        stringResource(R.string.utilities_sample_not_recorded)
                    )
                )
            },
            onRoomClick = { roomId ->
                selectedId = roomId
                previousScreen = "utilities_list"
                screen = "utility_readings"
            },
            onTabSelected = onTab
        )

        "maintenance_list" -> LandlordMaintenanceListScreen(
            onRequestClick = { requestId ->
                selectedRequestId = requestId
                screen = "maintenance_details"
            },
            onReportIssueClick = { screen = "report_issue" },
            onTabSelected = onTab
        )

        "maintenance_details" -> {
            // Until navigation scopes ViewModels to their screen, each visit gets its own one.
            // Otherwise, discarded edits would come back when the request is opened again.
            val visitId = rememberSaveable { UUID.randomUUID().toString() }
            MaintenanceDetailsScreen(
                requestId = selectedRequestId,
                onBackClick = { back() },
                onUpdateSuccess = {
                    toast(resources.getString(R.string.maintenance_request_updated))
                    back()
                },
                viewModel = hiltViewModel<
                    MaintenanceDetailsViewModel,
                    MaintenanceDetailsViewModel.Factory
                    >(key = visitId) { factory -> factory.create(selectedRequestId) }
            )
        }

        "report_issue" -> {
            // Each visit starts with an empty form, for the same reason as in "maintenance_details".
            val visitId = rememberSaveable { UUID.randomUUID().toString() }
            LandlordReportIssueScreen(
                onBackClick = { back() },
                onSaveSuccess = {
                    toast(resources.getString(R.string.report_issue_saved))
                    back()
                },
                viewModel = hiltViewModel(key = visitId)
            )
        }

        "utility_readings" -> {
            val targetRoom = selected ?: data.rooms.find { it.id == selectedId }
            UtilityReadingsScreen(
                roomNumber = targetRoom?.number ?: "102",
                onBackClick = { back() },
                onSaveReadingsClick = { _, _, _ ->
                    toast(
                        resources.getString(
                            R.string.utility_readings_saved,
                            targetRoom?.number ?: "102"
                        )
                    )
                    back()
                }
            )
        }

        RoomSection.BILLS.name, RoomSection.MAINTENANCE.name -> {
            val section = RoomSection.valueOf(screen)
            Scaffold(topBar = {
                AppTopBar(
                    stringResource(
                        R.string.room_section_title,
                        stringResource(section.labelRes),
                        selected?.number.orEmpty()
                    ),
                    onBackClick = { back() }
                )
            }) { padding ->
                val modifier = Modifier.padding(padding)
                when (section) {
                    RoomSection.BILLS -> LandlordBillListScreen(modifier)

                    // The list shows every room. One room's requests need their own screen.
                    RoomSection.MAINTENANCE -> ScreenPlaceholder(
                        title = stringResource(R.string.landlord_maintenance_list_title),
                        modifier = modifier
                    )

                    RoomSection.INVENTORY, RoomSection.UTILITIES -> Unit
                }
            }
        }

        else -> RoomListScreen(rooms = data.rooms, onAddRoom = { screen = "add" }, onRoomClick = {
            selectedId = it.id
            screen = "details"
        }, onTabSelected = onTab)
    }
}

/** Temporary link until login links a Tenant account to a room. */
private const val LINKED_TENANT_ROOM_ID = "room-203"
