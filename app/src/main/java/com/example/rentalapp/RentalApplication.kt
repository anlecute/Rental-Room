package com.example.rentalapp

import android.app.Application
import com.example.rentalapp.notification.NotificationChannels
import com.example.rentalapp.notification.NotificationScheduler
import dagger.hilt.android.HiltAndroidApp

/** Starts Hilt. */
@HiltAndroidApp
class RentalApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationChannels.create(this)
        NotificationScheduler.schedule(this)
    }
}
