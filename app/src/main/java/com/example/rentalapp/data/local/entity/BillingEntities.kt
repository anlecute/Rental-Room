package com.example.rentalapp.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "bills",
    foreignKeys = [
        ForeignKey(
            entity = RentalEntity::class,
            parentColumns = ["id"],
            childColumns = ["rental_id"]
        )
    ],
    indices = [Index(value = ["rental_id", "period"], unique = true)]
)
data class BillEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "rental_id") val rentalId: String,
    @ColumnInfo(name = "period") val period: String,
    @ColumnInfo(name = "rent") val rent: Long,
    @ColumnInfo(name = "utilities") val utilities: Long,
    @ColumnInfo(name = "paid_at") val paidAt: String?
)

@Entity(
    tableName = "bill_charges",
    foreignKeys = [
        ForeignKey(
            entity = BillEntity::class,
            parentColumns = ["id"],
            childColumns = ["bill_id"]
        )
    ],
    indices = [Index(value = ["bill_id"])]
)
data class BillChargeEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "bill_id") val billId: String,
    @ColumnInfo(name = "kind") val kind: String,
    @ColumnInfo(name = "label") val label: String,
    @ColumnInfo(name = "amount") val amount: Long
)
