package com.example.rentalapp.ui.bills

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.rentalapp.R
import com.example.rentalapp.data.model.BillCharge
import com.example.rentalapp.data.model.RentalBill
import com.example.rentalapp.data.repository.RentalSnapshot
import com.example.rentalapp.data.repository.billingLabel
import com.example.rentalapp.ui.components.StatusBadge
import com.example.rentalapp.ui.components.StatusTone
import com.example.rentalapp.ui.components.formatVnd
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.Primary
import com.example.rentalapp.ui.theme.TextPrimary
import com.example.rentalapp.ui.theme.TextSecondary
import java.time.YearMonth

/** Formats `YYYY-MM` period strings into `MM/yyyy`, or returns [period] as-is if already formatted. */
fun formatBillingMonth(period: String): String = runCatching {
    YearMonth.parse(period).billingLabel()
}.getOrDefault(period)

/** Holds the resolved electricity and water costs for a [RentalBill], when readings exist. */
data class BillUtilityBreakdown(val electricityCost: Long?, val waterCost: Long?)

/** Derives electricity and water costs for [bill] from [snapshot] readings when available. */
fun RentalSnapshot.utilityBreakdownFor(bill: RentalBill): BillUtilityBreakdown {
    val lease = rentals.find { it.rentalId == bill.rentalId }
    val leaseReadings = readings[bill.rentalId].orEmpty()
    val current = leaseReadings.lastOrNull { YearMonth.from(it.date).toString() == bill.period }
    val prior = leaseReadings.lastOrNull { YearMonth.from(it.date).toString() < bill.period }
    val prevMeters = prior?.meters ?: lease?.initial
    return if (current != null && prevMeters != null) {
        val usage = current.usageFrom(prevMeters)
        val electricityCost = Math.multiplyExact(usage.electricity, current.rates.electricity)
        val waterCost = Math.multiplyExact(usage.water, current.rates.water)
        if (electricityCost + waterCost == bill.utilities) {
            BillUtilityBreakdown(electricityCost, waterCost)
        } else {
            BillUtilityBreakdown(null, null)
        }
    } else {
        BillUtilityBreakdown(null, null)
    }
}

@Composable
fun BillStatusBadge(isPaid: Boolean, modifier: Modifier = Modifier, isSettled: Boolean = false) {
    if (isSettled) {
        StatusBadge(
            text = stringResource(R.string.bill_settled),
            tone = StatusTone.SUCCESS,
            modifier = modifier
        )
        return
    }
    StatusBadge(
        text = stringResource(
            if (isPaid) R.string.bill_status_paid else R.string.bill_status_unpaid
        ),
        tone = if (isPaid) StatusTone.SUCCESS else StatusTone.WARNING,
        modifier = modifier
    )
}

@Composable
fun BillBreakdownCard(
    rentAmount: Long,
    electricityAmount: Long?,
    waterAmount: Long?,
    utilitiesAmount: Long,
    totalAmount: Long,
    modifier: Modifier = Modifier,
    extraCharges: List<BillCharge> = emptyList()
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppSizes.cardRadius),
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Column(
            modifier = Modifier.padding(AppSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
        ) {
            Text(
                text = stringResource(R.string.bill_breakdown_section),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )

            BillSummaryLine(
                label = stringResource(R.string.bill_item_rent),
                value = formatVnd(rentAmount)
            )
            if (electricityAmount != null && waterAmount != null) {
                BillSummaryLine(
                    label = stringResource(R.string.electricity),
                    value = formatVnd(electricityAmount)
                )
                BillSummaryLine(
                    label = stringResource(R.string.water),
                    value = formatVnd(waterAmount)
                )
            } else {
                BillSummaryLine(
                    label = stringResource(R.string.bill_utilities_label),
                    value = formatVnd(utilitiesAmount)
                )
            }
            extraCharges.forEach { charge ->
                BillSummaryLine(charge.label, formatVnd(charge.amount))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.bill_total),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
                Text(
                    text = formatVnd(totalAmount),
                    style = MaterialTheme.typography.titleMedium,
                    color = Primary
                )
            }
        }
    }
}

@Composable
fun BillSummaryLine(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary
        )
    }
}
