package com.example.rentalapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.rentalapp.data.local.entity.BillChargeEntity
import com.example.rentalapp.data.local.entity.BillEntity
import com.example.rentalapp.data.local.entity.PaymentSettingsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BillDao {
    @Query("SELECT * FROM bills ORDER BY period DESC")
    fun observeBills(): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE rental_id = :rentalId ORDER BY period DESC")
    fun observeBillsForRental(rentalId: String): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE id = :id")
    suspend fun getById(id: String): BillEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(bill: BillEntity)

    @Update
    suspend fun update(bill: BillEntity)

    @Query("UPDATE bills SET paid_at = :paidAt WHERE id = :id AND paid_at IS NULL")
    suspend fun markPaid(id: String, paidAt: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCharge(charge: BillChargeEntity)

    @Query("DELETE FROM bill_charges WHERE id = :id")
    suspend fun deleteCharge(id: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePaymentSettings(settings: PaymentSettingsEntity)

    @Query("SELECT * FROM payment_settings WHERE id = 1")
    suspend fun getPaymentSettings(): PaymentSettingsEntity?

    @Query("SELECT * FROM payment_settings WHERE id = 1")
    fun observePaymentSettings(): Flow<PaymentSettingsEntity?>
}
