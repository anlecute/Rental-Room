package com.example.rentalapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.rentalapp.data.local.entity.SettlementEntity
import com.example.rentalapp.data.local.entity.SettlementLineEntity

@Dao
interface SettlementDao {
    @Query("SELECT * FROM settlements WHERE rental_id = :rentalId")
    suspend fun getByRental(rentalId: String): SettlementEntity?

    @Query("SELECT * FROM settlement_lines WHERE rental_id = :rentalId")
    suspend fun getLines(rentalId: String): List<SettlementLineEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSettlement(settlement: SettlementEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLine(line: SettlementLineEntity)
}
