package com.personalhisab.app.ui.history

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.personalhisab.app.R
import com.personalhisab.app.data.local.TransactionEntity
import com.personalhisab.app.ui.AppState
import com.personalhisab.app.ui.components.*
import com.personalhisab.app.ui.theme.HisabTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun HistoryScreen(
    state: AppState, onEdit: (TransactionEntity) -> Unit, onDelete: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(TypeFilter.ALL) }
    var period by rememberSaveable { mutableStateOf(PeriodFilter.ALL) }
    var walletId by rememberSaveable { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<TransactionEntity?>(null) }
    var confirmDelete by remember { mutableStateOf<TransactionEntity?>(null) }

    val walletById = remember(state.wallets) { state.wallets.associateBy { it.wallet.id } }
    val catById = remember(state.categories) { state.categories.associateBy { it.id } }
    val categoryNames = buildMap<String?, String> { state.categories.forEach { put(it.id, categoryLabel(it)) } }
    val filter = HistoryFilter(query, type, period, walletId)
    val zone = ZoneId.systemDefault()
    val filtered = remember(state.transactions, filter, categoryNames) {
        HistoryFilters.apply(state.transactions, filter, categoryNames, LocalDate.now(), zone)
    }
    val grouped = remember(filtered) {
        filtered.groupBy { Instant.ofEpochMilli(it.epochMillis).atZone(zone).toLocalDate() }
    }
    val colors = HisabTheme.colors

    LazyColumn(
        modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { Text(stringResource(R.string.history_title), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 12.dp)) }
        item {
            OutlinedTextField(
                query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(stringResource(R.string.history_search)) }, leadingIcon = { Icon(Icons.Filled.Search, null) },
            )
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TypeFilter.entries.forEach { t ->
                    FilterChip(type == t, { type = t }, { Text(stringResource(typeLabel(t))) })
                }
            }
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PeriodFilter.entries.forEach { p ->
                    FilterChip(period == p, { period = p }, { Text(stringResource(periodLabel(p))) })
                }
            }
        }
        if (state.wallets.size > 1) item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.wallets.forEach { w ->
                    FilterChip(walletId == w.wallet.id, { walletId = if (walletId == w.wallet.id) null else w.wallet.id }, { Text(w.wallet.name) })
                }
            }
        }
        if (filter.isActive) item {
            val income = filtered.filter { it.type == "INCOME" }.sumOf { it.amount }
            val expense = filtered.filter { it.type == "EXPENSE" }.sumOf { it.amount }
            HisabCard {
                Text(stringResource(R.string.history_results, filtered.size), style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("+ " + moneyText(income), color = colors.income)
                    Text("- " + moneyText(expense), color = colors.expense)
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                HisabCard {
                    EmptyState(Icons.Filled.Receipt, stringResource(if (state.transactions.isEmpty()) R.string.empty_transactions else R.string.history_no_match))
                }
            }
        }
        grouped.forEach { (date, list) ->
            item(key = "day-$date") {
                Text(formatDateTime(list.first().epochMillis, false), style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            }
            items(list, key = { it.id }) { t ->
                TransactionRow(
                    t, catById[t.categoryId], walletById[t.walletId]?.wallet?.name.orEmpty(),
                    t.toWalletId?.let { walletById[it]?.wallet?.name }, Modifier.clickable { selected = t },
                )
            }
        }
        item { Spacer(Modifier.height(88.dp)) }
    }

    selected?.let { picked ->
        // A transfer fee is edited through its transfer, so open the transfer instead.
        val target = if (picked.isTransferFee) {
            state.transactions.firstOrNull { it.groupId == picked.groupId && it.type == "TRANSFER" } ?: picked
        } else picked
        TransactionDetailDialog(
            target, state, onDismiss = { selected = null },
            onEdit = { selected = null; onEdit(target) }, onDelete = { selected = null; confirmDelete = target },
        )
    }
    confirmDelete?.let { t ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            text = { Text(stringResource(if (t.groupId != null) R.string.history_confirm_delete_transfer else R.string.action_confirm_delete)) },
            confirmButton = { TextButton({ onDelete(t); confirmDelete = null }) { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton({ confirmDelete = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

private fun typeLabel(t: TypeFilter): Int = when (t) {
    TypeFilter.ALL -> R.string.filter_all
    TypeFilter.INCOME -> R.string.type_income
    TypeFilter.EXPENSE -> R.string.type_expense
    TypeFilter.TRANSFER -> R.string.type_transfer
}

private fun periodLabel(p: PeriodFilter): Int = when (p) {
    PeriodFilter.ALL -> R.string.filter_all_time
    PeriodFilter.WEEK -> R.string.filter_week
    PeriodFilter.THIS_MONTH -> R.string.filter_this_month
    PeriodFilter.LAST_MONTH -> R.string.filter_last_month
}

@Composable
private fun TransactionDetailDialog(
    t: TransactionEntity, state: AppState, onDismiss: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit,
) {
    val wallet = state.wallets.firstOrNull { it.wallet.id == t.walletId }?.wallet?.name.orEmpty()
    val toWallet = state.wallets.firstOrNull { it.wallet.id == t.toWalletId }?.wallet?.name
    val category = state.categories.firstOrNull { it.id == t.categoryId }
    val fee = state.transactions.firstOrNull { it.groupId != null && it.groupId == t.groupId && it.isTransferFee }
    val colors = HisabTheme.colors
    val isTransfer = t.type == "TRANSFER"
    val amountColor = when { isTransfer -> MaterialTheme.colorScheme.primary; t.type == "INCOME" -> colors.income; else -> colors.expense }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(moneyText(t.amount), color = amountColor) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(when (t.type) { "INCOME" -> R.string.type_income; "TRANSFER" -> R.string.type_transfer; else -> R.string.type_expense }),
                    style = MaterialTheme.typography.labelLarge)
                if (isTransfer && toWallet != null) DetailLine(stringResource(R.string.field_from_wallet), wallet) else DetailLine(stringResource(R.string.field_wallet), wallet)
                if (isTransfer && toWallet != null) DetailLine(stringResource(R.string.field_to_wallet), toWallet)
                if (!isTransfer) DetailLine(stringResource(R.string.field_category), categoryLabel(category))
                if (fee != null) DetailLine(stringResource(R.string.tx_fee), moneyText(fee.amount))
                DetailLine(stringResource(R.string.field_date), formatDateTime(t.epochMillis, t.hasTime))
                if (t.description.isNotBlank()) DetailLine(stringResource(R.string.field_description), t.description)
                if (t.note.isNotBlank()) DetailLine(stringResource(R.string.field_note), t.note)
            }
        },
        confirmButton = { TextButton(onEdit) { Text(stringResource(R.string.action_edit)) } },
        dismissButton = {
            Row {
                TextButton(onDelete) { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) }
                TextButton(onDismiss) { Text(stringResource(R.string.account_close)) }
            }
        },
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
