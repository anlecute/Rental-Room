package com.example.rentalapp.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(tableName = "rates")
data class UtilityRateEntity(
    @PrimaryKey @ColumnInfo(name = "period") val period: String,
    @ColumnInfo(name = "electricity") val electricity: Long,
    @ColumnInfo(name = "water") val water: Long
)

@Entity(
    tableName = "readings",
    primaryKeys = ["rental_id", "period"],
    foreignKeys = [
        ForeignKey(
            entity = RentalEntity::class,
            parentColumns = ["id"],
            childColumns = ["rental_id"]
        )
    ]
)
data class UtilityReadingEntity(
    @ColumnInfo(name = "rental_id") val rentalId: String,
    @ColumnInfo(name = "period") val period: String,
    @ColumnInfo(name = "recorded") val recorded: String,
    @ColumnInfo(name = "electricity") val electricity: Long,
    @ColumnInfo(name = "water") val water: Long,
    @ColumnInfo(name = "rate_e") val electricityRate: Long,
    @ColumnInfo(name = "rate_w") val waterRate: Long
)
