package com.personalhisab.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personalhisab.app.R
import com.personalhisab.app.data.local.TransactionEntity
import com.personalhisab.app.domain.TxType
import com.personalhisab.app.ui.add.AddTransactionSheet
import com.personalhisab.app.ui.auth.AccountDialog
import com.personalhisab.app.ui.auth.AuthViewModel
import com.personalhisab.app.ui.auth.LoginScreen
import com.personalhisab.app.ui.auth.NotConfiguredScreen
import com.personalhisab.app.ui.history.HistoryScreen
import com.personalhisab.app.ui.home.HomeScreen
import com.personalhisab.app.ui.more.MoreScreen
import com.personalhisab.app.ui.reports.ReportsScreen
import com.personalhisab.app.ui.theme.HisabTheme
import com.personalhisab.app.ui.wallets.WalletsScreen

private enum class Tab(val label: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    HOME(R.string.nav_home, Icons.Filled.Home), HISTORY(R.string.nav_history, Icons.Filled.History),
    REPORTS(R.string.nav_reports, Icons.Filled.BarChart), WALLETS(R.string.nav_wallets, Icons.Filled.AccountBalanceWallet),
    MORE(R.string.nav_more, Icons.Filled.MoreHoriz)
}

/** Auth gate: signed-in users (or offline users when Firebase is not configured) see the app, others see login. */
@Composable
fun HisabRoot(authVm: AuthViewModel = viewModel()) {
    val user by authVm.user.collectAsStateWithLifecycle()
    var continueOffline by rememberSaveable { mutableStateOf(false) }
    when {
        !authVm.configured -> if (continueOffline) HisabMain(authVm) else NotConfiguredScreen { continueOffline = true }
        user == null -> LoginScreen(authVm)
        else -> HisabMain(authVm)
    }
}

@Composable
private fun HisabMain(authVm: AuthViewModel, vm: HisabViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var addType by remember { mutableStateOf<TxType?>(null) }
    var showAccount by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    val onOpenAccount: (() -> Unit)? = if (authVm.configured) ({ showAccount = true }) else null

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(tab == t, { tab = t }, { Icon(t.icon, null) }, label = { Text(stringResource(t.label)) },
                        colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.surfaceContainerHigh))
                }
            }
        },
        floatingActionButton = {
            Box(
                Modifier.size(60.dp).clip(RoundedCornerShape(22.dp)).background(HisabTheme.colors.accentGradient)
                    .clickable { addType = TxType.EXPENSE }, contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Add, stringResource(R.string.action_add_transaction), tint = MaterialTheme.colorScheme.onPrimary) }
        },
    ) { padding ->
        val m = Modifier.padding(padding)
        when (tab) {
            Tab.HOME -> HomeScreen(state, onAdd = { addType = it }, onSeeAll = { tab = Tab.HISTORY },
                onOpenWallets = { tab = Tab.WALLETS }, onSaveNickname = vm::saveNickname,
                onOpenAccount = onOpenAccount, modifier = m)
            Tab.HISTORY -> HistoryScreen(state, onEdit = { editingTx = it }, onDelete = vm::deleteTransaction, modifier = m)
            Tab.REPORTS -> ReportsScreen(state, m)
            Tab.WALLETS -> WalletsScreen(state, vm::addWallet, vm::updateWallet, vm::deleteOrArchiveWallet, m)
            Tab.MORE -> MoreScreen(state, vm, authVm, onOpenAccount, m)
        }
    }

    if (showAccount) AccountDialog(authVm, onDismiss = { showAccount = false })

    editingTx?.let { tx ->
        val feeAmount = state.transactions.firstOrNull { tx.groupId != null && it.groupId == tx.groupId && it.isTransferFee }?.amount
        AddTransactionSheet(state, TxType.valueOf(tx.type), onDismiss = { editingTx = null },
            onSave = { _, amt, fee, w, to, c, ms, ht, d, n, cb -> vm.updateTransaction(tx, amt, fee, w, to, c, ms, ht, d, n, cb) },
            editing = tx, editingFee = feeAmount)
    }

    addType?.let { type ->
        AddTransactionSheet(state, type, onDismiss = { addType = null },
            onSave = { t, amt, fee, w, to, c, ms, ht, d, n, cb -> vm.saveTransaction(t, amt, fee, w, to, c, ms, ht, d, n, cb) })
    }
}
