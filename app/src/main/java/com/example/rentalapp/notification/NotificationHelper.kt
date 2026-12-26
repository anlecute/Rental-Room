package com.example.rentalapp.notification

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.rentalapp.MainActivity
import com.example.rentalapp.R

class NotificationHelper(private val context: Context) {
    @SuppressLint("MissingPermission")
    fun show(
        id: Int,
        channel: String,
        title: String,
        message: String,
        extras: Map<String, String> = emptyMap()
    ) {
        if (!NotificationPermission.isGranted(context)) return
        NotificationChannels.create(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            extras.forEach { (key, value) -> putExtra(key, value) }
        }
        val pending = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    fun showMaintenanceRequest(requestId: String, roomId: String) {
        show(
            id = requestId.hashCode(),
            channel = NotificationChannels.MAINTENANCE,
            title = context.getString(R.string.notification_maintenance_new_title),
            message = context.getString(R.string.notification_maintenance_new_message),
            extras = mapOf(
                NotificationDestination.EXTRA_PAGE to "UPDATE",
                NotificationDestination.EXTRA_REQUEST_ID to requestId,
                NotificationDestination.EXTRA_ROOM_ID to roomId
            )
        )
    }

    fun showMaintenanceCompleted(requestId: String, roomId: String) {
        show(
            id = ("completed-$requestId").hashCode(),
            channel = NotificationChannels.MAINTENANCE,
            title = context.getString(R.string.notification_maintenance_completed_title),
            message = context.getString(R.string.notification_maintenance_completed_message),
            extras = mapOf(
                NotificationDestination.EXTRA_PAGE to "UPDATE",
                NotificationDestination.EXTRA_REQUEST_ID to requestId,
                NotificationDestination.EXTRA_ROOM_ID to roomId
            )
        )
    }

    fun showNewBill(billId: String, roomId: String, rentalId: String) {
        show(
            id = billId.hashCode(),
            channel = NotificationChannels.BILLS,
            title = context.getString(R.string.notification_bill_new_title),
            message = context.getString(R.string.notification_bill_new_message),
            extras = mapOf(
                NotificationDestination.EXTRA_PAGE to "BILL_DETAILS",
                NotificationDestination.EXTRA_BILL_ID to billId,
                NotificationDestination.EXTRA_ROOM_ID to roomId,
                NotificationDestination.EXTRA_RENTAL_ID to rentalId
            )
        )
    }
}
