package com.example.rentalapp.di

import android.content.Context
import com.example.rentalapp.data.repository.DemoTenantRoomRepository
import com.example.rentalapp.data.repository.InventoryRepository
import com.example.rentalapp.data.repository.MaintenanceRepository
import com.example.rentalapp.data.repository.PropertyRepository
import com.example.rentalapp.data.repository.RentalRepository
import com.example.rentalapp.data.repository.RoomItemRepository
import com.example.rentalapp.data.repository.RoomNumberRepository
import com.example.rentalapp.data.repository.SqliteInventoryRepository
import com.example.rentalapp.data.repository.SqlitePropertyRepository
import com.example.rentalapp.data.repository.TenantRoomRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Chooses the implementation of each repository. Rooms, room items and maintenance requests come from
 * the one SQLite database, so every screen sees the same rooms, bills, inventory and requests.
 * Room owns the v5 database schema after the legacy SQLite repository completes v1-v4 migration.
 *
 * The SQLite data appears after `RentalRepository.load()`, which `RentalWorkspace` calls when the app starts.
 */
@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides
    fun provideRentalRepository(@ApplicationContext context: Context): RentalRepository =
        RentalRepository.shared(context)

    @Provides
    fun provideRoomNumberRepository(repository: RentalRepository): RoomNumberRepository = repository

    @Provides
    fun provideRoomItemRepository(repository: RentalRepository): RoomItemRepository = repository

    @Provides
    fun provideMaintenanceRepository(repository: RentalRepository): MaintenanceRepository =
        repository

    @Provides
    @Singleton
    fun provideDemoTenantRoomRepository(repository: RentalRepository): DemoTenantRoomRepository =
        DemoTenantRoomRepository(repository.snapshots)

    @Provides
    fun provideTenantRoomRepository(repository: DemoTenantRoomRepository): TenantRoomRepository =
        repository

    @Provides
    fun providePropertyRepository(repository: RentalRepository): PropertyRepository =
        SqlitePropertyRepository(repository)

    @Provides
    fun provideInventoryRepository(repository: RentalRepository): InventoryRepository =
        SqliteInventoryRepository(repository)
}
