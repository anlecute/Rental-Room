package com.example.rentalapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.rentalapp.data.local.entity.RentalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RentalDao {
    @Query("SELECT * FROM rentals WHERE room_id = :roomId AND finish IS NULL")
    fun observeActiveByRoom(roomId: String): Flow<RentalEntity?>

    @Query("SELECT * FROM rentals WHERE id = :id")
    suspend fun getById(id: String): RentalEntity?

    @Query("SELECT * FROM rentals ORDER BY rowid DESC")
    fun observeHistory(): Flow<List<RentalEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(rental: RentalEntity)

    @Update
    suspend fun update(rental: RentalEntity)

    @Query("UPDATE rentals SET finish = :finish WHERE id = :id AND finish IS NULL")
    suspend fun checkOut(id: String, finish: String): Int
}
