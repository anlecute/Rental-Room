package com.example.rentalapp.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import com.example.rentalapp.ui.theme.AppSizes

/**
 * Shape of one row in a list that looks like one card: only the first and last rows have round
 * outer corners.
 */
internal fun cardSliceShape(isFirst: Boolean, isLast: Boolean): Shape {
    val square = RoundedCornerShape(0)
    val round = RoundedCornerShape(AppSizes.cardRadius)
    val top = if (isFirst) round else square
    val bottom = if (isLast) round else square
    return RoundedCornerShape(
        topStart = top.topStart,
        topEnd = top.topEnd,
        bottomEnd = bottom.bottomEnd,
        bottomStart = bottom.bottomStart
    )
}
