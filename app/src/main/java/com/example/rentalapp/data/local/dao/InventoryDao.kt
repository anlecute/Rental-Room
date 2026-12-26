package com.example.rentalapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.rentalapp.data.local.entity.InventoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface InventoryDao {
    @Query("SELECT * FROM inventory WHERE room_id = :roomId AND active = 1 ORDER BY name")
    fun observeByRoom(roomId: String): Flow<List<InventoryEntity>>

    @Query("SELECT * FROM inventory WHERE id = :id")
    suspend fun getById(id: String): InventoryEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: InventoryEntity)

    @Update
    suspend fun update(item: InventoryEntity)

    @Query("UPDATE inventory SET active = 0 WHERE id = :id")
    suspend fun deactivate(id: String): Int
}
