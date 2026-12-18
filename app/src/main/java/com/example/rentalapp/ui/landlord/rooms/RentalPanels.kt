package com.example.rentalapp.ui.landlord.rooms

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.rentalapp.R
import com.example.rentalapp.data.model.Meters
import com.example.rentalapp.data.model.Rental
import com.example.rentalapp.data.model.RentalBill
import com.example.rentalapp.data.repository.Receipt
import com.example.rentalapp.data.repository.RentalSnapshot
import com.example.rentalapp.data.repository.displayDate
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.LandlordBottomBar
import com.example.rentalapp.ui.components.LandlordTab
import com.example.rentalapp.ui.components.PrimaryButton
import com.example.rentalapp.ui.components.SecondaryButton
import com.example.rentalapp.ui.components.formatVnd
import com.example.rentalapp.ui.components.labelRes
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.CardBackground
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
internal fun LedgerPage(
    title: String,
    back: (() -> Unit)?,
    bottom: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        topBar = { AppTopBar(title, onBackClick = back) },
        bottomBar = bottom,
        containerColor = AppBackground
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(
                padding
            ).verticalScroll(rememberScrollState()).padding(AppSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
            content = content
        )
    }
}

@Composable
internal fun LedgerCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppSizes.cardRadius),
        color = CardBackground
    ) {
        Column(
            Modifier.padding(AppSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
internal fun OccupancySummary(state: RentalSnapshot, onTab: (LandlordTab) -> Unit) {
    val occupied = state.rooms.count { it.occupied }
    LedgerPage(
        stringResource(R.string.nav_dashboard),
        null,
        bottom = { LandlordBottomBar(LandlordTab.DASHBOARD, onTab) }
    ) {
        LedgerCard(stringResource(R.string.nav_rooms)) {
            Text(stringResource(R.string.ledger_occupancy, occupied, state.rooms.size - occupied))
        }
        state.rooms.forEach { room ->
            LedgerCard(room.number) {
                Text(room.tenant ?: stringResource(R.string.room_status_vacant))
                room.paymentStatus?.let { Text(it) }
            }
        }
    }
}

@Composable
internal fun RoomInventory(state: RentalSnapshot, room: RoomUiModel, back: () -> Unit) {
    val items = state.inventory[room.id].orEmpty()
    LedgerPage(
        stringResource(
            R.string.room_section_title,
            stringResource(R.string.inventory_list_title),
            room.number
        ),
        back
    ) {
        if (items.isEmpty()) Text(stringResource(R.string.ledger_no_items))
        items.forEach { asset ->
            LedgerCard(asset.name) { Text(stringResource(asset.condition.labelRes)) }
        }
    }
}

@Composable
internal fun RoomRepairs(
    state: RentalSnapshot,
    room: RoomUiModel,
    back: () -> Unit,
    onRequest: (String) -> Unit
) {
    val repairs = state.repairs.map { it.request }.filter { it.roomId == room.id }
    LedgerPage(
        stringResource(
            R.string.room_section_title,
            stringResource(R.string.nav_maintenance),
            room.number
        ),
        back
    ) {
        if (repairs.isEmpty()) Text(stringResource(R.string.maintenance_list_empty))
        repairs.forEach { issue ->
            LedgerCard(issue.itemName) {
                Text(issue.description)
                Text(stringResource(issue.status.labelRes))
                issue.actualCost?.let { Text(formatVnd(it)) }
                SecondaryButton(stringResource(R.string.ledger_view_request), onClick = {
                    onRequest(issue.id)
                })
            }
        }
    }
}

@Composable
internal fun ReadingSummary(
    room: RoomUiModel,
    meters: Meters?,
    back: () -> Unit,
    editable: Boolean,
    edit: () -> Unit
) {
    LedgerPage(stringResource(R.string.utility_readings_room_title, room.number), back) {
        LedgerCard(stringResource(R.string.nav_utilities)) {
            val current =
                meters
                    ?: room.electricityReading?.let { e ->
                        room.waterReading?.let { w -> Meters(e, w) }
                    }
            current?.let { MeterLine(it) }
            when {
                editable -> SecondaryButton(
                    stringResource(R.string.ledger_edit_reading),
                    onClick = edit
                )

                !room.occupied -> Text(stringResource(R.string.room_status_vacant))

                meters == null -> Text(stringResource(R.string.ledger_missing))

                else -> Text(stringResource(R.string.ledger_locked))
            }
        }
    }
}

internal fun periodLabel(period: String): String =
    YearMonth.parse(period).format(DateTimeFormatter.ofPattern("MM/uuuu"))

@Composable
internal fun BillAmounts(bill: RentalBill) {
    Text(stringResource(R.string.ledger_invoice, periodLabel(bill.period), formatVnd(bill.total)))
    Text(
        stringResource(R.string.ledger_bill_parts, formatVnd(bill.rent), formatVnd(bill.utilities))
    )
}

@Composable
internal fun RoomBills(
    state: RentalSnapshot,
    roomId: String?,
    back: () -> Unit,
    onPayment: (String) -> Unit
) {
    var confirming by rememberSaveable { mutableStateOf<String?>(null) }
    val bills = if (roomId == null) state.bills else state.forRoom(roomId)
    LedgerPage(stringResource(R.string.nav_bills), back) {
        if (bills.isEmpty()) Text(stringResource(R.string.ledger_no_bills))
        bills.forEach { bill ->
            val lease = state.rentals.single { it.rentalId == bill.rentalId }
            val room = state.rooms.single { it.id == lease.roomId }
            LedgerCard(stringResource(R.string.ledger_tenant, room.number, lease.tenant)) {
                BillAmounts(bill)
                when {
                    bill.paid -> Text(stringResource(R.string.ledger_paid))

                    lease.checkOut != null -> Text(stringResource(R.string.ledger_closed))

                    else -> PrimaryButton(stringResource(R.string.ledger_mark_paid), onClick = {
                        confirming =
                            bill.id
                    })
                }
            }
        }
    }
    bills.find { it.id == confirming }?.let { bill ->
        AlertDialog(
            onDismissRequest = { confirming = null },
            title = { Text(stringResource(R.string.ledger_mark_paid)) },
            text = { Text(stringResource(R.string.ledger_confirm_paid, formatVnd(bill.total))) },
            confirmButton = {
                TextButton(onClick = {
                    confirming = null
                    onPayment(bill.id)
                }) { Text(stringResource(R.string.confirm)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    confirming = null
                }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
internal fun MeterLine(meters: Meters) {
    Text(stringResource(R.string.ledger_meters, meters.electricity, meters.water))
}

@Composable
internal fun LeaseInfo(lease: Rental) {
    Text(stringResource(R.string.ledger_lease, lease.rentalId))
    Text(
        stringResource(
            R.string.check_in_date_value,
            lease.checkIn?.format(displayDate) ?: stringResource(R.string.not_available)
        )
    )
    lease.checkOut?.let {
        Text(stringResource(R.string.rental_history_check_out, it.format(displayDate)))
    }
    lease.deposit?.let { Text(stringResource(R.string.ledger_deposit, formatVnd(it))) }
    lease.initial?.let {
        Text(stringResource(R.string.ledger_initial))
        MeterLine(it)
    }
}

@Composable
internal fun BalanceLines(cost: Long, bills: Long, deductions: Long, balance: Long) {
    Text(stringResource(R.string.ledger_final_cost, formatVnd(cost)))
    Text(stringResource(R.string.ledger_unpaid, formatVnd(bills)))
    Text(stringResource(R.string.ledger_deductions, formatVnd(deductions)))
    Text(
        stringResource(
            if (balance >= 0) R.string.ledger_refund else R.string.ledger_due,
            formatVnd(kotlin.math.abs(balance))
        ),
        style = MaterialTheme.typography.titleLarge
    )
}

@Composable
internal fun LeaseHistory(state: RentalSnapshot, room: RoomUiModel, back: () -> Unit) {
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val history = state.rentals.filter { it.roomId == room.id && it.checkOut != null }
    val selected = history.find { it.rentalId == selectedId }
    val navigate = { if (selected != null) selectedId = null else back() }
    BackHandler { navigate() }
    LedgerPage(stringResource(R.string.rental_history_room_title, room.number), navigate) {
        if (history.isEmpty()) Text(stringResource(R.string.rental_history_empty))
        if (selected == null) {
            history.forEach { lease ->
                LedgerCard(lease.tenant) {
                    LeaseInfo(lease)
                    SecondaryButton(stringResource(R.string.ledger_detail), onClick = {
                        selectedId =
                            lease.rentalId
                    })
                }
            }
        } else {
            LedgerCard(selected.tenant) { LeaseInfo(selected) }
            val receipt = state.receipts[selected.rentalId]
            if (receipt !=
                null
            ) {
                ReceiptDetails(receipt)
            } else {
                Text(stringResource(R.string.ledger_legacy))
            }
        }
    }
}

@Composable
private fun ReceiptDetails(receipt: Receipt) {
    LedgerCard(stringResource(R.string.nav_utilities)) {
        Text(stringResource(R.string.ledger_previous))
        MeterLine(receipt.previous)
        Text(stringResource(R.string.check_out_readings_section))
        MeterLine(receipt.finalMeters)
        Text(
            stringResource(
                R.string.ledger_rates,
                formatVnd(receipt.rates.electricity),
                formatVnd(receipt.rates.water)
            )
        )
    }
    LedgerCard(stringResource(R.string.check_out_settlement)) {
        receipt.lines.forEach { line ->
            val title = if (line.kind == "bill") periodLabel(line.label) else line.label
            val value =
                line.condition?.let { stringResource(it.labelRes) }
                    ?: formatVnd(requireNotNull(line.amount))
            Text(stringResource(R.string.ledger_line, title, value))
        }
        BalanceLines(receipt.utilityCost, receipt.unpaid, receipt.deductions, receipt.balance)
    }
}
