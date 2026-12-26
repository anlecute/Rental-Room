package com.example.rentalapp.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.example.rentalapp.data.local.database.RoomStatusEntity

@Dao
interface DashboardDao {
    @Query("SELECT COUNT(*) FROM rooms")
    suspend fun roomCount(): Int

    @Query(
        "SELECT COUNT(*) FROM rooms WHERE id IN (SELECT room_id FROM rentals WHERE finish IS NULL)"
    )
    suspend fun occupiedCount(): Int

    @Query(
        "SELECT rooms.*, rentals.id AS rental_id, tenant, phone, national_id, start, deposit, " +
            "CASE WHEN EXISTS(" +
            "SELECT 1 FROM bills WHERE rental_id=rentals.id AND paid_at IS NULL" +
            ") THEN 'Unpaid' " +
            "WHEN EXISTS(" +
            "SELECT 1 FROM bills WHERE rental_id=rentals.id" +
            ") THEN 'Paid' " +
            "ELSE legacy_payment END AS payment " +
            "FROM rooms LEFT JOIN rentals ON rooms.id=rentals.room_id AND finish IS NULL"
    )
    suspend fun roomStatuses(): List<RoomStatusEntity>

    @Query("SELECT COALESCE(SUM(rent + utilities), 0) FROM bills WHERE paid_at IS NOT NULL")
    suspend fun collectedAmount(): Long

    @Query("SELECT COALESCE(SUM(rent + utilities), 0) FROM bills WHERE paid_at IS NULL")
    suspend fun outstandingAmount(): Long
}
