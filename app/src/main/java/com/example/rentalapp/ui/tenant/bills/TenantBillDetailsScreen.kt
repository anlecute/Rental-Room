package com.example.rentalapp.ui.tenant.bills

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.rentalapp.R
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.PrimaryButton
import com.example.rentalapp.ui.landlord.bills.BillStatus
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.Primary
import com.example.rentalapp.ui.theme.RentalAppTheme
import com.example.rentalapp.ui.theme.SuccessBackground
import com.example.rentalapp.ui.theme.SuccessText
import com.example.rentalapp.ui.theme.TextPrimary
import com.example.rentalapp.ui.theme.TextSecondary
import com.example.rentalapp.ui.theme.WarningBackground
import com.example.rentalapp.ui.theme.WarningText
import java.text.NumberFormat
import java.util.Locale

@Composable
@ReadOnlyComposable
private fun formatVnd(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US)
    return stringResource(R.string.utility_vnd_format, formatter.format(amount))
}

@Composable
fun TenantBillDetailsScreen(
    modifier: Modifier = Modifier,
    roomNumber: String = "203",
    billingMonth: String = "12/2026",
    dueDate: String = "25/12/2026",
    status: BillStatus = BillStatus.UNPAID,
    rentAmount: Long = 3_500_000L,
    electricityAmount: Long = 420_000L,
    waterAmount: Long = 180_000L,
    otherAmount: Long = 100_000L,
    bankName: String = "Vietcombank",
    bankAccountNumber: String = "0123456789",
    accountHolderName: String = "Rental House",
    onBackClick: () -> Unit = {},
    onPayNowClick: () -> Unit = {}
) {
    val totalAmount = rentAmount + electricityAmount + waterAmount + otherAmount
    val cardShape = RoundedCornerShape(AppSizes.cardRadius)

    val isPaid = status == BillStatus.PAID
    val badgeBg = if (isPaid) SuccessBackground else WarningBackground
    val badgeTextColor = if (isPaid) SuccessText else WarningText
    val badgeText = when (status) {
        BillStatus.PAID -> stringResource(R.string.bill_status_paid)
        BillStatus.UNPAID -> stringResource(R.string.bill_status_unpaid)
        BillStatus.OVERDUE -> stringResource(R.string.bill_status_overdue)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.tenant_bill_details_title),
                onBackClick = onBackClick,
                actions = {
                    Text(
                        text = billingMonth,
                        color = CardBackground,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(end = AppSpacing.screen)
                    )
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(AppSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = cardShape,
                    colors = CardDefaults.cardColors(containerColor = CardBackground)
                ) {
                    Column(
                        modifier = Modifier.padding(AppSpacing.screen),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.utilities_room_label, roomNumber),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Box(
                                modifier = Modifier
                                    .background(badgeBg, RoundedCornerShape(AppSizes.inputRadius))
                                    .padding(
                                        horizontal = AppSpacing.badgeHorizontal,
                                        vertical = AppSpacing.small
                                    )
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeTextColor
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.bill_due_date, dueDate),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = cardShape,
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

                        TenantBillSummaryLine(
                            label = stringResource(R.string.bill_item_rent),
                            value = formatVnd(rentAmount)
                        )
                        TenantBillSummaryLine(
                            label = stringResource(R.string.electricity),
                            value = formatVnd(electricityAmount)
                        )
                        TenantBillSummaryLine(
                            label = stringResource(R.string.water),
                            value = formatVnd(waterAmount)
                        )
                        TenantBillSummaryLine(
                            label = stringResource(R.string.bill_item_other),
                            value = formatVnd(otherAmount)
                        )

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

            if (!isPaid) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = cardShape,
                        colors = CardDefaults.cardColors(containerColor = CardBackground)
                    ) {
                        Column(
                            modifier = Modifier.padding(AppSpacing.screen),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
                        ) {
                            Text(
                                text = stringResource(R.string.bill_payment_info_section),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.bill_payment_bank, bankName),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = stringResource(
                                    R.string.bill_payment_account_number,
                                    bankAccountNumber
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = stringResource(
                                    R.string.bill_payment_account_holder,
                                    accountHolderName
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }

                item {
                    PrimaryButton(
                        text = stringResource(R.string.bill_pay_now),
                        onClick = onPayNowClick
                    )
                }
            }
        }
    }
}

@Composable
private fun TenantBillSummaryLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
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

@Preview(showBackground = true)
@Composable
private fun TenantBillDetailsScreenPreview() {
    RentalAppTheme {
        TenantBillDetailsScreen()
    }
}
