package com.example.rentalapp.ui.components

import com.example.rentalapp.R
import com.example.rentalapp.data.model.ItemCondition
import org.junit.Assert.assertEquals
import org.junit.Test

class ItemConditionLabelTest {
    @Test
    fun `each condition has its own label`() {
        assertEquals(
            mapOf(
                ItemCondition.GOOD to R.string.item_condition_good,
                ItemCondition.DAMAGED to R.string.item_condition_damaged,
                ItemCondition.LOST to R.string.item_condition_lost
            ),
            ItemCondition.entries.associateWith { it.labelRes }
        )
    }

    @Test
    fun `good is a success, damaged a warning and lost an error`() {
        assertEquals(StatusTone.SUCCESS, ItemCondition.GOOD.tone)
        assertEquals(StatusTone.WARNING, ItemCondition.DAMAGED.tone)
        assertEquals(StatusTone.ERROR, ItemCondition.LOST.tone)
    }
}
