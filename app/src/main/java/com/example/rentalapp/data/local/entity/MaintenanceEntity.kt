package com.example.rentalapp.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "repairs",
    foreignKeys = [
        ForeignKey(entity = RoomEntity::class, parentColumns = ["id"], childColumns = ["room_id"]),
        ForeignKey(
            entity = RentalEntity::class,
            parentColumns = ["room_id", "id"],
            childColumns = ["room_id", "rental_id"]
        ),
        ForeignKey(
            entity = InventoryEntity::class,
            parentColumns = ["id", "room_id"],
            childColumns = ["item_id", "room_id"]
        )
    ],
    indices = [
        Index(value = ["rental_id", "room_id"]),
        Index(value = ["room_id"]),
        Index(value = ["room_id", "rental_id"]),
        Index(
            name = "repairs_by_rental",
            value = ["rental_id", "room_id"]
        ),
        Index(value = ["item_id", "room_id"])
    ]
)
data class MaintenanceEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "room_id") val roomId: String,
    @ColumnInfo(name = "rental_id") val rentalId: String?,
    @ColumnInfo(name = "item_id") val itemId: String?,
    @ColumnInfo(name = "name") val itemName: String,
    @ColumnInfo(name = "condition") val condition: String?,
    @ColumnInfo(name = "description") val description: String,
    @ColumnInfo(name = "created") val created: String,
    @ColumnInfo(name = "updated") val updated: String,
    @ColumnInfo(name = "status") val status: String,
    @ColumnInfo(name = "estimated") val estimatedCost: Long?,
    @ColumnInfo(name = "actual") val actualCost: Long?,
    @ColumnInfo(name = "notes") val notes: String?
)
