package com.example.rentalapp.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "rentals",
    foreignKeys = [
        ForeignKey(
            entity = RoomEntity::class,
            parentColumns = ["id"],
            childColumns = ["room_id"],
            onDelete = ForeignKey.NO_ACTION
        )
    ],
    indices = [
        Index(
            value = ["room_id", "finish"]
        ),
        Index(value = ["room_id", "id"], unique = true),
        Index(
            name = "one_active_rental",
            value = ["room_id"],
            unique = true
        ),
        Index(
            name = "rentals_by_room",
            value = ["room_id", "finish"]
        )
    ]
)
data class RentalEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "room_id") val roomId: String,
    @ColumnInfo(name = "tenant") val tenant: String,
    @ColumnInfo(name = "phone") val phone: String?,
    @ColumnInfo(name = "national_id") val nationalId: String?,
    @ColumnInfo(name = "start") val start: String?,
    @ColumnInfo(name = "finish") val finish: String?,
    @ColumnInfo(name = "deposit") val deposit: Long?,
    @ColumnInfo(name = "initial_e") val initialElectricity: Long?,
    @ColumnInfo(name = "initial_w") val initialWater: Long?,
    @ColumnInfo(name = "legacy_payment") val legacyPayment: String?
)
