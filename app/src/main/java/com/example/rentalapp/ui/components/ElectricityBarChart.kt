package com.example.rentalapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.example.rentalapp.R
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.Primary
import com.example.rentalapp.ui.theme.PrimaryLight
import com.example.rentalapp.ui.theme.RentalAppTheme
import com.example.rentalapp.ui.theme.TextPrimary
import com.example.rentalapp.ui.theme.TextSecondary

/** Card with a title and an [ElectricityBarChart]. */
@Composable
fun ElectricityChartCard(title: String, bars: List<ElectricityBar>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CardBackground, RoundedCornerShape(AppSizes.cardRadius))
            .padding(AppSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.compact)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            modifier = Modifier.semantics { heading() }
        )
        ElectricityBarChart(bars = bars)
    }
}

/** Bar chart of electricity use. The last bar is highlighted as the current month. */
@Composable
fun ElectricityBarChart(bars: List<ElectricityBar>, modifier: Modifier = Modifier) {
    if (bars.isEmpty()) {
        Text(
            text = stringResource(R.string.electricity_chart_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = modifier
        )
        return
    }
    val maxKwh = bars.maxOf { it.kwh }.coerceAtLeast(1)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.compact),
        verticalAlignment = Alignment.Bottom
    ) {
        bars.forEachIndexed { index, bar ->
            val barHeight = AppSizes.chartBarMaxHeight * (bar.kwh.toFloat() / maxKwh)
            BarColumn(
                bar = bar,
                isActive = index == bars.lastIndex,
                barHeight = barHeight.coerceAtLeast(AppSizes.chartBarMinHeight),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BarColumn(
    bar: ElectricityBar,
    isActive: Boolean,
    barHeight: Dp,
    modifier: Modifier = Modifier
) {
    val textColor = if (isActive) TextPrimary else TextSecondary
    val textWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
    ) {
        Text(
            text = bar.kwh.toString(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = textWeight),
            color = textColor
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .background(
                    color = if (isActive) Primary else PrimaryLight,
                    shape = RoundedCornerShape(
                        topStart = AppSizes.chartBarRadius,
                        topEnd = AppSizes.chartBarRadius,
                        bottomStart = AppSizes.chartBarBottomRadius,
                        bottomEnd = AppSizes.chartBarBottomRadius
                    )
                )
        )
        Text(
            text = bar.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = textWeight),
            color = textColor
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ElectricityBarChartPreview() {
    RentalAppTheme {
        ElectricityChartCard(
            title = "Building Electricity (kWh)",
            bars = listOf(
                ElectricityBar(label = "Aug", kwh = 342),
                ElectricityBar(label = "Sep", kwh = 389),
                ElectricityBar(label = "Oct", kwh = 371),
                ElectricityBar(label = "Nov", kwh = 415),
                ElectricityBar(label = "Dec", kwh = 398)
            ),
            modifier = Modifier.padding(AppSpacing.screen)
        )
    }
}
