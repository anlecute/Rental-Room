package com.example.rentalapp.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "inventory",
    foreignKeys = [
        ForeignKey(entity = RoomEntity::class, parentColumns = ["id"], childColumns = ["room_id"])
    ],
    indices = [Index(value = ["room_id", "id"], unique = true)]
)
data class InventoryEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "room_id") val roomId: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "condition") val condition: String,
    @ColumnInfo(name = "quantity") val quantity: Int = 1,
    @ColumnInfo(name = "owner") val owner: String?,
    @ColumnInfo(name = "notes") val notes: String?,
    @ColumnInfo(name = "active") val active: Int = 1
)
