package com.example.rentalapp.ui.landlord.maintenance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.example.rentalapp.R
import com.example.rentalapp.ui.components.StatusBadge
import com.example.rentalapp.ui.components.StatusTone
import com.example.rentalapp.ui.components.formatDate
import com.example.rentalapp.ui.components.formatVnd
import com.example.rentalapp.ui.components.labelRes
import com.example.rentalapp.ui.components.tone
import com.example.rentalapp.ui.maintenance.LARGE_FONT_SCALE
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.BorderLight
import com.example.rentalapp.ui.theme.TextPrimary
import com.example.rentalapp.ui.theme.TextSecondary

/** What was reported, read-only. */
@Composable
internal fun RequestInformationCard(
    request: MaintenanceRequestInfoUi,
    modifier: Modifier = Modifier
) {
    val notSpecified = stringResource(R.string.not_specified)
    SectionCard(stringResource(R.string.maintenance_request_information), modifier) {
        Column {
            InfoRow(
                label = stringResource(R.string.maintenance_room),
                value = request.roomNumber ?: stringResource(R.string.maintenance_unknown_room)
            )
            InfoDivider()
            InfoRow(stringResource(R.string.maintenance_item), request.itemName)
            InfoDivider()
            InfoRow(
                label = stringResource(R.string.maintenance_condition),
                value = request.itemCondition?.let { stringResource(it.labelRes) } ?: notSpecified,
                badgeTone = request.itemCondition?.tone
            )
            InfoDivider()
            InfoRow(stringResource(R.string.maintenance_description), request.description)
            InfoDivider()
            InfoRow(
                label = stringResource(R.string.maintenance_estimated_cost_label),
                value = request.estimatedCost?.let(::formatVnd) ?: notSpecified
            )
            InfoDivider()
            InfoRow(
                label = stringResource(R.string.maintenance_created_date),
                value = formatDate(request.createdAt)
            )
        }
    }
}

/**
 * A label with its value at the end of the line, or below the label in large text.
 *
 * @param badgeTone shows the value as a badge in these colors.
 */
@Composable
private fun InfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    badgeTone: StatusTone? = null
) {
    val rowModifier = modifier
        .fillMaxWidth()
        .semantics(mergeDescendants = true) {}
        .padding(vertical = AppSpacing.compact)
    if (LocalDensity.current.fontScale >= LARGE_FONT_SCALE) {
        Column(rowModifier, verticalArrangement = Arrangement.spacedBy(AppSpacing.small)) {
            InfoLabel(label)
            InfoValue(value, badgeTone, TextAlign.Start)
        }
    } else {
        Row(
            modifier = rowModifier,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.screen),
            verticalAlignment = if (badgeTone != null) Alignment.CenterVertically else Alignment.Top
        ) {
            InfoLabel(label)
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                InfoValue(value, badgeTone, TextAlign.End)
            }
        }
    }
}

@Composable
private fun InfoLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
        modifier = modifier
    )
}

@Composable
private fun InfoValue(
    text: String,
    badgeTone: StatusTone?,
    textAlign: TextAlign,
    modifier: Modifier = Modifier
) {
    if (badgeTone != null) {
        StatusBadge(text = text, tone = badgeTone, modifier = modifier)
    } else {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
            textAlign = textAlign,
            modifier = modifier
        )
    }
}

@Composable
private fun InfoDivider() {
    HorizontalDivider(thickness = AppSizes.dividerThickness, color = BorderLight)
}
