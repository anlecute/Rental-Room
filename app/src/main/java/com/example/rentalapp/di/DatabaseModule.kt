package com.example.rentalapp.di

import android.content.Context
import androidx.room.Room
import com.example.rentalapp.data.local.dao.BillDao
import com.example.rentalapp.data.local.dao.DashboardDao
import com.example.rentalapp.data.local.dao.InventoryDao
import com.example.rentalapp.data.local.dao.MaintenanceDao
import com.example.rentalapp.data.local.dao.RentalDao
import com.example.rentalapp.data.local.dao.RoomDao
import com.example.rentalapp.data.local.dao.SettlementDao
import com.example.rentalapp.data.local.dao.UtilityDao
import com.example.rentalapp.data.local.database.DatabaseMigrations
import com.example.rentalapp.data.local.database.RentalRoomDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideRentalRoomDatabase(@ApplicationContext context: Context): RentalRoomDatabase {
        val existing = File(context.noBackupFilesDir, "rental.db").absolutePath
        return Room.databaseBuilder(context, RentalRoomDatabase::class.java, existing)
            .addMigrations(
                DatabaseMigrations.MIGRATION_1_2,
                DatabaseMigrations.MIGRATION_2_3,
                DatabaseMigrations.MIGRATION_3_4,
                DatabaseMigrations.MIGRATION_4_5,
                DatabaseMigrations.MIGRATION_5_6,
                DatabaseMigrations.MIGRATION_6_7,
                DatabaseMigrations.MIGRATION_7_8,
                DatabaseMigrations.MIGRATION_8_9,
                DatabaseMigrations.MIGRATION_9_10,
                DatabaseMigrations.MIGRATION_10_11
            )
            .build()
    }

    @Provides
    fun provideRoomDao(database: RentalRoomDatabase): RoomDao = database.roomDao()

    @Provides
    fun provideRentalDao(database: RentalRoomDatabase): RentalDao = database.rentalDao()

    @Provides
    fun provideInventoryDao(database: RentalRoomDatabase): InventoryDao = database.inventoryDao()

    @Provides
    fun provideUtilityDao(database: RentalRoomDatabase): UtilityDao = database.utilityDao()

    @Provides
    fun provideBillDao(database: RentalRoomDatabase): BillDao = database.billDao()

    @Provides
    fun provideMaintenanceDao(db: RentalRoomDatabase): MaintenanceDao = db.maintenanceDao()

    @Provides
    fun provideSettlementDao(database: RentalRoomDatabase): SettlementDao = database.settlementDao()

    @Provides
    fun provideDashboardDao(database: RentalRoomDatabase): DashboardDao = database.dashboardDao()
}
