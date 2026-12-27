package com.example.rentalapp.notification.worker

import android.content.Context
import androidx.core.content.edit
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.rentalapp.data.preferences.PreferenceKeys
import com.example.rentalapp.data.preferences.RentalPreferencesStore
import com.example.rentalapp.data.repository.RentalDatabase
import com.example.rentalapp.notification.NotificationHelper
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.first

class UtilityReminderWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val preferences = RentalPreferencesStore.get(applicationContext).data.first()
        val enabled = (preferences[PreferenceKeys.ENABLE_NOTIFICATIONS] ?: true) &&
            (preferences[PreferenceKeys.UTILITY_REMINDERS] ?: true)
        val reminderDay = (preferences[PreferenceKeys.REMINDER_DAY] ?: 1).coerceIn(1, 28)
        if (!enabled || LocalDate.now().dayOfMonth != reminderDay) return Result.success()
        val period = YearMonth.now().toString()
        val database = RentalDatabase(applicationContext)
        database.readableDatabase.rawQuery(
            "SELECT r.room_id,r.id FROM rentals r " +
                "WHERE r.finish IS NULL AND NOT EXISTS (" +
                "SELECT 1 FROM readings rd WHERE rd.rental_id=r.id AND rd.period=?)",
            arrayOf(period)
        ).use { cursor ->
            val roomIndex = cursor.getColumnIndexOrThrow("room_id")
            val rentalIndex = cursor.getColumnIndexOrThrow("id")
            while (cursor.moveToNext()) {
                val roomId = cursor.getString(roomIndex)
                val rentalId = cursor.getString(rentalIndex)
                val key = "utility_reminder_${rentalId}_$period"
                val lastSent = applicationContext.getSharedPreferences(
                    "notification_state",
                    Context.MODE_PRIVATE
                ).getString(key, null)
                if (lastSent != period) {
                    NotificationHelper(applicationContext).show(
                        id = key.hashCode(),
                        channel = com.example.rentalapp.notification.NotificationChannels.REMINDERS,
                        title = applicationContext.getString(
                            com.example.rentalapp.R.string.notification_utility_reminder_title
                        ),
                        message = applicationContext.getString(
                            com.example.rentalapp.R.string.notification_utility_reminder_message
                        ),
                        extras = mapOf(
                            "notification_page" to "READING",
                            "notification_room_id" to roomId,
                            "notification_rental_id" to rentalId
                        )
                    )
                    applicationContext.getSharedPreferences(
                        "notification_state",
                        Context.MODE_PRIVATE
                    ).edit {
                        putString(key, period)
                    }
                }
            }
        }
        database.close()
        return Result.success()
    }
}
