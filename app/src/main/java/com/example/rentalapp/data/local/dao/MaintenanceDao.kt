package com.example.rentalapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.rentalapp.data.local.entity.MaintenanceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MaintenanceDao {
    @Query("SELECT * FROM repairs ORDER BY created DESC")
    fun observeRequests(): Flow<List<MaintenanceEntity>>

    @Query("SELECT * FROM repairs WHERE room_id = :roomId ORDER BY created DESC")
    fun observeByRoom(roomId: String): Flow<List<MaintenanceEntity>>

    @Query("SELECT * FROM repairs WHERE rental_id = :rentalId ORDER BY created DESC")
    fun observeByRental(rentalId: String): Flow<List<MaintenanceEntity>>

    @Query("SELECT * FROM repairs WHERE id = :id")
    suspend fun getById(id: String): MaintenanceEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(request: MaintenanceEntity)

    @Update
    suspend fun update(request: MaintenanceEntity)
}
