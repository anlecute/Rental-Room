package com.example.rentalapp.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.rentalapp.data.local.dao.BillDao
import com.example.rentalapp.data.local.dao.DashboardDao
import com.example.rentalapp.data.local.dao.InventoryDao
import com.example.rentalapp.data.local.dao.MaintenanceDao
import com.example.rentalapp.data.local.dao.RentalDao
import com.example.rentalapp.data.local.dao.RoomDao
import com.example.rentalapp.data.local.dao.SettlementDao
import com.example.rentalapp.data.local.dao.UtilityDao
import com.example.rentalapp.data.local.entity.BillChargeEntity
import com.example.rentalapp.data.local.entity.BillEntity
import com.example.rentalapp.data.local.entity.InventoryEntity
import com.example.rentalapp.data.local.entity.MaintenanceEntity
import com.example.rentalapp.data.local.entity.MeterChangeEntity
import com.example.rentalapp.data.local.entity.PaymentSettingsEntity
import com.example.rentalapp.data.local.entity.RentalEntity
import com.example.rentalapp.data.local.entity.RoomEntity
import com.example.rentalapp.data.local.entity.SettlementEntity
import com.example.rentalapp.data.local.entity.SettlementLineEntity
import com.example.rentalapp.data.local.entity.TenantAccountEntity
import com.example.rentalapp.data.local.entity.UtilityRateEntity
import com.example.rentalapp.data.local.entity.UtilityReadingEntity

@Database(
    entities = [
        RoomEntity::class,
        RentalEntity::class,
        InventoryEntity::class,
        UtilityRateEntity::class,
        UtilityReadingEntity::class,
        BillEntity::class,
        BillChargeEntity::class,
        MaintenanceEntity::class,
        SettlementEntity::class,
        SettlementLineEntity::class,
        PaymentSettingsEntity::class,
        MeterChangeEntity::class,
        TenantAccountEntity::class
    ],
    version = 11,
    exportSchema = true
)
abstract class RentalRoomDatabase : RoomDatabase() {
    abstract fun roomDao(): RoomDao
    abstract fun rentalDao(): RentalDao
    abstract fun inventoryDao(): InventoryDao
    abstract fun utilityDao(): UtilityDao
    abstract fun billDao(): BillDao
    abstract fun maintenanceDao(): MaintenanceDao
    abstract fun settlementDao(): SettlementDao
    abstract fun dashboardDao(): DashboardDao
}
