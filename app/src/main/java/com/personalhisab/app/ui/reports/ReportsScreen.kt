package com.personalhisab.app.ui.reports

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.personalhisab.app.R
import com.personalhisab.app.domain.*
import com.personalhisab.app.ui.AppState
import com.personalhisab.app.ui.components.*
import com.personalhisab.app.ui.theme.HisabTheme
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ReportsScreen(state: AppState, modifier: Modifier = Modifier) {
    val zone = ZoneId.systemDefault()
    var monthText by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val month = remember(monthText) { YearMonth.parse(monthText) }
    val colors = HisabTheme.colors

    val moneyTxs = remember(state.transactions) {
        state.transactions.map { MoneyTx(it.id, TxType.valueOf(it.type), it.amount, it.walletId, it.toWalletId, it.epochMillis) }
    }
    val reportTxs = remember(state.transactions) {
        state.transactions.map { ReportTx(TxType.valueOf(it.type), it.amount, it.categoryId, it.epochMillis) }
    }
    val wallets = remember(state.wallets) { state.wallets.map { WalletInfo(it.wallet.id, it.wallet.openingBalance) } }
    val savings = remember(state.allocations) { state.allocations.map { SavingsEntry(it.id, it.goalId, it.amount, it.epochMillis) } }
    val catById = remember(state.categories) { state.categories.associateBy { it.id } }

    val start = ReportCalculator.monthStart(month, zone)
    val end = ReportCalculator.monthEnd(month, zone)
    val report = remember(moneyTxs, wallets, savings, month) { FinanceCalculator.monthlyReport(wallets, moneyTxs, savings, start, end) }
    val expenseTotals = remember(reportTxs, month) { ReportCalculator.categoryTotals(reportTxs, TxType.EXPENSE, start, end) }
    val incomeTotals = remember(reportTxs, month) { ReportCalculator.categoryTotals(reportTxs, TxType.INCOME, start, end) }
    val trend = remember(reportTxs, month) { ReportCalculator.monthlyTrend(reportTxs, month, 6, zone) }
    val monthLabel = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text(stringResource(R.string.nav_reports), style = MaterialTheme.typography.headlineMedium) }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton({ monthText = month.minusMonths(1).toString() }) { Icon(Icons.Filled.ChevronLeft, stringResource(R.string.reports_prev_month)) }
                Text(monthLabel, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                IconButton({ monthText = month.plusMonths(1).toString() }, enabled = month < YearMonth.now()) {
                    Icon(Icons.Filled.ChevronRight, stringResource(R.string.reports_next_month))
                }
            }
        }
        item {
            HisabCard {
                Text(stringResource(R.string.reports_net), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    (if (report.net > 0) "+ " else "") + moneyText(report.net), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold,
                    color = if (report.net >= 0) colors.income else colors.expense,
                )
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Stat(stringResource(R.string.type_income), "+ " + moneyText(report.income), colors.income)
                    Stat(stringResource(R.string.type_expense), "- " + moneyText(report.expenses), colors.expense, Alignment.End)
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Stat(stringResource(R.string.reports_opening), moneyText(report.openingBalance), MaterialTheme.colorScheme.onSurface)
                    Stat(stringResource(R.string.reports_closing), moneyText(report.closingBalance), MaterialTheme.colorScheme.onSurface, Alignment.End)
                }
            }
        }
        item {
            HisabCard {
                Text(stringResource(R.string.reports_savings), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Stat(stringResource(R.string.reports_set_aside), moneyText(report.savingsAllocated), MaterialTheme.colorScheme.primary)
                    Stat(stringResource(R.string.reports_taken_back), moneyText(report.savingsWithdrawn), MaterialTheme.colorScheme.secondary, Alignment.End)
                }
            }
        }
        item { CategoryBreakdown(R.string.reports_expense_by_category, expenseTotals, catById, income = false) }
        item { CategoryBreakdown(R.string.reports_income_by_category, incomeTotals, catById, income = true) }
        item {
            HisabCard {
                Text(stringResource(R.string.reports_trend), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                TrendChart(trend)
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun Stat(label: String, value: String, color: androidx.compose.ui.graphics.Color, align: Alignment.Horizontal = Alignment.Start) {
    Column(horizontalAlignment = align) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun CategoryBreakdown(
    @androidx.annotation.StringRes title: Int, totals: List<CategoryTotal>,
    catById: Map<String, com.personalhisab.app.data.local.CategoryEntity>, income: Boolean,
) {
    HisabCard {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        if (totals.isEmpty()) {
            Text(stringResource(R.string.reports_no_data), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            val sum = totals.sumOf { it.amount }.coerceAtLeast(1L)
            totals.forEach { row ->
                val category = row.categoryId?.let { catById[it] }
                val name = if (category != null) categoryLabel(category)
                else stringResource(if (income) R.string.cat_other_income else R.string.cat_other_expense)
                val share = row.amount.toFloat() / sum.toFloat()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(moneyText(row.amount, false) + "  (" + (share * 100).toInt() + "%)", style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(4.dp))
                GradientProgress(share)
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

/** Two bars per month (income and expenses) drawn with Compose only; no chart library. */
@Composable
private fun TrendChart(points: List<MonthPoint>) {
    val colors = HisabTheme.colors
    val max = points.maxOfOrNull { maxOf(it.income, it.expenses) }?.coerceAtLeast(1L) ?: 1L
    Column {
        Canvas(Modifier.fillMaxWidth().height(140.dp)) {
            val slot = size.width / points.size.coerceAtLeast(1)
            val barW = slot * 0.3f
            points.forEachIndexed { i, p ->
                fun bar(value: Long, offsetX: Float, color: androidx.compose.ui.graphics.Color) {
                    val h = if (value == 0L) 3.dp.toPx() else (size.height * value / max).coerceAtLeast(6.dp.toPx())
                    drawRoundRect(color, Offset(offsetX, size.height - h), Size(barW, h), CornerRadius(6.dp.toPx()))
                }
                val left = i * slot + (slot - barW * 2.2f) / 2
                bar(p.income, left, colors.income)
                bar(p.expenses, left + barW * 1.2f, colors.expense)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            points.forEach {
                Text(
                    it.month.format(DateTimeFormatter.ofPattern("MMM", Locale.getDefault())), Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Legend(colors.income, stringResource(R.string.type_income))
            Legend(colors.expense, stringResource(R.string.type_expense))
        }
    }
}

@Composable
private fun Legend(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(10.dp)) { drawCircle(color) }
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
