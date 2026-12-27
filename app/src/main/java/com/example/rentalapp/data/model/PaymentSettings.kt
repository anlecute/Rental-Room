package com.example.rentalapp.data.model

/** Keep account numbers as text so leading zeroes survive persistence and copying. */
data class PaymentSettings(val bank: String, val account: String, val holder: String) {
    val validBank get() = bank.length in 2..100 && bank.any(Char::isLetter) && bank == bank.trim()
    val validAccount get() = account.length in 4..34 && account.all { it in '0'..'9' }
    val validHolder get() = holder.length in 2..100 && holder.any(Char::isLetter) &&
        holder == holder.trim()
    val valid get() = validBank && validAccount && validHolder
}
