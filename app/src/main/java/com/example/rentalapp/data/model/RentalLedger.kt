package com.example.rentalapp.data.model

import java.time.LocalDate

/** The initial meter values stay with the lease even after monthly readings are saved. */
data class Rental(
    val rentalId: String,
    val roomId: String,
    val tenant: String,
    val checkIn: LocalDate?,
    val deposit: Long?,
    val initial: Meters?,
    val checkOut: LocalDate? = null
)

data class Meters(val electricity: Long, val water: Long) {
    init {
        require(electricity >= 0 && water >= 0)
    }

    fun costTo(end: Meters, rates: Meters): Long = usageTo(end, emptyList()).chargeAt(rates)
}

data class RentalBill(
    val id: String,
    val rentalId: String,
    val period: String,
    val rent: Long,
    val utilities: Long,
    val paid: Boolean,
    val extraCharges: List<BillCharge> = emptyList()
) {
    val total: Long get() = extraCharges.fold(Math.addExact(rent, utilities)) { total, charge ->
        Math.addExact(total, charge.amount)
    }
}

enum class BillChargeType {
    INTERNET,
    PARKING,
    CLEANING,
    OTHER
}

data class BillCharge(
    val id: String,
    val billId: String,
    val type: BillChargeType,
    val label: String,
    val amount: Long
) {
    init {
        require(id.isNotBlank() && billId.isNotBlank())
        require(label.isNotBlank())
        require(amount >= 0)
    }
}

data class RoomAsset(
    val id: String,
    val name: String,
    val condition: ItemCondition,
    val quantity: Int = 1,
    val owner: String? = null,
    val notes: String? = null
)

data class RentalCharges(
    val rental: Rental,
    val previous: Meters,
    val rates: Meters,
    val bills: List<RentalBill>,
    val repairs: List<MaintenanceRequest>,
    val inventory: List<RoomAsset>,
    val lastReading: LocalDate? = null
)

data class Settlement(
    val charges: RentalCharges,
    val date: LocalDate,
    val finalMeters: Meters,
    val inspected: List<RoomAsset>,
    val approvedRepairs: Map<String, Long>
) {
    val utilityCost = charges.previous.costTo(finalMeters, charges.rates)
    val unpaidBills = charges.bills.filterNot { it.paid }
    val unpaid = unpaidBills.fold(0L) { sum, bill -> Math.addExact(sum, bill.total) }
    val deductions = approvedRepairs.values.fold(0L) { sum, amount -> Math.addExact(sum, amount) }
    val balance = Math.subtractExact(
        requireNotNull(charges.rental.deposit),
        Math.addExact(utilityCost, Math.addExact(unpaid, deductions))
    )

    init {
        val rental = charges.rental
        require(rental.checkOut == null && !date.isBefore(requireNotNull(rental.checkIn)))
        require(charges.lastReading?.isAfter(date) != true)
        require(charges.inventory.map { it.id } == inspected.map { it.id })
        require(
            charges.bills.all {
                it.rentalId == rental.rentalId && it.rent >= 0 &&
                    it.utilities >= 0
            }
        )
        require(charges.bills.distinctBy { it.id }.size == charges.bills.size)
        require(
            approvedRepairs.all { (id, amount) ->
                charges.repairs.any {
                    it.id == id && it.roomId == rental.roomId &&
                        it.status == MaintenanceStatus.COMPLETED &&
                        amount > 0 && amount <= (it.actualCost ?: 0)
                }
            }
        )
    }
}
