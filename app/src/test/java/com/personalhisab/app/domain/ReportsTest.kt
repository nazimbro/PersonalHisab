package com.personalhisab.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class ReportsTest {
    private val zone = ZoneOffset.UTC
    private fun at(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).atStartOfDay(zone).toInstant().toEpochMilli()

    private val txs = listOf(
        ReportTx(TxType.INCOME, 100_000, "salary", at(2026, 10, 5)),
        ReportTx(TxType.EXPENSE, 30_000, "food", at(2026, 10, 10)),
        ReportTx(TxType.EXPENSE, 20_000, null, at(2026, 10, 11)),
        ReportTx(TxType.TRANSFER, 50_000, null, at(2026, 10, 12)),   // never income or expense
        ReportTx(TxType.EXPENSE, 10_000, "food", at(2026, 9, 30)),    // previous month
    )

    @Test fun categoryTotals_sumPerCategory_biggestFirst_ignoreOtherMonthsAndTransfers() {
        val oct = YearMonth.of(2026, 10)
        val result = ReportCalculator.categoryTotals(txs, TxType.EXPENSE, ReportCalculator.monthStart(oct, zone), ReportCalculator.monthEnd(oct, zone))
        assertEquals(listOf(CategoryTotal("food", 30_000), CategoryTotal(null, 20_000)), result)
    }

    @Test fun monthBoundaries_areHalfOpen() {
        val oct = YearMonth.of(2026, 10)
        assertEquals(at(2026, 10, 1), ReportCalculator.monthStart(oct, zone))
        assertEquals(at(2026, 11, 1), ReportCalculator.monthEnd(oct, zone))
    }

    @Test fun monthlyTrend_oldestFirst_withZeroMonths() {
        val trend = ReportCalculator.monthlyTrend(txs, YearMonth.of(2026, 10), 3, zone)
        assertEquals(listOf(YearMonth.of(2026, 8), YearMonth.of(2026, 9), YearMonth.of(2026, 10)), trend.map { it.month })
        assertEquals(MonthPoint(YearMonth.of(2026, 8), 0, 0), trend[0])
        assertEquals(10_000L, trend[1].expenses)
        assertEquals(100_000L, trend[2].income)
        assertEquals(50_000L, trend[2].expenses)
    }

    @Test fun budgetStatus_levels() {
        assertEquals(BudgetLevel.OK, BudgetCalculator.status(100_000, 50_000).level)
        assertEquals(BudgetLevel.WARNING, BudgetCalculator.status(100_000, 80_000).level)
        val over = BudgetCalculator.status(100_000, 120_000)
        assertEquals(BudgetLevel.OVER, over.level)
        assertEquals(-20_000L, over.remaining)
        assertEquals(BudgetLevel.OK, BudgetCalculator.status(0, 5_000).level) // no limit set
    }

    @Test fun moneyPlain_roundTripsThroughParse() {
        assertEquals("1250.50", Money.plain(125_050))
        assertEquals(125_050L, Money.parse(Money.plain(125_050)))
        assertEquals("0.05", Money.plain(5))
        assertNull(Money.parse("abc"))
    }
}
