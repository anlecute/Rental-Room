package com.example.rentalapp.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.rentalapp.data.local.database.RoomStatusEntity
import com.example.rentalapp.data.local.entity.RoomEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RoomDao {
    @Query(
        "SELECT rooms.*, rentals.id AS rental_id, tenant, phone, national_id, start, deposit, " +
            "CASE WHEN EXISTS(" +
            "SELECT 1 FROM bills WHERE rental_id=rentals.id AND paid_at IS NULL" +
            ") THEN 'Unpaid' " +
            "WHEN EXISTS(" +
            "SELECT 1 FROM bills WHERE rental_id=rentals.id" +
            ") THEN 'Paid' " +
            "ELSE legacy_payment END AS payment " +
            "FROM rooms LEFT JOIN rentals ON rooms.id=rentals.room_id AND finish IS NULL ORDER BY number"
    )
    fun observeRooms(): Flow<List<RoomStatusEntity>>

    @Query("SELECT * FROM rooms WHERE id = :id")
    suspend fun getById(id: String): RoomEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(room: RoomEntity)

    @Update
    suspend fun update(room: RoomEntity)

    @Delete
    suspend fun delete(room: RoomEntity)

    @Query("DELETE FROM rooms WHERE id = :id")
    suspend fun deleteById(id: String): Int
}
