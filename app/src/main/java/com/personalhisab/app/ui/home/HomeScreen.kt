package com.personalhisab.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.personalhisab.app.R
import com.personalhisab.app.domain.TxType
import com.personalhisab.app.ui.AppState
import com.personalhisab.app.ui.components.*
import com.personalhisab.app.ui.theme.HisabTheme
import java.util.Calendar

@Composable
private fun greetingRes(): Int = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> R.string.greeting_morning
    in 12..16 -> R.string.greeting_afternoon
    in 17..20 -> R.string.greeting_evening
    else -> R.string.greeting_night
}

@Composable
fun HomeScreen(
    state: AppState, onAdd: (TxType) -> Unit, onSeeAll: () -> Unit,
    onOpenWallets: () -> Unit, onSaveNickname: (String) -> Unit, onOpenAccount: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var editNick by remember { mutableStateOf(false) }
    val colors = HisabTheme.colors
    val walletById = remember(state.wallets) { state.wallets.associateBy { it.wallet.id } }
    val catById = remember(state.categories) { state.categories.associateBy { it.id } }

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        // Header
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HisabLogo(44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f).clickable { editNick = true }) {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                    val greet = stringResource(greetingRes())
                    Text(if (state.nickname.isBlank()) greet else "$greet, ${state.nickname}",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (onOpenAccount != null) {
                    IconButton(onOpenAccount) { Icon(Icons.Filled.AccountCircle, stringResource(R.string.account_title)) }
                }
            }
        }
        // Hero balance
        item {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 36.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 36.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = .30f), MaterialTheme.colorScheme.secondary.copy(alpha = .18f))))
                    .border(1.dp, colors.accentGradient, RoundedCornerShape(topStart = 36.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 36.dp))
                    .padding(22.dp),
            ) {
                Text(stringResource(R.string.current_balance), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                Text(moneyText(state.summary.currentBalance), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Column {
                        Text(stringResource(R.string.available_short), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(moneyText(state.summary.availableBalance), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                    }
                    Column {
                        Text(stringResource(R.string.savings_short), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(moneyText(state.summary.totalSavings), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        // Today strip (not a pair of identical cards)
        item {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50)).padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(stringResource(R.string.today_income), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("+ " + moneyText(state.todayIncome), color = colors.income, fontWeight = FontWeight.SemiBold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(stringResource(R.string.today_expenses), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("- " + moneyText(state.todayExpense), color = colors.expense, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        // Quick actions
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickAction(Icons.Filled.ArrowDownward, stringResource(R.string.type_income), colors.income, Modifier.weight(1f)) { onAdd(TxType.INCOME) }
                QuickAction(Icons.Filled.ArrowUpward, stringResource(R.string.type_expense), colors.expense, Modifier.weight(1f)) { onAdd(TxType.EXPENSE) }
                QuickAction(Icons.Filled.SwapHoriz, stringResource(R.string.type_transfer), MaterialTheme.colorScheme.primary, Modifier.weight(1f)) { onAdd(TxType.TRANSFER) }
            }
        }
        // Wallets
        item {
            SectionTitle(stringResource(R.string.home_wallets), action = { TextButton(onOpenWallets) { Text(stringResource(R.string.home_see_all)) } })
            if (state.wallets.none { !it.wallet.archived }) {
                HisabCard(Modifier.clickable(onClick = onOpenWallets)) { EmptyState(Icons.Filled.AccountBalanceWallet, stringResource(R.string.home_no_wallet)) }
            } else LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.wallets.filter { !it.wallet.archived }, key = { it.wallet.id }) { w ->
                    Row(
                        Modifier.clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)).clickable(onClick = onOpenWallets).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBadge(iconFor(w.wallet.iconKey)); Spacer(Modifier.width(10.dp))
                        Column { Text(w.wallet.name, style = MaterialTheme.typography.labelLarge); Text(moneyText(w.balance), style = MaterialTheme.typography.titleMedium) }
                    }
                }
            }
        }
        // Weekly chart
        item {
            HisabCard {
                Text(stringResource(R.string.home_week_spending), style = MaterialTheme.typography.titleMedium)
                Text(moneyText(state.weekSpend.sum()), color = colors.expense, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                SpendingBarChart(state.weekSpend, state.weekDays.map { formatDayShort(it) })
            }
        }
        // Budget
        item {
            HisabCard {
                Text(stringResource(R.string.home_budget), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                val budget = state.monthBudget
                if (budget == null || budget <= 0) {
                    Text(stringResource(R.string.home_budget_none), color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    val p = state.monthSpent.toFloat() / budget.toFloat()
                    GradientProgress(p, warn = p >= 0.8f)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.spent_of, moneyText(state.monthSpent, false), moneyText(budget, false)), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        // Savings goal
        item {
            HisabCard {
                Text(stringResource(R.string.home_goal), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                val g = state.goals.firstOrNull { !it.goal.archived }
                if (g == null) Text(stringResource(R.string.home_goal_none), color = MaterialTheme.colorScheme.onSurfaceVariant)
                else {
                    Text(g.goal.name, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    GradientProgress(if (g.goal.targetAmount > 0) g.allocated.toFloat() / g.goal.targetAmount else 0f)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.spent_of, moneyText(g.allocated, false), moneyText(g.goal.targetAmount, false)), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        // Recent
        item {
            SectionTitle(stringResource(R.string.home_recent), action = { TextButton(onSeeAll) { Text(stringResource(R.string.home_see_all)) } })
        }
        if (state.transactions.isEmpty()) {
            item { HisabCard { EmptyState(Icons.Filled.Receipt, stringResource(R.string.empty_transactions)) } }
        } else {
            items(state.transactions.take(5), key = { it.id }) { t ->
                TransactionRow(t, catById[t.categoryId], walletById[t.walletId]?.wallet?.name.orEmpty(), t.toWalletId?.let { walletById[it]?.wallet?.name })
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }

    if (editNick) {
        var text by remember { mutableStateOf(state.nickname) }
        AlertDialog(
            onDismissRequest = { editNick = false },
            title = { Text(stringResource(R.string.home_edit_nickname)) },
            text = { OutlinedTextField(text, { text = it.take(30) }, singleLine = true) },
            confirmButton = { TextButton({ onSaveNickname(text); editNick = false }) { Text(stringResource(R.string.action_save)) } },
            dismissButton = { TextButton({ editNick = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun QuickAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: androidx.compose.ui.graphics.Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)).clickable(onClick = onClick).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = tint); Spacer(Modifier.height(4.dp)); Text(label, style = MaterialTheme.typography.labelLarge)
    }
}
