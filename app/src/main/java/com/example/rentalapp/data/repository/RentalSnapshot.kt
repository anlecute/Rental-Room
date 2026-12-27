package com.example.rentalapp.data.repository

import android.database.sqlite.SQLiteDatabase
import com.example.rentalapp.data.model.BillCharge
import com.example.rentalapp.data.model.BillChargeType
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.data.model.MaintenanceRequest
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.data.model.MeterChange
import com.example.rentalapp.data.model.Meters
import com.example.rentalapp.data.model.PaymentSettings
import com.example.rentalapp.data.model.Rental
import com.example.rentalapp.data.model.RentalBill
import com.example.rentalapp.data.model.RentalCharges
import com.example.rentalapp.data.model.RoomAsset
import com.example.rentalapp.data.model.Utility
import com.example.rentalapp.data.model.usageTo
import com.example.rentalapp.ui.landlord.rooms.RoomUiModel
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

data class Reading(
    val date: LocalDate,
    val meters: Meters,
    val rates: Meters,
    val changes: List<MeterChange> = emptyList()
) {
    val period: String get() = YearMonth.from(date).toString()

    fun usageFrom(previous: Meters) = previous.usageTo(meters, changes)
}
data class RepairRecord(val rentalId: String?, val request: MaintenanceRequest)

data class SettlementLine(
    val kind: String,
    val source: String,
    val label: String,
    val amount: Long?,
    val condition: ItemCondition?
)

data class Receipt(
    val previous: Meters,
    val finalMeters: Meters,
    val rates: Meters,
    val utilityCost: Long,
    val unpaid: Long,
    val deductions: Long,
    val balance: Long,
    val lines: List<SettlementLine>
)

data class RentalSnapshot(
    val rooms: List<RoomUiModel>,
    val rentals: List<Rental>,
    val inventory: Map<String, List<RoomAsset>>,
    val readings: Map<String, List<Reading>>,
    val bills: List<RentalBill>,
    val repairs: List<RepairRecord>,
    val receipts: Map<String, Receipt>,
    val tariffs: Map<String, Meters>,
    val payment: PaymentSettings? = null,
    val tenantAccounts: Map<String, String> = emptyMap()
) {
    fun active(roomId: String) = rentals.singleOrNull { it.roomId == roomId && it.checkOut == null }

    fun isPaid(leaseId: String?, month: YearMonth) = bills.any {
        it.rentalId == leaseId && it.period == month.toString() && it.paid
    }

    fun canEditReading(roomId: String, leaseId: String, period: String): Boolean =
        active(roomId)?.rentalId == leaseId &&
            readings[leaseId].orEmpty().any { it.period == period }

    fun activeRequests(roomId: String): List<MaintenanceRequest> {
        val rentalId = active(roomId)?.rentalId ?: return emptyList()
        return repairs.filter { it.rentalId == rentalId && it.request.roomId == roomId }
            .map { it.request }
    }

    fun rates(date: LocalDate): Meters {
        val period = YearMonth.from(date).toString()
        return tariffs.getValue(tariffs.keys.filter { it <= period }.max())
    }

    fun charges(roomId: String, date: LocalDate): RentalCharges? {
        val lease = active(roomId) ?: return null
        val last = readings[lease.rentalId]?.lastOrNull()
        val previous = last?.meters ?: lease.initial
        return previous?.let { baseline ->
            RentalCharges(
                lease,
                baseline,
                rates(date),
                bills.filter { it.rentalId == lease.rentalId },
                repairs.filter { it.rentalId == lease.rentalId }.map { it.request },
                inventory[roomId].orEmpty(),
                last?.date
            )
        }
    }

    fun forRoom(roomId: String): List<RentalBill> {
        val ids = rentals.filter { it.roomId == roomId }.map { it.rentalId }.toSet()
        return bills.filter { it.rentalId in ids }
    }
}

internal fun SQLiteDatabase.snapshot(): RentalSnapshot {
    val replacements = rows("SELECT * FROM meter_changes ORDER BY position") {
        (it.str("rental_id") to it.str("period")) to MeterChange(
            Utility.valueOf(it.str("utility")),
            it.num("old_final"),
            it.num("new_initial")
        )
    }.groupBy({ it.first }, { it.second })
    val chargesByBill = loadCharges()
    return RentalSnapshot(
        payment = rows("SELECT bank,account,holder FROM payment_settings WHERE id=1") {
            PaymentSettings(it.str("bank"), it.str("account"), it.str("holder"))
        }.singleOrNull(),
        tenantAccounts = rows("SELECT rental_id,username FROM tenant_accounts") {
            it.str("rental_id") to it.str("username")
        }.toMap(),
        rooms = loadRooms(),
        rentals = loadRentals(),
        inventory = rows("SELECT * FROM inventory WHERE active=1 ORDER BY name,id") {
            it.str("room_id") to
                RoomAsset(
                    it.str("id"),
                    it.str("name"),
                    ItemCondition.valueOf(it.str("condition")),
                    it.num("quantity").toInt(),
                    it.text("owner"),
                    it.text("notes")
                )
        }.groupBy({ it.first }, { it.second }),
        readings = rows("SELECT * FROM readings ORDER BY period") {
            it.str("rental_id") to Reading(
                LocalDate.parse(it.str("recorded")),
                Meters(it.num("electricity"), it.num("water")),
                Meters(it.num("rate_e"), it.num("rate_w")),
                replacements[it.str("rental_id") to it.str("period")].orEmpty()
            )
        }.groupBy({ it.first }, { it.second }),
        bills = rows("SELECT * FROM bills ORDER BY period DESC,id") {
            val id = it.str("id")
            RentalBill(
                id,
                it.str("rental_id"),
                it.str("period"),
                it.num("rent"),
                it.num("utilities"),
                it.text("paid_at") != null,
                chargesByBill[id].orEmpty()
            )
        },
        repairs = loadRepairs(),
        receipts = loadReceipts(),
        tariffs = rows("SELECT * FROM rates") {
            it.str("period") to
                Meters(it.num("electricity"), it.num("water"))
        }.toMap()
    )
}

private fun SQLiteDatabase.loadRepairs() = rows("SELECT * FROM repairs ORDER BY created DESC,id") {
    RepairRecord(
        it.text("rental_id"),
        MaintenanceRequest(
            it.str("id"), it.str("room_id"), it.text("item_id"), it.str("name"),
            it.text("condition")?.let(ItemCondition::valueOf), it.str("description"),
            Instant.parse(it.str("created")), Instant.parse(it.str("updated")),
            MaintenanceStatus.valueOf(it.str("status")), it.optional("estimated"),
            it.optional("actual"), it.text("notes")
        )
    )
}

private fun SQLiteDatabase.loadReceipts(): Map<String, Receipt> {
    val lines = rows("SELECT * FROM settlement_lines ORDER BY rowid") {
        it.str("rental_id") to SettlementLine(
            it.str("kind"),
            it.str("source_id"),
            it.str("label"),
            it.optional("amount"),
            it.text("condition")?.let(ItemCondition::valueOf)
        )
    }.groupBy({ it.first }, { it.second })
    return rows("SELECT * FROM settlements") {
        it.str("rental_id") to Receipt(
            Meters(it.num("previous_e"), it.num("previous_w")),
            Meters(it.num("final_e"), it.num("final_w")),
            Meters(it.num("rate_e"), it.num("rate_w")),
            it.num("utility_cost"),
            it.num("unpaid"),
            it.num("deductions"),
            it.num("balance"),
            lines[it.str("rental_id")].orEmpty()
        )
    }.toMap()
}

private fun SQLiteDatabase.loadRooms() = rows("SELECT * FROM room_status ORDER BY number") {
    RoomUiModel(
        number = it.str("number"), floor = it.getInt(it.getColumnIndexOrThrow("floor")),
        monthlyRent = it.num("rent"), area = it.text("area")?.toDouble(),
        description = it.str("description"), tenant = it.text("tenant"),
        checkInDate = it.text("start")?.let { date ->
            LocalDate.parse(date).format(displayDate)
        },
        deposit = it.optional("deposit"), paymentStatus = it.text("payment"),
        phone = it.text("phone"), nationalId = it.text("national_id"),
        electricityReading = it.optional(
            "electricity"
        ),
        waterReading = it.optional("water"),
        id = it.str("id")
    )
}

private fun SQLiteDatabase.loadRentals() = rows("SELECT * FROM rentals ORDER BY rowid DESC") {
    val initial = if (it.optional("initial_e") != null &&
        it.optional("initial_w") != null
    ) {
        Meters(it.num("initial_e"), it.num("initial_w"))
    } else {
        null
    }
    Rental(
        it.str("id"),
        it.str("room_id"),
        it.str("tenant"),
        it.text("start")?.let(LocalDate::parse),
        it.optional("deposit"),
        initial,
        it.text("finish")?.let(LocalDate::parse)
    )
}

private fun SQLiteDatabase.loadCharges() = rows("SELECT * FROM bill_charges ORDER BY rowid") {
    it.str("bill_id") to BillCharge(
        it.str("id"),
        it.str("bill_id"),
        BillChargeType.valueOf(it.str("kind")),
        it.str("label"),
        it.num("amount")
    )
}.groupBy({ it.first }, { it.second })
