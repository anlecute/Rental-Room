package com.example.rentalapp.ui.landlord.rooms

import android.annotation.SuppressLint
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.rentalapp.R
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.data.model.MeterChange
import com.example.rentalapp.data.model.Meters
import com.example.rentalapp.data.repository.RentalSnapshot
import com.example.rentalapp.data.repository.SqliteInventoryRepository
import com.example.rentalapp.data.repository.monthlyElectricity
import com.example.rentalapp.navigation.Page
import com.example.rentalapp.ui.components.ElectricityBar
import com.example.rentalapp.ui.components.ErrorState
import com.example.rentalapp.ui.components.LandlordTab
import com.example.rentalapp.ui.components.LoadingIndicator
import com.example.rentalapp.ui.components.TenantTab
import com.example.rentalapp.ui.landlord.bills.LandlordBillDetailsScreen
import com.example.rentalapp.ui.landlord.bills.LandlordBillListScreen
import com.example.rentalapp.ui.landlord.bills.PaymentSettingsScreen
import com.example.rentalapp.ui.landlord.dashboard.DamagedItemUi
import com.example.rentalapp.ui.landlord.dashboard.LandlordDashboardContent
import com.example.rentalapp.ui.landlord.dashboard.LandlordDashboardUiState
import com.example.rentalapp.ui.landlord.dashboard.MissingUtilityRoomUi
import com.example.rentalapp.ui.landlord.dashboard.UnpaidRoomUi
import com.example.rentalapp.ui.landlord.inventory.InventoryItemFormScreen
import com.example.rentalapp.ui.landlord.inventory.InventoryItemFormViewModel
import com.example.rentalapp.ui.landlord.inventory.InventoryListScreen
import com.example.rentalapp.ui.landlord.inventory.InventoryListViewModel
import com.example.rentalapp.ui.landlord.maintenance.LandlordMaintenanceListScreen
import com.example.rentalapp.ui.landlord.maintenance.LandlordMaintenanceListViewModel
import com.example.rentalapp.ui.landlord.maintenance.LandlordReportIssueScreen
import com.example.rentalapp.ui.landlord.maintenance.LandlordReportIssueViewModel
import com.example.rentalapp.ui.landlord.maintenance.MaintenanceDetailsScreen
import com.example.rentalapp.ui.landlord.maintenance.MaintenanceDetailsViewModel
import com.example.rentalapp.ui.landlord.utilities.RoomUtilityRowUi
import com.example.rentalapp.ui.landlord.utilities.UtilitiesListScreen
import com.example.rentalapp.ui.landlord.utilities.UtilityHistoryScreen
import com.example.rentalapp.ui.landlord.utilities.UtilityLeaseHistoryUi
import com.example.rentalapp.ui.landlord.utilities.UtilityRateUi
import com.example.rentalapp.ui.landlord.utilities.UtilityRatesScreen
import com.example.rentalapp.ui.landlord.utilities.UtilityReadingHistoryUi
import com.example.rentalapp.ui.landlord.utilities.UtilityReadingsScreen
import com.example.rentalapp.ui.settings.SettingsScreen
import com.example.rentalapp.ui.tenant.TenantDemoNoActiveRental
import com.example.rentalapp.ui.tenant.bills.TenantBillDetailsScreen
import com.example.rentalapp.ui.tenant.home.TenantHomeScreen
import com.example.rentalapp.ui.tenant.maintenance.TenantMaintenanceListScreen
import com.example.rentalapp.ui.tenant.maintenance.TenantReportIssueScreen
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun RentalWorkspace(
    initialDestination: String = Page.DASHBOARD.route,
    tenantSession: Boolean = false,
    onLogout: () -> Unit = {},
    model: RentalWorkspaceModel = hiltViewModel()
) {
    val data by model.repository.snapshots.collectAsStateWithLifecycle(initialValue = null)
    val state = data
    when {
        model.failed -> ErrorState(
            stringResource(R.string.rooms_load_failed_title),
            model::reload
        )

        state == null -> LoadingIndicator()

        else -> RentalRoutes(model, state, initialDestination, tenantSession, onLogout)
    }
}

@Composable
private fun RentalRoutes(
    model: RentalWorkspaceModel,
    state: RentalSnapshot,
    initialDestination: String,
    tenantSession: Boolean,
    onLogout: () -> Unit
) {
    val nav = rememberNavController()
    val latest by rememberUpdatedState(state)
    NavHost(navController = nav, startDestination = initialDestination) {
        Page.entries.forEach { page ->
            composable(
                route = page.route,
                arguments = page.keys.map { key ->
                    navArgument(key) {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                }
            ) { entry ->
                RentalDestination(model, latest, page, entry, nav, tenantSession, onLogout)
            }
        }
    }
}

@Composable
// Each destination is an explicit branch of the same NavHost, with callbacks scoped to its entry.
@SuppressLint("HardcodedComposeText")
@Suppress("CyclomaticComplexMethod", "VarsWithoutStateBacking")
private fun RentalDestination(
    model: RentalWorkspaceModel,
    state: RentalSnapshot,
    page: Page,
    entry: NavBackStackEntry,
    nav: NavHostController,
    tenantSession: Boolean,
    onLogout: () -> Unit
) {
    val repository = model.repository
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var toast by remember { mutableStateOf<Toast?>(null) }
    val roomId = entry.arguments?.getString("roomId").orEmpty()
    val rentalId = entry.arguments?.getString("rentalId").orEmpty()
    val itemId = entry.arguments?.getString("itemId").orEmpty()
    val requestId = entry.arguments?.getString("requestId").orEmpty()
    val billId = entry.arguments?.getString("billId").orEmpty()
    val room = state.rooms.find { it.id == roomId }
    LaunchedEffect(roomId, rentalId) {
        if (rentalId.isNotEmpty() && page.isTenant) {
            model.tenantRoomRepository.selectRoom(roomId, rentalId)
        }
    }
    fun message(id: Int) {
        toast?.cancel()
        toast = Toast.makeText(context, id, Toast.LENGTH_SHORT).also { it.show() }
    }
    fun open(
        next: Page,
        targetRoom: String = roomId,
        id: String = "",
        lease: String = rentalId,
        tab: Boolean = false
    ) {
        if (model.saving || nav.currentBackStackEntry != entry) return
        val destination = next.path { key ->
            Uri.encode(
                when (key) {
                    "roomId" -> targetRoom
                    "rentalId" -> lease
                    else -> id
                }
            )
        }
        nav.navigate(destination) {
            launchSingleTop = true
            if (tab) {
                val root = if (tenantSession) Page.TENANT_HOME else Page.DASHBOARD
                popUpTo(root.route)
            }
        }
    }
    fun back() {
        if (!model.saving && nav.currentBackStackEntry == entry) nav.popBackStack()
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
            } catch (error: Exception) {
                val readingFailed = success == R.string.ledger_reading_saved
                val accountNameTaken = error.message.orEmpty().contains("Username is already in use")
                message(
                    when {
                        readingFailed -> R.string.reading_conflict
                        accountNameTaken -> R.string.tenant_account_username_taken
                        else -> R.string.save_failed
                    }
                )
            } finally {
                model.saving = false
            }
        }
    }
    val onTab: (LandlordTab) -> Unit = { open(Page.valueOf(it.name), tab = true) }
    val returnToLandlord = {
        if (tenantSession) onLogout() else open(Page.DASHBOARD, tab = true)
    }
    val selectTenantTab: (TenantTab) -> Unit = { tab ->
        val target = when (tab) {
            TenantTab.HOME -> Page.TENANT_HOME
            TenantTab.BILLS -> Page.TENANT_BILLS
            TenantTab.MAINTENANCE -> Page.TENANT_MAINTENANCE
            TenantTab.SETTINGS -> Page.SETTINGS
        }
        open(target, tab = true)
    }
    val update: (String) -> Unit = { open(Page.UPDATE, id = it) }
    BackHandler(enabled = model.saving) { }
    when (page) {
        Page.ROOMS -> RoomListScreen(
            rooms = state.rooms,
            onAddRoom = { open(Page.ADD) },
            onCheckInClick = { room -> open(Page.CHECK_IN, room.id) },
            onRoomClick = {
                open(Page.DETAILS, it.id)
            },
            onTabSelected = onTab
        )

        Page.ADD, Page.EDIT -> AddRoomScreen(
            existingRooms = state.rooms,
            roomToEdit = if (page == Page.EDIT) room else null,
            onBack = ::back,
            onSave = { edited ->
                save(if (page == Page.ADD) R.string.room_added else R.string.room_updated) {
                    model.saveRoom(edited, page == Page.ADD)
                }
            }
        )

        Page.DASHBOARD -> LandlordDashboardContent(
            uiState = dashboardState(state),
            onBillClick = { id ->
                val lease = state.active(id)
                val bill = state.bills.find {
                    it.rentalId == lease?.rentalId && it.period == YearMonth.now().toString() &&
                        !it.paid
                }
                if (bill != null) {
                    open(Page.BILL_DETAILS, id = bill.id)
                }
            },
            onUtilityRoomClick = {
                open(Page.READING, it)
            },
            onItemClick = { id, selectedItemId ->
                open(Page.INVENTORY_FORM, id, selectedItemId)
            },
            onSettingsClick = { open(Page.SETTINGS) },
            onRetryClick = model::reload,
            onTabSelected = onTab
        )

        Page.UTILITIES -> UtilityOverview(
            state = state,
            onTab = onTab,
            onSelect = {
                open(Page.READING, it)
            },
            onRatesClick = { open(Page.UTILITY_RATES) }
        )

        Page.UTILITY_RATES -> UtilityRatesScreen(
            rates = state.tariffs.entries
                .sortedByDescending { it.key }
                .map { UtilityRateUi(it.key, it.value.electricity, it.value.water) },
            onBackClick = ::back,
            onTabSelected = onTab,
            onSaveRates = { period, rates ->
                save(R.string.utility_rates_saved) {
                    model.saveRates(period, rates)
                }
            }
        )

        Page.PAYMENT -> PaymentSettingsScreen(state.payment, model.saving, ::back) { payment ->
            save(R.string.payment_saved) { model.savePaymentSettings(payment) }
        }

        Page.SETTINGS -> SettingsScreen(onBack = ::back, onLogout = onLogout)

        Page.BILLS, Page.ROOM_BILLS -> LandlordBillListScreen(
            onPaymentSettings = { open(Page.PAYMENT) },
            roomId = if (page == Page.ROOM_BILLS) roomId else null,
            roomNumber = room?.number.takeIf { page == Page.ROOM_BILLS },
            onBillClick = {
                open(Page.BILL_DETAILS, id = it)
            },
            onTabSelected = onTab,
            onBackClick = if (page == Page.ROOM_BILLS) ::back else null
        )

        Page.BILL_DETAILS -> LandlordBillDetailsScreen(billId = billId, onBackClick = ::back)

        Page.MAINTENANCE -> LandlordMaintenanceListScreen(
            onRequestClick = update,
            onReportIssueClick = {
                open(Page.REPORT)
            },
            onTabSelected = onTab,
            viewModel = viewModel { LandlordMaintenanceListViewModel(repository, repository) }
        )

        Page.TENANT_HOME, Page.TENANT_BILLS, Page.TENANT_MAINTENANCE, Page.TENANT_REPORT -> {
            if (state.active(roomId)?.rentalId != rentalId) {
                TenantDemoNoActiveRental(
                    onBackToLandlord = returnToLandlord,
                )
            } else {
                when (page) {
                    Page.TENANT_HOME -> TenantHomeScreen(
                        roomId = roomId,
                        onViewBillClick = { selectTenantTab(TenantTab.BILLS) },
                        onReportIssueClick = { open(Page.TENANT_REPORT) },
                        onTabSelected = selectTenantTab,
                        roomNumber = room?.number
                    )

                    Page.TENANT_BILLS -> TenantBillDetailsScreen(
                        onTabSelected = selectTenantTab,
                        onBackClick = ::back,
                        roomNumber = room?.number
                    )

                    Page.TENANT_MAINTENANCE -> TenantMaintenanceListScreen(
                        onReportIssueClick = { open(Page.TENANT_REPORT) },
                        onTabSelected = selectTenantTab,
                        roomNumber = room?.number
                    )

                    Page.TENANT_REPORT -> TenantReportIssueScreen(
                        onBackClick = ::back,
                        onSubmitSuccess = {
                            message(R.string.report_issue_saved)
                            back()
                        },
                        roomNumber = room?.number
                    )

                    else -> Unit
                }
            }
        }

        Page.UPDATE -> MaintenanceDetailsScreen(
            requestId,
            ::back,
            {
                message(R.string.maintenance_request_updated)
                back()
            },
            viewModel = viewModel {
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
            viewModel = viewModel {
                LandlordReportIssueViewModel(
                    createSavedStateHandle(),
                    repository,
                    repository,
                    repository
                )
            }
        )

        else -> if (room == null) {
            ErrorState(stringResource(R.string.rooms_load_failed_title), ::back)
        } else {
            when (page) {
                Page.ACCOUNT -> {
                    val active = state.active(room.id)
                    if (active == null || active.rentalId != rentalId) {
                        TenantDemoNoActiveRental(onBackToLandlord = ::back)
                    } else {
                        TenantAccountScreen(
                            roomNumber = room.number,
                            tenantName = active.tenant,
                            currentUsername = state.tenantAccounts[active.rentalId],
                            onBack = ::back,
                            onSave = { username, password ->
                                save(R.string.tenant_account_saved) {
                                    model.issueTenantAccount(active.rentalId, username, password)
                                }
                            }
                        )
                    }
                }

                Page.DETAILS -> RoomDetailsScreen(
                    room = room, onBack = ::back, onCheckIn = { open(Page.CHECK_IN) },
                    onCheckOut = { open(Page.CHECK_OUT) }, onEdit = { open(Page.EDIT) },
                    tenantAccountUsername = state.active(room.id)?.rentalId
                        ?.let(state.tenantAccounts::get),
                    onManageTenantAccount = {
                        state.active(room.id)?.let { active ->
                            open(Page.ACCOUNT, targetRoom = room.id, lease = active.rentalId)
                        }
                    },
                    hasHistory = state.rentals.any { it.roomId == roomId && it.checkOut != null },
                    onHistory = { open(Page.HISTORY) },
                    onDelete = {
                        if (state.inventory[room.id].orEmpty().isNotEmpty() ||
                            state.repairs.any { it.request.roomId == room.id }
                        ) {
                            message(R.string.ledger_linked)
                        } else {
                            save(R.string.room_deleted) { model.deleteRoom(room.id) }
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
                    onConfirm = { checked, username, password ->
                        save(R.string.ledger_checked_in) {
                            model.checkIn(checked, username, password)
                        }
                    }
                )

                Page.CHECK_OUT -> SettlementForm(state, room, ::back, model.saving) { settlement ->
                    save(R.string.ledger_checked_out) { model.checkOut(settlement) }
                }

                Page.READING, Page.EDIT_READING -> RoomReading(
                    editPeriod = entry.arguments?.getString("period"),
                    expectedRental = rentalId,
                    saving = model.saving,
                    state = state,
                    room = room,
                    back = ::back,
                    onHistory = if (page == Page.READING) {
                        { open(Page.UTILITY_HISTORY) }
                    } else {
                        null
                    },
                    save = { leaseId, date, meters, changes ->
                        save(R.string.ledger_reading_saved) {
                            model.recordReading(leaseId, date, meters, changes)
                        }
                    }
                )

                Page.UTILITY_HISTORY -> UtilityHistoryScreen(
                    onEdit = { lease, period ->
                        open(Page.EDIT_READING, id = period, lease = lease)
                    },
                    roomNumber = room.number,
                    rentals = state.rentals.filter { it.roomId == room.id }
                        .sortedByDescending { it.checkIn }
                        .map { rental ->
                            val paidPeriods = state.bills.filter {
                                it.rentalId == rental.rentalId &&
                                    it.paid
                            }
                                .map { it.period }.toSet()
                            var previousMeters = rental.initial
                            val entries = state.readings[rental.rentalId].orEmpty()
                                .sortedBy { it.date }
                                .mapIndexed { index, reading ->
                                    val usage = previousMeters?.let(reading::usageFrom)
                                    val electricityUsage = usage?.electricity
                                    val waterUsage = usage?.water
                                    previousMeters = reading.meters
                                    val nextPeriod = state.readings[rental.rentalId]?.getOrNull(
                                        index + 1
                                    )?.period
                                    UtilityReadingHistoryUi(
                                        changes = reading.changes,
                                        editablePeriod = reading.period.takeIf {
                                            rental.checkOut == null && it !in paidPeriods &&
                                                nextPeriod !in paidPeriods
                                        },
                                        period = periodLabel(
                                            YearMonth.from(reading.date).toString()
                                        ),
                                        date = reading.date.format(
                                            DateTimeFormatter.ofPattern("dd/MM/uuuu")
                                        ),
                                        meters = reading.meters,
                                        electricityUsage = electricityUsage,
                                        waterUsage = waterUsage,
                                        rates = reading.rates,
                                        electricityCost = electricityUsage?.let {
                                            Math.multiplyExact(it, reading.rates.electricity)
                                        },
                                        waterCost = waterUsage?.let {
                                            Math.multiplyExact(it, reading.rates.water)
                                        }
                                    )
                                }
                            UtilityLeaseHistoryUi(
                                rentalId = rental.rentalId,
                                tenant = rental.tenant,
                                checkIn =
                                    rental.checkIn?.format(
                                        DateTimeFormatter.ofPattern("dd/MM/uuuu")
                                    )
                                        ?: stringResource(R.string.not_available),
                                checkOut =
                                    rental.checkOut?.format(
                                        DateTimeFormatter.ofPattern("dd/MM/uuuu")
                                    )
                                        ?: stringResource(R.string.room_status_occupied),
                                readings = entries
                            )
                        },
                    onBackClick = ::back,
                    onTabSelected = onTab
                )

                Page.HISTORY -> LeaseHistory(state, room, ::back)

                Page.INVENTORY -> InventoryListScreen(
                    roomId = room.id,
                    roomNumber = room.number,
                    onBackClick = ::back,
                    onAddItemClick = {
                        open(Page.INVENTORY_FORM, id = "")
                    },
                    onItemClick = {
                        open(Page.INVENTORY_FORM, id = it)
                    },
                    viewModel = viewModel(key = "inventory-${room.id}") {
                        InventoryListViewModel(room.id, SqliteInventoryRepository(repository))
                    }
                )

                Page.INVENTORY_FORM -> InventoryItemFormScreen(
                    roomId = room.id,
                    roomNumber = room.number,
                    itemId = itemId,
                    onBackClick = ::back,
                    onSaveSuccess = {
                        message(R.string.inventory_item_saved)
                        back()
                    },
                    onDeleteSuccess = {
                        message(R.string.inventory_item_deleted)
                        back()
                    },
                    viewModel = viewModel {
                        InventoryItemFormViewModel(
                            room.id,
                            itemId,
                            SqliteInventoryRepository(repository)
                        )
                    }
                )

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
    onSelect: (String) -> Unit,
    onRatesClick: () -> Unit
) {
    val month = YearMonth.now()
    val rows = state.rooms.map { room ->
        val lease = state.active(room.id)
        val reading = lease?.let { state.readings[it.rentalId]?.lastOrNull() }
        RoomUtilityRowUi(
            room.id,
            room.number,
            reading != null && YearMonth.from(reading.date) == month,
            if (lease == null) {
                stringResource(R.string.room_status_vacant)
            } else {
                room.tenant.orEmpty()
            },
            isOccupied = lease != null
        )
    }
    UtilitiesListScreen(
        billingMonth = month.format(monthFormat),
        recordedCount = rows.count { it.isRecorded },
        totalCount = rows.count { row -> state.active(row.roomId) != null },
        rooms = rows,
        onRoomClick = onSelect,
        onTabSelected = onTab,
        onRatesClick = onRatesClick
    )
}

private fun readingMonth(period: String?, today: LocalDate): YearMonth =
    period?.let(YearMonth::parse) ?: YearMonth.from(today)

@Composable
private fun RoomReading(
    editPeriod: String?,
    expectedRental: String,
    saving: Boolean,
    state: RentalSnapshot,
    room: RoomUiModel,
    back: () -> Unit,
    onHistory: (() -> Unit)?,
    save: (String, LocalDate, Meters, List<MeterChange>) -> Unit
) {
    val today = LocalDate.now()
    val month = readingMonth(editPeriod, today)
    val lease = state.active(room.id)
    val readings = state.readings[lease?.rentalId].orEmpty()
    val previous = readings.lastOrNull { YearMonth.from(it.date) < month }?.meters ?: lease?.initial
    val recorded = readings.lastOrNull { YearMonth.from(it.date) == month }
    if (editPeriod != null && !state.canEditReading(room.id, expectedRental, editPeriod)) {
        ErrorState(stringResource(R.string.reading_locked), back)
        return
    }
    val paid = state.isPaid(lease?.rentalId, month)
    var editing by rememberSaveable(room.id) { mutableStateOf(editPeriod != null) }
    val summaryOnly = paid || (recorded != null && !editing)
    if (lease == null || previous == null || summaryOnly) {
        ReadingSummary(
            room,
            recorded?.meters ?: previous,
            back,
            recorded != null && !paid,
            onHistory ?: back
        ) { editing = true }
        return
    }
    val rates = recorded?.rates ?: state.rates(today)
    UtilityReadingsScreen(
        roomNumber = room.number,
        previousElectricityReading = previous.electricity,
        previousWaterReading = previous.water,
        electricityRate = rates.electricity,
        waterRate = rates.water,
        onBackClick = back,
        savedMeters = recorded?.meters,
        savedChanges = recorded?.changes.orEmpty(),
        saving = saving,
        onHistoryClick = onHistory,
        onSaveReadingsClick = { electricity, water, changes ->
            save(lease.rentalId, recorded?.date ?: today, Meters(electricity, water), changes)
        }
    )
}

private fun dashboardState(state: RentalSnapshot): LandlordDashboardUiState.Content {
    val month = YearMonth.now()
    val activeRentalIds = state.rentals.filter { it.checkOut == null }.map { it.rentalId }.toSet()
    val currentBills = state.bills.filter {
        it.period == month.toString() &&
            it.rentalId in activeRentalIds
    }
    val unpaid = currentBills.filterNot { it.paid }
    val roomsById = state.rooms.associateBy { it.id }
    val rentalsById = state.rentals.associateBy { it.rentalId }
    val electricityHistory = state.monthlyElectricity(
        state.rentals.map {
            it.rentalId
        }.toSet(),
        month
    )
        .map { ElectricityBar(it.monthLabel, it.kwh) }
    return LandlordDashboardUiState.Content(
        billingMonth = month.format(monthFormat),
        collected = currentBills.filter { it.paid }.sumOf { it.total },
        totalDue = currentBills.sumOf { it.total },
        occupiedCount = state.rooms.count { it.occupied },
        totalRooms = state.rooms.size,
        vacantRoomNumbers = state.rooms.filterNot { it.occupied }.map { it.number },
        unpaidRooms = unpaid.mapNotNull { bill ->
            val rental = rentalsById[bill.rentalId] ?: return@mapNotNull null
            val room = roomsById[rental.roomId] ?: return@mapNotNull null
            UnpaidRoomUi(room.id, room.number, rental.tenant, periodLabel(bill.period), bill.total)
        },
        unpaidTotal = unpaid.sumOf { it.total },
        missingUtilityRooms = state.rooms.mapNotNull { room ->
            val rental = state.active(room.id) ?: return@mapNotNull null
            val recorded = state.readings[rental.rentalId].orEmpty().any {
                YearMonth.from(it.date) ==
                    month
            }
            if (recorded) null else MissingUtilityRoomUi(room.id, room.number, rental.tenant)
        },
        damagedOrLostItems = state.inventory.flatMap { (id, items) ->
            val room = roomsById[id]
            items.filter { it.condition != ItemCondition.GOOD }.map { item ->
                DamagedItemUi(id, item.id, room?.number, item.name, item.condition, room?.tenant)
            }
        },
        electricityHistory = electricityHistory
    )
}
