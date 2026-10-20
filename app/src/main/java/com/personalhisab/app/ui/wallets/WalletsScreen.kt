package com.personalhisab.app.ui.wallets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.personalhisab.app.R
import com.personalhisab.app.data.local.WalletEntity
import com.personalhisab.app.domain.Money
import com.personalhisab.app.ui.AppState
import com.personalhisab.app.ui.WalletUi
import com.personalhisab.app.ui.components.*
import com.personalhisab.app.ui.theme.HisabTheme

private val presetKeys = listOf("cash" to "cash", "bkash" to "mobile", "nagad" to "mobile", "rocket" to "mobile", "bank" to "bank", "other" to "wallet")

@Composable
fun WalletsScreen(
    state: AppState, onAdd: (String, String, Long) -> Unit, onUpdate: (WalletEntity) -> Unit,
    onDeleteOrArchive: (String) -> Unit, modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf<WalletUi?>(null) }
    var creating by remember { mutableStateOf(false) }
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }

    val detail = state.wallets.firstOrNull { it.wallet.id == detailId }
    if (detail != null) {
        WalletDetail(detail, state, onBack = { detailId = null }, onEdit = { editing = detail })
    } else {
        Column(modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.nav_wallets), style = MaterialTheme.typography.headlineMedium)
                FilledTonalButton({ creating = true }) { Icon(Icons.Filled.Add, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.wallet_add)) }
            }
            if (state.wallets.isEmpty()) {
                HisabCard(Modifier.padding(horizontal = 20.dp)) { EmptyState(Icons.Filled.AccountBalanceWallet, stringResource(R.string.home_no_wallet)) }
            }
            LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.wallets, key = { it.wallet.id }) { w ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                            .clickable { detailId = w.wallet.id }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBadge(iconFor(w.wallet.iconKey)); Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(w.wallet.name, style = MaterialTheme.typography.titleMedium)
                            if (w.wallet.archived) Text(stringResource(R.string.wallet_archived), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(moneyText(w.balance), style = MaterialTheme.typography.titleMedium)
                    }
                }
                item { Spacer(Modifier.height(88.dp)) }
            }
        }
    }

    if (creating) WalletDialog(null, { creating = false }, onSave = { name, icon, opening -> onAdd(name, icon, opening); creating = false })
    editing?.let { w ->
        WalletDialog(w.wallet, { editing = null }, onSave = { name, icon, opening ->
            onUpdate(w.wallet.copy(name = name, iconKey = icon, openingBalance = opening)); editing = null
        }, onArchiveToggle = { onUpdate(w.wallet.copy(archived = !w.wallet.archived)); editing = null; detailId = null },
            onDelete = { onDeleteOrArchive(w.wallet.id); editing = null; detailId = null })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WalletDetail(w: WalletUi, state: AppState, onBack: () -> Unit, onEdit: () -> Unit) {
    val walletById = remember(state.wallets) { state.wallets.associateBy { it.wallet.id } }
    val catById = remember(state.categories) { state.categories.associateBy { it.id } }
    val txs = remember(state.transactions, w) { state.transactions.filter { it.walletId == w.wallet.id || it.toWalletId == w.wallet.id } }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back)) }
            Text(w.wallet.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            IconButton(onEdit) { Icon(Icons.Filled.Edit, stringResource(R.string.action_edit)) }
        }
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                HisabCard {
                    Text(moneyText(w.balance), style = MaterialTheme.typography.displayMedium)
                    Text(stringResource(R.string.wallet_opening) + ": " + moneyText(w.wallet.openingBalance), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item { SectionTitle(stringResource(R.string.wallet_history)) }
            if (txs.isEmpty()) item { HisabCard { EmptyState(Icons.Filled.Receipt, stringResource(R.string.empty_transactions)) } }
            items(txs, key = { it.id }) { t ->
                TransactionRow(t, catById[t.categoryId], walletById[t.walletId]?.wallet?.name.orEmpty(), t.toWalletId?.let { walletById[it]?.wallet?.name })
            }
        }
    }
}

@Composable
private fun WalletDialog(
    existing: WalletEntity?, onDismiss: () -> Unit, onSave: (String, String, Long) -> Unit,
    onArchiveToggle: (() -> Unit)? = null, onDelete: (() -> Unit)? = null,
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var icon by remember { mutableStateOf(existing?.iconKey ?: "cash") }
    var opening by remember { mutableStateOf(existing?.let { Money.format(it.openingBalance, false).removePrefix("৳").replace(",", "") } ?: "") }
    var error by remember { mutableStateOf<Int?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (existing == null) R.string.wallet_add else R.string.wallet_edit)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (existing == null) {
                    Text(stringResource(R.string.wallet_suggestions), style = MaterialTheme.typography.labelSmall)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        presetKeys.forEach { (key, ic) ->
                            val label = walletPresetName(key)
                            AssistChip({ name = label; icon = ic }, { Text(label) })
                        }
                    }
                }
                OutlinedTextField(name, { name = it; error = null }, label = { Text(stringResource(R.string.wallet_name)) }, singleLine = true)
                OutlinedTextField(opening, { opening = it }, label = { Text(stringResource(R.string.wallet_opening)) }, singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal))
                Text(stringResource(R.string.wallet_icon), style = MaterialTheme.typography.labelSmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    walletIconKeys.forEach { k ->
                        Box(Modifier.clip(CircleShape).border(2.dp, if (k == icon) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent, CircleShape).clickable { icon = k }.padding(2.dp)) {
                            IconBadge(iconFor(k))
                        }
                    }
                }
                error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
                if (existing != null) {
                    Text(stringResource(R.string.wallet_delete_or_archive), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row {
                        onArchiveToggle?.let { TextButton(it) { Text(stringResource(if (existing.archived) R.string.wallet_restore else R.string.wallet_archive)) } }
                        onDelete?.let { TextButton({ confirmDelete = true }) { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) } }
                    }
                }
            }
        },
        confirmButton = {
            TextButton({
                val amt = if (opening.isBlank()) 0L else Money.parse(opening)
                when {
                    name.isBlank() -> error = R.string.error_name_required
                    amt == null -> error = R.string.error_amount_required
                    else -> onSave(name.trim(), icon, amt)
                }
            }) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        text = { Text(stringResource(R.string.wallet_delete_or_archive)) },
        confirmButton = { TextButton({ confirmDelete = false; onDelete?.invoke() }) { Text(stringResource(R.string.action_delete)) } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) } },
    )
}
