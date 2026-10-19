package com.personalhisab.app.ui.history

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.personalhisab.app.R
import com.personalhisab.app.ui.AppState
import com.personalhisab.app.ui.components.*

/** Basic list for Stage 3. Filters, search, grouping, edit/delete and export arrive in Stage 4. */
@Composable
fun HistoryScreen(state: AppState, modifier: Modifier = Modifier) {
    val walletById = remember(state.wallets) { state.wallets.associateBy { it.wallet.id } }
    val catById = remember(state.categories) { state.categories.associateBy { it.id } }
    Column(modifier.fillMaxSize()) {
        Text(stringResource(R.string.history_title), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(20.dp))
        if (state.transactions.isEmpty()) HisabCard(Modifier.padding(horizontal = 20.dp)) { EmptyState(Icons.Filled.Receipt, stringResource(R.string.empty_transactions)) }
        LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.transactions, key = { it.id }) { t ->
                TransactionRow(t, catById[t.categoryId], walletById[t.walletId]?.wallet?.name.orEmpty(), t.toWalletId?.let { walletById[it]?.wallet?.name })
            }
            item { Spacer(Modifier.height(88.dp)) }
        }
    }
}
