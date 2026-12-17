package com.example.rentalapp.di

import com.example.rentalapp.data.repository.InMemoryMaintenanceRepository
import com.example.rentalapp.data.repository.MaintenanceRepository
import com.example.rentalapp.data.repository.RoomItemRepository
import com.example.rentalapp.data.repository.RoomNumberRepository
import com.example.rentalapp.data.repository.SampleRoomItemRepository
import com.example.rentalapp.data.repository.SampleRoomNumberRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Chooses the implementation of each repository. */
@Module
@InstallIn(SingletonComponent::class)
interface DataModule {
    @Binds
    fun bindRoomNumberRepository(repository: SampleRoomNumberRepository): RoomNumberRepository

    @Binds
    fun bindRoomItemRepository(repository: SampleRoomItemRepository): RoomItemRepository

    companion object {
        /** A singleton, because the requests live only in this instance. */
        @Provides
        @Singleton
        fun provideMaintenanceRepository(): MaintenanceRepository = InMemoryMaintenanceRepository()
    }
}
