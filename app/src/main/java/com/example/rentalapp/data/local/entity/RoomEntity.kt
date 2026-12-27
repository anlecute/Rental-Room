package com.example.rentalapp.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "rooms",
    indices = [Index(value = ["number"], unique = true)]
)
data class RoomEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "number") val number: String,
    @ColumnInfo(name = "floor") val floor: Int,
    @ColumnInfo(name = "rent") val rent: Long,
    @ColumnInfo(name = "area") val area: Double?,
    @ColumnInfo(name = "description") val description: String,
    @ColumnInfo(name = "electricity") val electricity: Long?,
    @ColumnInfo(name = "water") val water: Long?
)
