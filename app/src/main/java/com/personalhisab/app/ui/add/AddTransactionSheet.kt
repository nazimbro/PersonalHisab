package com.personalhisab.app.ui.add

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.personalhisab.app.R
import com.personalhisab.app.domain.Money
import com.personalhisab.app.domain.TxType
import com.personalhisab.app.ui.AppState
import com.personalhisab.app.ui.SaveResult
import com.personalhisab.app.ui.components.categoryLabel
import com.personalhisab.app.ui.components.formatDateTime
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionSheet(
    state: AppState, initialType: TxType, onDismiss: () -> Unit,
    onSave: (TxType, Long?, Long?, String?, String?, String?, Long, Boolean, String, String, (SaveResult) -> Unit) -> Unit,
) {
    val wallets = remember(state.wallets) { state.wallets.filter { !it.wallet.archived } }
    var type by remember { mutableStateOf(initialType) }
    var amount by remember { mutableStateOf("") }
    var fee by remember { mutableStateOf("") }
    var walletId by remember { mutableStateOf(wallets.firstOrNull()?.wallet?.id) }
    var toWalletId by remember { mutableStateOf(wallets.getOrNull(1)?.wallet?.id) }
    var categoryId by remember { mutableStateOf<String?>(null) }
    var millis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var desc by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<Int?>(null) }
    var showDate by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    val kind = if (type == TxType.INCOME) "INCOME" else "EXPENSE"
    val cats = remember(state.categories, kind) { state.categories.filter { it.kind == kind } }
    LaunchedEffect(kind, cats) { if (categoryId == null || cats.none { it.id == categoryId }) categoryId = cats.lastOrNull()?.id }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 32.dp).imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val types = listOf(TxType.INCOME to R.string.type_income, TxType.EXPENSE to R.string.type_expense, TxType.TRANSFER to R.string.type_transfer)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                types.forEachIndexed { i, (t, label) ->
                    SegmentedButton(type == t, { type = t; error = null }, SegmentedButtonDefaults.itemShape(i, types.size)) { Text(stringResource(label)) }
                }
            }
            if (wallets.isEmpty()) {
                Text(stringResource(R.string.home_no_wallet), color = MaterialTheme.colorScheme.error)
            }
            OutlinedTextField(amount, { amount = it; error = null }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(stringResource(R.string.field_amount)) }, prefix = { Text("৳") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))

            if (type != TxType.TRANSFER) {
                Text(stringResource(R.string.field_category), style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    cats.forEach { c -> FilterChip(categoryId == c.id, { categoryId = c.id }, { Text(categoryLabel(c)) }) }
                }
            }
            WalletPicker(stringResource(if (type == TxType.TRANSFER) R.string.field_from_wallet else R.string.field_wallet), wallets.map { it.wallet.id to it.wallet.name }, walletId) { walletId = it }
            if (type == TxType.TRANSFER) {
                WalletPicker(stringResource(R.string.field_to_wallet), wallets.map { it.wallet.id to it.wallet.name }, toWalletId) { toWalletId = it }
                OutlinedTextField(fee, { fee = it; error = null }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(stringResource(R.string.field_fee)) }, prefix = { Text("৳") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            }
            OutlinedButton({ showDate = true }, Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.CalendarMonth, null); Spacer(Modifier.width(8.dp)); Text(formatDateTime(millis, true))
            }
            OutlinedTextField(desc, { desc = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.field_description)) }, singleLine = true)
            OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.field_note)) }, minLines = 2)
            error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }

            Button(
                onClick = {
                    val feeValue = if (fee.isBlank()) 0L else Money.parse(fee)
                    if (feeValue == null) { error = R.string.error_invalid_fee; return@Button }
                    saving = true
                    onSave(type, Money.parse(amount), feeValue, walletId, if (type == TxType.TRANSFER) toWalletId else null,
                        if (type == TxType.TRANSFER) null else categoryId, millis, true, desc, note) { r ->
                        saving = false
                        when (r) { SaveResult.Ok -> onDismiss(); is SaveResult.Error -> error = r.message }
                    }
                },
                enabled = !saving && wallets.isNotEmpty(), modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(stringResource(R.string.action_save)) }
        }
    }

    if (showDate) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = millis)
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton({
                    pickerState.selectedDateMillis?.let { utc ->
                        val d: LocalDate = Instant.ofEpochMilli(utc).atZone(ZoneOffset.UTC).toLocalDate()
                        millis = d.atTime(LocalTime.now()).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    }
                    showDate = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = { TextButton({ showDate = false }) { Text(stringResource(R.string.action_cancel)) } },
        ) { DatePicker(pickerState) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WalletPicker(label: String, options: List<Pair<String, String>>, selected: String?, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(open, { open = it }) {
        OutlinedTextField(options.firstOrNull { it.first == selected }?.second.orEmpty(), {}, readOnly = true,
            label = { Text(label) }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) },
            modifier = Modifier.menuAnchor().fillMaxWidth())
        ExposedDropdownMenu(open, { open = false }) {
            options.forEach { (id, name) -> DropdownMenuItem({ Text(name) }, { onSelect(id); open = false }) }
        }
    }
}
