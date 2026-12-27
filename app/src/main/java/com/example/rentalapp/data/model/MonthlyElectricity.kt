package com.example.rentalapp.data.model

/**
 * Electricity used in one month.
 *
 * @property monthLabel short month label shown under the chart bar, e.g. `Dec`.
 * @property kwh electricity used in kWh.
 */
data class MonthlyElectricity(val monthLabel: String, val kwh: Int)
