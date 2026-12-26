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
import kotlinx.coroutines.flow.first

class PaymentReminderWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val preferences = RentalPreferencesStore.get(applicationContext).data.first()
        val enabled =
            (preferences[PreferenceKeys.ENABLE_NOTIFICATIONS] ?: true) &&
                (preferences[PreferenceKeys.PAYMENT_REMINDERS] ?: true)
        val reminderDay =
            (preferences[PreferenceKeys.REMINDER_DAY] ?: 1).coerceIn(1, 28)
        if (!enabled || LocalDate.now().dayOfMonth != reminderDay) return Result.success()
        val helper = RentalDatabase(applicationContext)
        helper.readableDatabase.rawQuery(
            "SELECT b.id,b.rental_id,r.room_id FROM bills b " +
                "JOIN rentals r ON r.id=b.rental_id " +
                "WHERE b.paid_at IS NULL AND r.finish IS NULL",
            null
        ).use { cursor ->
            val indexId = cursor.getColumnIndexOrThrow("id")
            val indexRental = cursor.getColumnIndexOrThrow("rental_id")
            val indexRoom = cursor.getColumnIndexOrThrow("room_id")
            while (cursor.moveToNext()) {
                val billId = cursor.getString(indexId)
                val rentalId = cursor.getString(indexRental)
                val roomId = cursor.getString(indexRoom)
                val key = "payment_reminder_$billId"
                val lastSent = applicationContext.getSharedPreferences(
                    "notification_state",
                    Context.MODE_PRIVATE
                ).getString(key, null)
                val today = LocalDate.now().toString()
                if (lastSent != today) {
                    NotificationHelper(applicationContext).show(
                        id = billId.hashCode(),
                        channel = com.example.rentalapp.notification.NotificationChannels.REMINDERS,
                        title = applicationContext.getString(
                            com.example.rentalapp.R.string.notification_payment_reminder_title
                        ),
                        message = applicationContext.getString(
                            com.example.rentalapp.R.string.notification_payment_reminder_message
                        ),
                        extras = mapOf(
                            "notification_page" to "BILL_DETAILS",
                            "notification_bill_id" to billId,
                            "notification_room_id" to roomId,
                            "notification_rental_id" to rentalId
                        )
                    )
                    applicationContext.getSharedPreferences(
                        "notification_state",
                        Context.MODE_PRIVATE
                    ).edit {
                        putString(key, today)
                    }
                }
            }
        }
        helper.close()
        return Result.success()
    }
}
