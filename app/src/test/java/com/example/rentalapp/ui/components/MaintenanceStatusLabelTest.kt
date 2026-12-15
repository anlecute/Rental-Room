package com.example.rentalapp.ui.components

import com.example.rentalapp.R
import com.example.rentalapp.data.model.MaintenanceStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class MaintenanceStatusLabelTest {
    @Test
    fun `each status has its own label`() {
        val labels = MaintenanceStatus.entries.associateWith { it.labelRes }

        assertEquals(
            mapOf(
                MaintenanceStatus.PENDING to R.string.maintenance_status_pending,
                MaintenanceStatus.COMPLETED to R.string.maintenance_status_completed,
            ),
            labels,
        )
    }
}
