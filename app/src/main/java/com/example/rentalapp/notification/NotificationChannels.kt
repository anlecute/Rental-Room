package com.example.rentalapp.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.example.rentalapp.R

object NotificationChannels {
    const val MAINTENANCE = "rental_maintenance"
    const val BILLS = "rental_bills"
    const val REMINDERS = "rental_reminders"

    fun create(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channels = listOf(
                NotificationChannel(
                    MAINTENANCE,
                    context.getString(R.string.notification_channel_maintenance),
                    NotificationManager.IMPORTANCE_DEFAULT
                ),
                NotificationChannel(
                    BILLS,
                    context.getString(R.string.notification_channel_bills),
                    NotificationManager.IMPORTANCE_DEFAULT
                ),
                NotificationChannel(
                    REMINDERS,
                    context.getString(R.string.notification_channel_reminders),
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
            NotificationManagerCompat.from(context).createNotificationChannels(channels)
        }
    }
}
