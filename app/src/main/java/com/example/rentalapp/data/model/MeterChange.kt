package com.example.rentalapp.data.model

enum class Utility { ELECTRICITY, WATER }

data class MeterChange(val utility: Utility, val oldFinal: Long, val newInitial: Long) {
    init {
        require(oldFinal >= 0 && newInitial >= 0)
    }
}

/** Sum each physical meter segment, even if the replacement starts above the old register. */
fun Meters.usageTo(end: Meters, changes: List<MeterChange>): Meters {
    fun usage(utility: Utility, initial: Long, final: Long): Long {
        var baseline = initial
        var total = 0L
        for (change in changes) {
            if (change.utility != utility) continue
            require(change.oldFinal >= baseline)
            total = Math.addExact(total, change.oldFinal - baseline)
            baseline = change.newInitial
        }
        require(final >= baseline)
        return Math.addExact(total, final - baseline)
    }
    return Meters(
        usage(Utility.ELECTRICITY, electricity, end.electricity),
        usage(Utility.WATER, water, end.water)
    )
}

fun Meters.chargeAt(rates: Meters): Long = Math.addExact(
    Math.multiplyExact(electricity, rates.electricity),
    Math.multiplyExact(water, rates.water)
)
