package com.example.rentalapp.di

import android.content.Context
import com.example.rentalapp.data.repository.FirstOccupiedTenantRoomRepository
import com.example.rentalapp.data.repository.InMemoryInventoryRepository
import com.example.rentalapp.data.repository.InventoryRepository
import com.example.rentalapp.data.repository.MaintenanceRepository
import com.example.rentalapp.data.repository.PropertyRepository
import com.example.rentalapp.data.repository.RentalRepository
import com.example.rentalapp.data.repository.RoomItemRepository
import com.example.rentalapp.data.repository.RoomNumberRepository
import com.example.rentalapp.data.repository.SamplePropertyRepository
import com.example.rentalapp.data.repository.TenantRoomRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Chooses the implementation of each repository. Rooms, room items and maintenance requests come from
 * the one SQLite database, so every screen sees the same rooms and requests. The Dashboard's properties
 * and the inventory still use sample and in-memory data.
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
    fun provideTenantRoomRepository(repository: RentalRepository): TenantRoomRepository =
        FirstOccupiedTenantRoomRepository(repository.snapshots)

    @Provides
    fun providePropertyRepository(repository: SamplePropertyRepository): PropertyRepository =
        repository

    /** A singleton, because the items live only in this instance. */
    @Provides
    @Singleton
    fun provideInventoryRepository(): InventoryRepository = InMemoryInventoryRepository()
}
