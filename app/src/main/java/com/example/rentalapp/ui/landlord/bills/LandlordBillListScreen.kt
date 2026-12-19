package com.example.rentalapp.ui.landlord.bills

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.rentalapp.R
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.LandlordBottomBar
import com.example.rentalapp.ui.components.LandlordTab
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
fun LandlordBillListScreen(
    modifier: Modifier = Modifier,
    billingMonth: String = "12/2026",
    paidCount: Int = 1,
    totalCount: Int = 3,
    bills: List<LandlordBillRowUi> = sampleBills(),
    onBillClick: (billId: String) -> Unit = {},
    onTabSelected: (LandlordTab) -> Unit = {}
) {
    val cardShape = RoundedCornerShape(AppSizes.cardRadius)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            AppTopBar(title = stringResource(R.string.landlord_bill_list_title))
        },
        bottomBar = {
            LandlordBottomBar(
                selectedTab = LandlordTab.BILLS,
                onTabSelected = onTabSelected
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
                    Column(modifier = Modifier.padding(AppSpacing.screen)) {
                        Text(
                            text = stringResource(R.string.bills_month, billingMonth),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(AppSpacing.small))
                        Text(
                            text = pluralStringResource(
                                R.plurals.bills_paid_count,
                                totalCount,
                                paidCount,
                                totalCount
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = Primary
                        )
                    }
                }
            }

            items(bills, key = { it.billId }) { bill ->
                val isPaid = bill.status == BillStatus.PAID
                val badgeBg = if (isPaid) SuccessBackground else WarningBackground
                val badgeTextColor = if (isPaid) SuccessText else WarningText
                val badgeText = when (bill.status) {
                    BillStatus.PAID -> stringResource(R.string.bill_status_paid)
                    BillStatus.UNPAID -> stringResource(R.string.bill_status_unpaid)
                    BillStatus.OVERDUE -> stringResource(R.string.bill_status_overdue)
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onBillClick(bill.billId) },
                    shape = cardShape,
                    colors = CardDefaults.cardColors(containerColor = CardBackground)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppSpacing.screen),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(
                                    R.string.utilities_room_label,
                                    bill.roomNumber
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(AppSpacing.small))
                            Text(
                                text = bill.tenantName,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(AppSpacing.small))
                            Text(
                                text = formatVnd(bill.totalAmount),
                                style = MaterialTheme.typography.labelLarge,
                                color = Primary
                            )
                        }

                        Spacer(modifier = Modifier.width(AppSpacing.medium))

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

                        Spacer(modifier = Modifier.width(AppSpacing.small))

                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(AppSizes.chevron)
                        )
                    }
                }
            }
        }
    }
}

private fun sampleBills(): List<LandlordBillRowUi> = listOf(
    LandlordBillRowUi(
        billId = "101",
        roomNumber = "101",
        tenantName = "Nguyen Van A",
        totalAmount = 4_250_000L,
        status = BillStatus.PAID
    ),
    LandlordBillRowUi(
        billId = "102",
        roomNumber = "102",
        tenantName = "Tran Thi B",
        totalAmount = 3_890_000L,
        status = BillStatus.UNPAID
    ),
    LandlordBillRowUi(
        billId = "203",
        roomNumber = "203",
        tenantName = "Le Van C",
        totalAmount = 4_610_000L,
        status = BillStatus.OVERDUE
    )
)

@Preview(showBackground = true)
@Composable
private fun LandlordBillListScreenPreview() {
    RentalAppTheme {
        LandlordBillListScreen()
    }
}
