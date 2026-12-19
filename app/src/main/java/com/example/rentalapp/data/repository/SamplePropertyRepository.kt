package com.example.rentalapp.data.repository

import com.example.rentalapp.data.model.MonthlyElectricity
import com.example.rentalapp.data.model.RoomBill
import com.example.rentalapp.data.model.RoomSummary
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Development data from the mockups, until Rooms, Utilities and Bills have shared repositories. */
class SamplePropertyRepository @Inject constructor() : PropertyRepository {
    override fun observeRooms(): Flow<List<RoomSummary>> = flowOf(sampleRooms)

    override fun observeCurrentBills(): Flow<List<RoomBill>> = flowOf(sampleBills)

    override fun observeBuildingElectricity(): Flow<List<MonthlyElectricity>> =
        flowOf(buildingElectricity)

    override fun observeRoomElectricity(roomId: String): Flow<List<MonthlyElectricity>> =
        flowOf(roomElectricity[roomId].orEmpty())
}

private const val SAMPLE_DEPOSIT = 3_000_000L
private const val SAMPLE_ELECTRICITY_COST = 234_500L
private const val SAMPLE_WATER_COST = 90_000L

private val sampleRooms = listOf(
    RoomSummary("room-101", "P.101", 1, "Tran Thi Mai", SAMPLE_DEPOSIT),
    RoomSummary("room-102", "P.102", 1, "Le Minh Tuan", SAMPLE_DEPOSIT),
    RoomSummary("room-103", "P.103", 1),
    RoomSummary("room-201", "P.201", 2, "Pham Thu Ha", SAMPLE_DEPOSIT),
    RoomSummary("room-202", "P.202", 2, "Hoang Thi Lan", SAMPLE_DEPOSIT),
    RoomSummary("room-203", "P.203", 2, "Nguyen Van An", SAMPLE_DEPOSIT),
    RoomSummary("room-301", "P.301", 3, "Dang Bao Ngoc", SAMPLE_DEPOSIT),
    RoomSummary("room-302", "P.302", 3)
)

private val sampleBills = listOf(
    RoomBill(
        roomId = "room-203",
        billingMonth = "12/2026",
        total = 3_574_500,
        isPaid = false,
        electricityKwh = 67,
        electricityCost = SAMPLE_ELECTRICITY_COST,
        waterM3 = 5,
        waterCost = SAMPLE_WATER_COST
    ),
    RoomBill(
        roomId = "room-201",
        billingMonth = "12/2026",
        total = 3_295_500,
        isPaid = false,
        electricityKwh = 35,
        electricityCost = 123_500,
        waterM3 = 4,
        waterCost = 72_000
    ),
    RoomBill(
        roomId = "room-101",
        billingMonth = "12/2026",
        total = 3_295_500,
        isPaid = true
    ),
    RoomBill(
        roomId = "room-102",
        billingMonth = "12/2026",
        total = 3_574_500,
        isPaid = true,
        electricityKwh = 67,
        electricityCost = SAMPLE_ELECTRICITY_COST,
        waterM3 = 5,
        waterCost = SAMPLE_WATER_COST
    ),
    RoomBill(
        roomId = "room-202",
        billingMonth = "12/2026",
        total = 3_574_500,
        isPaid = true,
        electricityKwh = 67,
        electricityCost = SAMPLE_ELECTRICITY_COST,
        waterM3 = 5,
        waterCost = SAMPLE_WATER_COST
    ),
    RoomBill(
        roomId = "room-301",
        billingMonth = "12/2026",
        total = 3_205_500,
        isPaid = true
    )
)

private val buildingElectricity = listOf(
    MonthlyElectricity("Aug", 342),
    MonthlyElectricity("Sep", 389),
    MonthlyElectricity("Oct", 371),
    MonthlyElectricity("Nov", 415),
    MonthlyElectricity("Dec", 398)
)

private val roomElectricity = mapOf(
    "room-203" to listOf(
        MonthlyElectricity("Aug", 58),
        MonthlyElectricity("Sep", 71),
        MonthlyElectricity("Oct", 64),
        MonthlyElectricity("Nov", 80),
        MonthlyElectricity("Dec", 67)
    )
)
