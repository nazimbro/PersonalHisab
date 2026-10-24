package com.personalhisab.app.domain

import java.time.YearMonth
import java.time.ZoneId

/** Minimal view of a transaction for reporting. Android-free so it can be unit-tested on the JVM. */
data class ReportTx(val type: TxType, val amount: Poisha, val categoryId: String?, val epochMillis: Long)

data class CategoryTotal(val categoryId: String?, val amount: Poisha)

data class MonthPoint(val month: YearMonth, val income: Poisha, val expenses: Poisha)

object ReportCalculator {
    fun monthStart(month: YearMonth, zone: ZoneId): Long = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()

    fun monthEnd(month: YearMonth, zone: ZoneId): Long = monthStart(month.plusMonths(1), zone)

    /** Totals per category for [type] inside [startMillis, endMillis), biggest first. Transfers are never included. */
    fun categoryTotals(txs: List<ReportTx>, type: TxType, startMillis: Long, endMillis: Long): List<CategoryTotal> =
        txs.filter { it.type == type && it.epochMillis in startMillis until endMillis }
            .groupBy { it.categoryId }
            .map { (category, list) -> CategoryTotal(category, list.sumOf { it.amount }) }
            .sortedByDescending { it.amount }

    /** Income and expenses for the [months] months ending with [lastMonth], oldest first. */
    fun monthlyTrend(txs: List<ReportTx>, lastMonth: YearMonth, months: Int, zone: ZoneId): List<MonthPoint> =
        (months - 1 downTo 0).map { back ->
            val month = lastMonth.minusMonths(back.toLong())
            val start = monthStart(month, zone)
            val end = monthEnd(month, zone)
            val inRange = txs.filter { it.epochMillis in start until end }
            MonthPoint(
                month,
                inRange.filter { it.type == TxType.INCOME }.sumOf { it.amount },
                inRange.filter { it.type == TxType.EXPENSE }.sumOf { it.amount },
            )
        }
}

enum class BudgetLevel { OK, WARNING, OVER }

data class BudgetStatus(
    val limit: Poisha,
    val spent: Poisha,
    val remaining: Poisha, // negative when over budget
    val ratio: Float,
    val level: BudgetLevel,
)

object BudgetCalculator {
    const val WARN_AT = 0.8f

    fun status(limit: Poisha, spent: Poisha): BudgetStatus {
        val ratio = if (limit > 0) spent.toFloat() / limit.toFloat() else 0f
        val level = when {
            limit > 0 && spent > limit -> BudgetLevel.OVER
            ratio >= WARN_AT -> BudgetLevel.WARNING
            else -> BudgetLevel.OK
        }
        return BudgetStatus(limit, spent, limit - spent, ratio, level)
    }
}
