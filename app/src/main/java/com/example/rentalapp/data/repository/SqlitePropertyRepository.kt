package com.example.rentalapp.data.repository

import com.example.rentalapp.data.model.MonthlyElectricity
import com.example.rentalapp.data.model.RoomBill
import com.example.rentalapp.data.model.RoomSummary
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Read-only property data derived from the shared SQLite ledger. */
class SqlitePropertyRepository @Inject constructor(private val repository: RentalRepository) :
    PropertyRepository {
    override fun observeRooms(): Flow<List<RoomSummary>> = repository.snapshots.map { snapshot ->
        snapshot.rooms.map { room ->
            RoomSummary(
                id = room.id,
                number = room.number,
                floor = room.floor,
                tenantName = room.tenant,
                securityDeposit = room.deposit
            )
        }
    }

    override fun observeCurrentBills(): Flow<List<RoomBill>> =
        repository.snapshots.map { snapshot ->
            val month = YearMonth.now()
            snapshot.rentals.filter { it.checkOut == null }.mapNotNull { rental ->
                val bill = snapshot.bills.find {
                    it.rentalId == rental.rentalId && it.period == month.toString()
                } ?: return@mapNotNull null
                val current = snapshot.readings[rental.rentalId].orEmpty()
                    .lastOrNull { YearMonth.from(it.date) == month }
                val previous = snapshot.readings[rental.rentalId].orEmpty()
                    .lastOrNull { YearMonth.from(it.date) < month }?.meters
                    ?: rental.initial
                val usage = previous?.let { current?.usageFrom(it) }
                val electricityUsage = usage?.electricity?.takeIf { it <= Int.MAX_VALUE }?.toInt()
                val waterUsage = usage?.water?.takeIf { it <= Int.MAX_VALUE }?.toInt()
                val electricityCost = electricityUsage?.let {
                    it.toLong() * requireNotNull(current).rates.electricity
                }
                val waterCost = waterUsage?.let {
                    it.toLong() * requireNotNull(current).rates.water
                }
                val matchingCosts = electricityCost != null && waterCost != null &&
                    electricityCost + waterCost == bill.utilities
                RoomBill(
                    roomId = rental.roomId,
                    billingMonth = month.billingLabel(),
                    total = bill.total,
                    isPaid = bill.paid,
                    electricityKwh = electricityUsage.takeIf { matchingCosts },
                    electricityCost = electricityCost.takeIf { matchingCosts } ?: 0,
                    waterM3 = waterUsage.takeIf { matchingCosts },
                    waterCost = waterCost.takeIf { matchingCosts } ?: 0
                )
            }
        }

    override fun observeBuildingElectricity(): Flow<List<MonthlyElectricity>> =
        repository.snapshots.map { snapshot ->
            snapshot.monthlyElectricity(snapshot.rentals.map { it.rentalId }.toSet())
        }

    override fun observeRoomElectricity(roomId: String): Flow<List<MonthlyElectricity>> =
        repository.snapshots.map { snapshot ->
            val activeRentalId = snapshot.active(roomId)?.rentalId ?: return@map emptyList()
            snapshot.monthlyElectricity(setOf(activeRentalId))
        }
}

private const val CHART_MONTHS = 5
internal fun YearMonth.billingLabel(): String = format(monthFormatter)

private val monthFormatter = DateTimeFormatter.ofPattern("MM/yyyy", Locale.US)
private val chartMonthFormatter = DateTimeFormatter.ofPattern("MMM", Locale.US)

internal fun RentalSnapshot.monthlyElectricity(
    rentalIds: Set<String>,
    end: YearMonth = YearMonth.now()
): List<MonthlyElectricity> {
    val start = end.minusMonths(CHART_MONTHS - 1L)
    return (0 until CHART_MONTHS).mapNotNull { index ->
        val period = start.plusMonths(index.toLong())
        val usages = rentalIds.mapNotNull { rentalId ->
            val readings = this.readings[rentalId].orEmpty()
            val current = readings.lastOrNull { YearMonth.from(it.date) == period }
                ?: return@mapNotNull null
            val previous = readings.lastOrNull { YearMonth.from(it.date) < period }?.meters
                ?: rentals.find { it.rentalId == rentalId }?.initial
                ?: return@mapNotNull null
            current.usageFrom(previous).electricity
        }
        if (usages.isEmpty()) return@mapNotNull null
        val total = usages.sum()
        if (total > Int.MAX_VALUE) {
            null
        } else {
            MonthlyElectricity(period.format(chartMonthFormatter), total.toInt())
        }
    }
}
