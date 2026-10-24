package com.personalhisab.app.ui.budget

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.personalhisab.app.R
import com.personalhisab.app.data.local.CategoryEntity
import com.personalhisab.app.domain.*
import com.personalhisab.app.ui.AppState
import com.personalhisab.app.ui.components.*
import com.personalhisab.app.ui.theme.HisabTheme
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** What the amount dialog is currently editing: the overall budget (category == null) or one category. */
private data class BudgetTarget(val category: CategoryEntity?)

@Composable
fun BudgetScreen(
    state: AppState, onBack: () -> Unit,
    onSet: (year: Int, month: Int, categoryId: String?, limit: Long) -> Unit,
    onCopy: (fromYear: Int, fromMonth: Int, toYear: Int, toMonth: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val zone = ZoneId.systemDefault()
    var monthText by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val month = remember(monthText) { YearMonth.parse(monthText) }
    var editing by remember { mutableStateOf<BudgetTarget?>(null) }

    val start = ReportCalculator.monthStart(month, zone)
    val end = ReportCalculator.monthEnd(month, zone)
    val reportTxs = remember(state.transactions) {
        state.transactions.map { ReportTx(TxType.valueOf(it.type), it.amount, it.categoryId, it.epochMillis) }
    }
    val spentByCategory = remember(reportTxs, month) {
        ReportCalculator.categoryTotals(reportTxs, TxType.EXPENSE, start, end).associate { it.categoryId to it.amount }
    }
    val totalSpent = spentByCategory.values.sum()
    val monthBudgets = remember(state.budgets, month) {
        state.budgets.filter { it.year == month.year && it.month == month.monthValue }
    }
    val overall = monthBudgets.firstOrNull { it.categoryId == null }
    val previous = month.minusMonths(1)
    val canCopy = state.budgets.any { it.year == previous.year && it.month == previous.monthValue } && monthBudgets.isEmpty()
    val expenseCategories = remember(state.categories) { state.categories.filter { it.kind == "EXPENSE" } }
    val monthLabel = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))

    Column(modifier.fillMaxSize()) {
        ScreenHeader(stringResource(R.string.more_budgets), onBack)
        LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ monthText = month.minusMonths(1).toString() }) { Icon(Icons.Filled.ChevronLeft, stringResource(R.string.reports_prev_month)) }
                    Text(monthLabel, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    IconButton({ monthText = month.plusMonths(1).toString() }) { Icon(Icons.Filled.ChevronRight, stringResource(R.string.reports_next_month)) }
                }
            }
            if (canCopy) item {
                OutlinedButton({ onCopy(previous.year, previous.monthValue, month.year, month.monthValue) }, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.budget_copy_previous))
                }
            }
            item {
                BudgetCard(
                    title = stringResource(R.string.budget_overall), limit = overall?.limitAmount, spent = totalSpent,
                    onClick = { editing = BudgetTarget(null) },
                )
            }
            item { Text(stringResource(R.string.budget_by_category), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
            items(expenseCategories, key = { it.id }) { c ->
                val limit = monthBudgets.firstOrNull { it.categoryId == c.id }?.limitAmount
                BudgetCard(title = categoryLabel(c), limit = limit, spent = spentByCategory[c.id] ?: 0L, onClick = { editing = BudgetTarget(c) })
            }
            item { Spacer(Modifier.height(88.dp)) }
        }
    }

    editing?.let { target ->
        val existing = monthBudgets.firstOrNull { it.categoryId == target.category?.id }
        val name = target.category?.let { categoryLabel(it) } ?: stringResource(R.string.budget_overall)
        AmountDialog(
            title = stringResource(R.string.budget_set_title, name), initial = existing?.limitAmount,
            onDismiss = { editing = null },
            onConfirm = { onSet(month.year, month.monthValue, target.category?.id, it); editing = null },
            onClear = if (existing != null) ({ onSet(month.year, month.monthValue, target.category?.id, 0L); editing = null }) else null,
            clearLabel = stringResource(R.string.budget_remove),
        )
    }
}

@Composable
private fun BudgetCard(title: String, limit: Long?, spent: Long, onClick: () -> Unit) {
    val colors = HisabTheme.colors
    HisabCard(Modifier.clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(moneyText(spent, false), color = colors.expense, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(8.dp))
        if (limit == null || limit <= 0) {
            Text(stringResource(R.string.budget_not_set), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        } else {
            val status = BudgetCalculator.status(limit, spent)
            GradientProgress(status.ratio, warn = status.level != BudgetLevel.OK)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.spent_of, moneyText(spent, false), moneyText(limit, false)), style = MaterialTheme.typography.bodyMedium)
            Text(
                if (status.level == BudgetLevel.OVER) stringResource(R.string.budget_over_by, moneyText(-status.remaining, false))
                else stringResource(R.string.budget_left, moneyText(status.remaining, false)),
                style = MaterialTheme.typography.labelSmall,
                color = if (status.level == BudgetLevel.OVER) colors.expense else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
