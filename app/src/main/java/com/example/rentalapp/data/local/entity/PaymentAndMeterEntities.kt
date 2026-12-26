package com.example.rentalapp.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(tableName = "payment_settings")
data class PaymentSettingsEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: Int = 1,
    @ColumnInfo(name = "bank") val bank: String,
    @ColumnInfo(name = "account") val account: String,
    @ColumnInfo(name = "holder") val holder: String
)

@Entity(
    tableName = "meter_changes",
    primaryKeys = ["rental_id", "period", "utility", "position"],
    foreignKeys = [
        ForeignKey(
            entity = UtilityReadingEntity::class,
            parentColumns = ["rental_id", "period"],
            childColumns = ["rental_id", "period"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class MeterChangeEntity(
    @ColumnInfo(name = "rental_id") val rentalId: String,
    @ColumnInfo(name = "period") val period: String,
    @ColumnInfo(name = "utility") val utility: String,
    @ColumnInfo(name = "position") val position: Int,
    @ColumnInfo(name = "old_final") val oldFinal: Long,
    @ColumnInfo(name = "new_initial") val newInitial: Long
)
