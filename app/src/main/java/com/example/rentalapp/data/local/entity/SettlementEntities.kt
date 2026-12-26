package com.example.rentalapp.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "settlements",
    foreignKeys = [
        ForeignKey(
            entity = RentalEntity::class,
            parentColumns = ["id"],
            childColumns = ["rental_id"]
        )
    ]
)
data class SettlementEntity(
    @PrimaryKey @ColumnInfo(name = "rental_id") val rentalId: String,
    @ColumnInfo(name = "previous_e") val previousElectricity: Long,
    @ColumnInfo(name = "previous_w") val previousWater: Long,
    @ColumnInfo(name = "final_e") val finalElectricity: Long,
    @ColumnInfo(name = "final_w") val finalWater: Long,
    @ColumnInfo(name = "rate_e") val electricityRate: Long,
    @ColumnInfo(name = "rate_w") val waterRate: Long,
    @ColumnInfo(name = "utility_cost") val utilityCost: Long,
    @ColumnInfo(name = "unpaid") val unpaid: Long,
    @ColumnInfo(name = "deductions") val deductions: Long,
    @ColumnInfo(name = "balance") val balance: Long
)

@Entity(
    tableName = "settlement_lines",
    primaryKeys = ["rental_id", "kind", "source_id"],
    foreignKeys = [
        ForeignKey(
            entity = SettlementEntity::class,
            parentColumns = ["rental_id"],
            childColumns = ["rental_id"]
        )
    ]
)
data class SettlementLineEntity(
    @ColumnInfo(name = "rental_id") val rentalId: String,
    @ColumnInfo(name = "kind") val kind: String,
    @ColumnInfo(name = "source_id") val sourceId: String,
    @ColumnInfo(name = "label") val label: String,
    @ColumnInfo(name = "amount") val amount: Long?,
    @ColumnInfo(name = "condition") val condition: String?
)
