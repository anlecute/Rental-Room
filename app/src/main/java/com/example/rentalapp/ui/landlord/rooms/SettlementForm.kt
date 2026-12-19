package com.example.rentalapp.ui.landlord.rooms

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.rentalapp.R
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.data.model.Meters
import com.example.rentalapp.data.model.Settlement
import com.example.rentalapp.data.repository.RentalSnapshot
import com.example.rentalapp.data.repository.asDate
import com.example.rentalapp.ui.components.AppDropdown
import com.example.rentalapp.ui.components.AppTextField
import com.example.rentalapp.ui.components.PrimaryButton
import com.example.rentalapp.ui.components.formatVnd
import com.example.rentalapp.ui.components.labelRes
import com.example.rentalapp.ui.components.rememberFormBack
import java.time.LocalDate

@Composable
internal fun SettlementForm(
    state: RentalSnapshot,
    room: RoomUiModel,
    back: () -> Unit,
    saving: Boolean,
    onConfirm: (Settlement) -> Unit
) {
    val lease = state.active(room.id)
    var date by rememberSaveable { mutableStateOf("") }
    var electricity by rememberSaveable { mutableStateOf("") }
    var water by rememberSaveable { mutableStateOf("") }
    var conditions by rememberSaveable { mutableStateOf(hashMapOf<String, String>()) }
    var approvals by rememberSaveable { mutableStateOf(hashMapOf<String, String>()) }
    var confirming by rememberSaveable { mutableStateOf(false) }
    val dirty =
        listOf(date, electricity, water).any { it.isNotBlank() } || conditions.isNotEmpty() ||
            approvals.isNotEmpty()
    val requestBack = rememberFormBack(dirty, back, saving)
    val parsed = if (validRoomDate(date)) date.asDate() else null
    val charges = state.charges(room.id, parsed ?: LocalDate.now())
    val title = stringResource(R.string.check_out_room_title, room.number)
    if (charges == null || lease?.checkIn == null || lease.deposit == null) {
        LedgerPage(title, requestBack) { Text(stringResource(R.string.ledger_missing)) }
        return
    }
    val minimum = charges.lastReading ?: lease.checkIn
    val finalE = electricity.toLongOrNull()
    val finalW = water.toLongOrNull()
    val evaluated = charges.inventory.map { asset ->
        asset.copy(condition = conditions[asset.id]?.let(ItemCondition::valueOf) ?: asset.condition)
    }
    val eligible = charges.repairs.filter {
        it.status == MaintenanceStatus.COMPLETED &&
            (it.actualCost ?: 0) > 0
    }
    val approved = approvals.filterValues { it.isNotBlank() }.mapValues {
        it.value.toLongOrNull()
            ?: -1L
    }
    val quote = if (parsed != null && finalE != null && finalW != null) {
        runCatching {
            Settlement(
                charges,
                parsed,
                Meters(finalE, finalW),
                evaluated,
                approved.filterValues {
                    it !=
                        0L
                }
            )
        }.getOrNull()
    } else {
        null
    }
    LedgerPage(title, requestBack) {
        LedgerCard(lease.tenant) {
            LeaseInfo(lease)
            AppTextField(
                value = roomDateDigits(date),
                onValueChange = { date = formatRoomDate(it) },
                label = stringResource(R.string.ledger_return_date),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = RoomDateTransformation,
                errorMessage = if (date.length == 10 && (parsed == null || parsed < minimum)) {
                    stringResource(R.string.date_invalid)
                } else {
                    null
                }
            )
        }
        LedgerCard(stringResource(R.string.inventory_list_title)) {
            if (evaluated.isEmpty()) Text(stringResource(R.string.ledger_no_items))
            evaluated.forEach { asset ->
                val labels = ItemCondition.entries.associateWith { stringResource(it.labelRes) }
                AppDropdown(
                    label = asset.name,
                    options = ItemCondition.entries,
                    selectedOption = asset.condition,
                    onOptionSelected = { next ->
                        conditions =
                            HashMap(conditions).apply { put(asset.id, next.name) }
                    },
                    optionLabel = { labels.getValue(it) }
                )
            }
        }
        LedgerCard(stringResource(R.string.check_out_readings_section)) {
            Text(stringResource(R.string.ledger_previous))
            MeterLine(charges.previous)
            Text(
                stringResource(
                    R.string.ledger_rates,
                    formatVnd(charges.rates.electricity),
                    formatVnd(charges.rates.water)
                )
            )
            AmountInput(
                stringResource(R.string.check_out_final_electricity),
                electricity,
                charges.previous.electricity
            ) {
                electricity = it
            }
            AmountInput(
                stringResource(R.string.check_out_final_water),
                water,
                charges.previous.water
            ) {
                water =
                    it
            }
            if (quote != null) {
                val unitsE = quote.finalMeters.electricity - charges.previous.electricity
                val unitsW = quote.finalMeters.water - charges.previous.water
                Text(stringResource(R.string.electricity_used, unitsE.toString()))
                Text(
                    stringResource(
                        R.string.electricity_cost,
                        (unitsE * charges.rates.electricity).toString()
                    )
                )
                Text(stringResource(R.string.water_used, unitsW.toString()))
                Text(stringResource(R.string.water_cost, (unitsW * charges.rates.water).toString()))
            }
        }
        LedgerCard(stringResource(R.string.nav_bills)) {
            val pending = charges.bills.filterNot { it.paid }
            if (pending.isEmpty()) Text(stringResource(R.string.ledger_none_due))
            pending.forEach { BillAmounts(it) }
        }
        LedgerCard(stringResource(R.string.check_out_deductions_label)) {
            Text(stringResource(R.string.ledger_agreement))
            eligible.forEach { repair ->
                Text(repair.description)
                AmountInput(
                    stringResource(
                        R.string.ledger_line,
                        repair.itemName,
                        formatVnd(requireNotNull(repair.actualCost))
                    ),
                    approvals[repair.id].orEmpty(),
                    0L,
                    requireNotNull(repair.actualCost)
                ) { value -> approvals = HashMap(approvals).apply { put(repair.id, value) } }
            }
        }
        LedgerCard(stringResource(R.string.check_out_settlement)) {
            if (quote == null) {
                Text(
                    stringResource(R.string.ledger_check_fields),
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                BalanceLines(quote.utilityCost, quote.unpaid, quote.deductions, quote.balance)
            }
            PrimaryButton(
                stringResource(R.string.check_out_confirm),
                onClick = { confirming = true },
                enabled = quote != null && !saving,
                isLoading = saving
            )
        }
    }
    if (confirming && quote != null) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(stringResource(R.string.check_out_confirm_title)) },
            text = { Text(stringResource(R.string.check_out_confirm_message, room.number)) },
            confirmButton = {
                TextButton(onClick = {
                    confirming = false
                    onConfirm(quote)
                }) { Text(stringResource(R.string.confirm)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    confirming = false
                }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun AmountInput(
    label: String,
    value: String,
    min: Long,
    max: Long = Long.MAX_VALUE,
    change: (String) -> Unit
) {
    AppTextField(
        value = value,
        onValueChange = { if (it.all(Char::isDigit)) change(it) },
        label = label,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        errorMessage = if (value.isNotBlank() && (value.toLongOrNull() ?: -1L) !in min..max) {
            stringResource(R.string.amount_invalid)
        } else {
            null
        }
    )
}
