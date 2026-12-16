package com.example.rentalapp.ui.components

import androidx.annotation.StringRes
import com.example.rentalapp.R
import com.example.rentalapp.data.model.MaintenanceStatus

/** Text shown for this status. */
@get:StringRes
val MaintenanceStatus.labelRes: Int
    get() =
        when (this) {
            MaintenanceStatus.PENDING -> R.string.maintenance_status_pending
            MaintenanceStatus.COMPLETED -> R.string.maintenance_status_completed
        }

/** Badge color for this status. */
val MaintenanceStatus.tone: StatusTone
    get() =
        when (this) {
            MaintenanceStatus.PENDING -> StatusTone.WARNING
            MaintenanceStatus.COMPLETED -> StatusTone.SUCCESS
        }
