package com.example.rentalapp.data.local.database

import androidx.room.ColumnInfo
data class RoomStatusEntity(
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "number") val number: String,
    @ColumnInfo(name = "floor") val floor: Int,
    @ColumnInfo(name = "rent") val rent: Long,
    @ColumnInfo(name = "area") val area: Double?,
    @ColumnInfo(name = "description") val description: String,
    @ColumnInfo(name = "electricity") val electricity: Long?,
    @ColumnInfo(name = "water") val water: Long?,
    @ColumnInfo(name = "rental_id") val rentalId: String?,
    @ColumnInfo(name = "tenant") val tenant: String?,
    @ColumnInfo(name = "phone") val phone: String?,
    @ColumnInfo(name = "national_id") val nationalId: String?,
    @ColumnInfo(name = "start") val start: String?,
    @ColumnInfo(name = "deposit") val deposit: Long?,
    @ColumnInfo(name = "payment") val payment: String?
)
