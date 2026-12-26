package com.example.rentalapp.notification

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.rentalapp.notification.worker.PaymentReminderWorker
import com.example.rentalapp.notification.worker.UtilityReminderWorker
import java.util.concurrent.TimeUnit

object NotificationScheduler {
    private const val PAYMENT_WORK = "payment-reminder-daily"
    private const val UTILITY_WORK = "utility-reminder-daily"

    fun schedule(context: Context) {
        val payment = PeriodicWorkRequestBuilder<PaymentReminderWorker>(24, TimeUnit.HOURS).build()
        val utility = PeriodicWorkRequestBuilder<UtilityReminderWorker>(24, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).apply {
            enqueueUniquePeriodicWork(
                PAYMENT_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                payment
            )
            enqueueUniquePeriodicWork(
                UTILITY_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                utility
            )
        }
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).apply {
            cancelUniqueWork(PAYMENT_WORK)
            cancelUniqueWork(UTILITY_WORK)
        }
    }
}
