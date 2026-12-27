package com.example.rentalapp.ui.landlord.rooms

import androidx.annotation.StringRes
import com.example.rentalapp.R

/** Status filter of the room list. */
internal enum class RoomFilter(@param:StringRes val labelRes: Int) {
    ALL(R.string.filter_all),
    OCCUPIED(R.string.room_status_occupied),
    VACANT(R.string.room_status_vacant);

    fun matches(room: RoomUiModel): Boolean = when (this) {
        ALL -> true
        OCCUPIED -> room.occupied
        VACANT -> !room.occupied
    }
}
