package com.example.rentalapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.rentalapp.data.local.entity.MeterChangeEntity
import com.example.rentalapp.data.local.entity.UtilityRateEntity
import com.example.rentalapp.data.local.entity.UtilityReadingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UtilityDao {
    @Query("SELECT * FROM rates")
    fun observeRates(): Flow<List<UtilityRateEntity>>

    @Query("SELECT * FROM readings WHERE rental_id = :rentalId ORDER BY period")
    fun observeReadings(rentalId: String): Flow<List<UtilityReadingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReading(reading: UtilityReadingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRate(rate: UtilityRateEntity)

    @Query("DELETE FROM meter_changes WHERE rental_id = :rentalId AND period = :period")
    suspend fun deleteMeterChanges(rentalId: String, period: String)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMeterChange(change: MeterChangeEntity)
}
