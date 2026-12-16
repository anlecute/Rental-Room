package com.example.rentalapp.ui.components

import androidx.annotation.StringRes
import com.example.rentalapp.R
import com.example.rentalapp.data.model.ItemCondition

/** Text shown for this condition. */
@get:StringRes
val ItemCondition.labelRes: Int
    get() =
        when (this) {
            ItemCondition.GOOD -> R.string.item_condition_good
            ItemCondition.DAMAGED -> R.string.item_condition_damaged
            ItemCondition.LOST -> R.string.item_condition_lost
        }

/** Badge color for this condition. */
val ItemCondition.tone: StatusTone
    get() =
        when (this) {
            ItemCondition.GOOD -> StatusTone.SUCCESS
            ItemCondition.DAMAGED -> StatusTone.WARNING
            ItemCondition.LOST -> StatusTone.ERROR
        }
