package com.example.rentalapp

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.LandlordTab
import com.example.rentalapp.ui.landlord.bills.LandlordBillListScreen
import com.example.rentalapp.ui.landlord.inventory.InventoryListScreen
import com.example.rentalapp.ui.landlord.maintenance.LandlordMaintenanceListScreen
import com.example.rentalapp.ui.landlord.rooms.*
import com.example.rentalapp.ui.landlord.utilities.RoomUtilityRowUi
import com.example.rentalapp.ui.landlord.utilities.UtilitiesListScreen
import com.example.rentalapp.ui.landlord.utilities.UtilityReadingsScreen
import com.example.rentalapp.ui.theme.RentalAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { RentalAppTheme { RoomsApp() } }
    }
}

/** Local entry point until the team integrates its shared navigation and data source. */
@Composable
private fun RoomsApp() {
    val context = LocalContext.current
    val store = remember { LocalRoomStore(context.applicationContext) }
    val loaded = remember { runCatching { store.load() } }
    if (loaded.isFailure) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("Unable to load room data.", style = MaterialTheme.typography.titleLarge)
            Text(
                "Your existing data was not replaced. Please restart the app and check device storage."
            )
        }
        return
    }
    var data by remember { mutableStateOf(loaded.getOrThrow()) }
    var screen by rememberSaveable { mutableStateOf("list") }
    var previousScreen by rememberSaveable { mutableStateOf("list") }
    var selectedId by rememberSaveable { mutableStateOf("") }
    val selected = data.rooms.find { it.id == selectedId }
    val unavailable: (
        String
    ) -> Unit = { Toast.makeText(context, "$it is not available yet", Toast.LENGTH_SHORT).show() }
    val onTab: (LandlordTab) -> Unit = { tab ->
        when (tab) {
            LandlordTab.DASHBOARD -> unavailable("Dashboard")
            LandlordTab.ROOMS -> screen = "list"
            LandlordTab.UTILITIES -> screen = "utilities_list"
            LandlordTab.BILLS -> unavailable("Bills")
            LandlordTab.MAINTENANCE -> unavailable("Maintenance")
        }
    }
    fun back() {
        screen = when (screen) {
            "add", "details" -> "list"
            "utility_readings", "Utilities" -> previousScreen
            "utilities_list" -> "list"
            else -> "list"
        }
    }
    fun persist(next: RoomData): Boolean = try {
        store.save(next)
        data = next
        true
    } catch (_: Exception) {
        Toast.makeText(context, "Could not save. Please try again.", Toast.LENGTH_LONG).show()
        false
    }
    fun updateRoom(room: RoomUiModel): Boolean {
        if (data.rooms.none { it.id == room.id }) return false
        return persist(data.copy(rooms = data.rooms.map { if (it.id == room.id) room else it }))
    }
    BackHandler(enabled = screen != "list") { back() }
    when (screen) {
        "add" -> AddRoomScreen(existingRooms = data.rooms, onBack = { back() }, onSave = { room ->
            if (persist(data.copy(rooms = data.rooms + room))) {
                screen = "list"
                Toast.makeText(context, "Room added", Toast.LENGTH_SHORT).show()
            }
        })

        "edit" -> if (selected !=
            null
        ) {
            AddRoomScreen(existingRooms = data.rooms, roomToEdit = selected, onBack = {
                back()
            }, onSave = {
                if (updateRoom(it)) {
                    screen = "details"
                    Toast.makeText(context, "Room updated", Toast.LENGTH_SHORT).show()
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
                            Toast.makeText(context, "Room deleted", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(
                            context,
                            "This room cannot be deleted.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onSectionClick = { section ->
                    previousScreen = "details"
                    screen = section
                },
                onTabSelected = onTab
            )
        } else {
            RoomListScreen(data.rooms, onAddRoom = { screen = "add" }, onRoomClick = {
                selectedId =
                    it.id
                screen = "details"
            }, onTabSelected = onTab)
        }

        "history" -> if (selected !=
            null
        ) {
            RentalHistoryScreen(
                selected,
                data.history.filter {
                    it.roomId == selected.id
                },
                onBack = { back() }
            )
        }

        "checkin" -> if (selected !=
            null
        ) {
            CheckInScreen(selected, onBack = { back() }, onConfirm = { updated ->
                if (!selected.occupied && updateRoom(updated)) screen = "details"
            })
        }

        "checkout" -> if (selected !=
            null
        ) {
            CheckOutScreen(selected, onBack = { back() }, onConfirm = { updated, date ->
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
                            if (it.id ==
                                updated.id
                            ) {
                                updated
                            } else {
                                it
                            }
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
                        summaryText = if (room.occupied) "Tenant: ${room.tenant.orEmpty()}" else "Vacant"
                    )
                }
            } else {
                listOf(
                    RoomUtilityRowUi("101", "101", true, "84 kWh • 6 m³ • 354,000 VND"),
                    RoomUtilityRowUi("102", "102", false, "Not recorded yet"),
                    RoomUtilityRowUi("201", "201", false, "Not recorded yet")
                )
            },
            onRoomClick = { roomId ->
                selectedId = roomId
                previousScreen = "utilities_list"
                screen = "utility_readings"
            },
            onTabSelected = onTab
        )

        "utility_readings", "Utilities" -> {
            val targetRoom = selected ?: data.rooms.find { it.id == selectedId }
            UtilityReadingsScreen(
                roomNumber = targetRoom?.number ?: "102",
                onBackClick = { back() },
                onSaveReadingsClick = { _, _, _ ->
                    Toast.makeText(
                        context,
                        "Saved readings for Room ${targetRoom?.number ?: "102"}",
                        Toast.LENGTH_SHORT
                    ).show()
                    back()
                }
            )
        }

        "Inventory", "Bills", "Maintenance" -> {
            Scaffold(topBar = {
                AppTopBar("$screen · ${selected?.number.orEmpty()}", onBackClick = { back() })
            }) { padding ->
                val modifier = Modifier.padding(padding)
                when (screen) {
                    "Inventory" -> InventoryListScreen(modifier)
                    "Bills" -> LandlordBillListScreen(modifier)
                    "Maintenance" -> LandlordMaintenanceListScreen(modifier)
                }
            }
        }

        else -> RoomListScreen(data.rooms, onAddRoom = { screen = "add" }, onRoomClick = {
            selectedId =
                it.id
            screen = "details"
        }, onTabSelected = onTab)
    }
}
