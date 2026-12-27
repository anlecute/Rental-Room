package com.example.rentalapp.ui.landlord.rooms

import androidx.annotation.StringRes
import com.example.rentalapp.R

/** Modules that Room Details links to. */
enum class RoomSection(@param:StringRes val labelRes: Int) {
    INVENTORY(R.string.inventory_list_title),
    UTILITIES(R.string.utilities_list_title),
    BILLS(R.string.landlord_bill_list_title),
    MAINTENANCE(R.string.landlord_maintenance_list_title)
}
