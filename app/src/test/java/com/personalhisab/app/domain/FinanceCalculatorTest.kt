package com.personalhisab.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun taka(t: Long): Poisha = t * 100

class FinanceCalculatorTest {
    private val cash = WalletInfo("cash", taka(3000))
    private val bkash = WalletInfo("bkash", taka(2000))
    private val wallets = listOf(cash, bkash)

    private fun inc(id: String, amt: Long, w: String = "cash", t: Long = 1_000) = MoneyTx(id, TxType.INCOME, taka(amt), w, null, t)
    private fun exp(id: String, amt: Long, w: String = "cash", t: Long = 1_000) = MoneyTx(id, TxType.EXPENSE, taka(amt), w, null, t)
    private fun tr(id: String, amt: Long, from: String, to: String, t: Long = 1_000) = MoneyTx(id, TxType.TRANSFER, taka(amt), from, to, t)
    private fun sav(id: String, amt: Long, t: Long = 1_000) = SavingsEntry(id, "g1", taka(amt), t)

    @Test fun specExample_opening5000_income2000_expense500_savings1000() {
        val s = FinanceCalculator.summary(wallets, listOf(inc("i", 2000), exp("e", 500)), listOf(sav("s", 1000)))
        assertEquals(taka(6500), s.currentBalance)
        assertEquals(taka(1000), s.totalSavings)
        assertEquals(taka(5500), s.availableBalance)
        assertEquals(taka(2000), s.totalIncome)
        assertEquals(taka(500), s.totalExpenses)
    }

    @Test fun openingBalanceOnly() {
        val s = FinanceCalculator.summary(wallets, emptyList(), emptyList())
        assertEquals(taka(5000), s.currentBalance)
        assertEquals(taka(5000), s.availableBalance)
    }

    @Test fun transfer_movesBetweenWallets_notIncomeOrExpense() {
        val txs = listOf(tr("t", 1000, "cash", "bkash"))
        assertEquals(taka(2000), FinanceCalculator.walletBalance(cash, txs))
        assertEquals(taka(3000), FinanceCalculator.walletBalance(bkash, txs))
        val s = FinanceCalculator.summary(wallets, txs, emptyList())
        assertEquals(taka(5000), s.currentBalance)
        assertEquals(0L, s.totalIncome)
        assertEquals(0L, s.totalExpenses)
    }

    @Test fun transferFee_isSeparateExpense_onSourceWallet() {
        val txs = listOf(tr("t", 1000, "cash", "bkash"), exp("fee", 18, "cash"))
        assertEquals(taka(1982), FinanceCalculator.walletBalance(cash, txs))
        assertEquals(taka(3000), FinanceCalculator.walletBalance(bkash, txs))
        val s = FinanceCalculator.summary(wallets, txs, emptyList())
        assertEquals(taka(18), s.totalExpenses)
        assertEquals(taka(4982), s.currentBalance)
    }

    @Test fun duplicateTransferNotCountedTwice() {
        val t = tr("t", 1000, "cash", "bkash")
        assertEquals(taka(2000), FinanceCalculator.walletBalance(cash, listOf(t, t)))
    }

    @Test fun walletBalancesReconcileWithOverallBalance() {
        val txs = listOf(inc("i", 700, "bkash"), exp("e", 200, "cash"), tr("t", 500, "bkash", "cash"))
        val sum = wallets.sumOf { FinanceCalculator.walletBalance(it, txs) }
        assertEquals(FinanceCalculator.summary(wallets, txs, emptyList()).currentBalance, sum)
    }

    @Test fun savingsAllocation_isNotExpense_andDoesNotReduceCurrentBalance() {
        val s = FinanceCalculator.summary(wallets, emptyList(), listOf(sav("s", 1500)))
        assertEquals(taka(5000), s.currentBalance)
        assertEquals(taka(3500), s.availableBalance)
        assertEquals(0L, s.totalExpenses)
    }

    @Test fun savingsWithdrawal_increasesAvailable_reducesAllocation() {
        val e = listOf(sav("a", 1500), sav("w", -500))
        val s = FinanceCalculator.summary(wallets, emptyList(), e)
        assertEquals(taka(1000), s.totalSavings)
        assertEquals(taka(4000), s.availableBalance)
        assertEquals(taka(1000), FinanceCalculator.goalAllocated(e, "g1"))
    }

    @Test fun savingsGuards() {
        val s = FinanceCalculator.summary(wallets, emptyList(), listOf(sav("a", 1000)))
        assertTrue(FinanceCalculator.canAllocate(s, taka(4000)))
        assertFalse(FinanceCalculator.canAllocate(s, taka(4001))) // same money can't be saved twice
        assertTrue(FinanceCalculator.canWithdraw(taka(1000), taka(1000)))
        assertFalse(FinanceCalculator.canWithdraw(taka(1000), taka(1001)))
    }

    @Test fun transferGuards() {
        assertTrue(FinanceCalculator.canTransfer(taka(100), taka(90), taka(10), "a", "b"))
        assertFalse(FinanceCalculator.canTransfer(taka(100), taka(91), taka(10), "a", "b"))
        assertFalse(FinanceCalculator.canTransfer(taka(100), taka(10), 0, "a", "a"))
    }

    @Test fun editingTransaction_recalculates() {
        val before = listOf(exp("e", 500))
        val after = listOf(exp("e", 800)) // edit = same id, new amount
        assertEquals(taka(4500), FinanceCalculator.summary(wallets, before, emptyList()).currentBalance)
        assertEquals(taka(4200), FinanceCalculator.summary(wallets, after, emptyList()).currentBalance)
    }

    @Test fun deletingTransaction_recalculates() {
        val all = listOf(inc("i", 2000), exp("e", 500))
        val s = FinanceCalculator.summary(wallets, all.filterNot { it.id == "e" }, emptyList())
        assertEquals(taka(7000), s.currentBalance)
    }

    @Test fun monthlyReport_closingReconcilesWithOpening_andExcludesLifetimeTotals() {
        val jan = 0L; val feb = 1000L; val mar = 2000L
        val txs = listOf(inc("a", 1000, t = 500), exp("b", 300, t = 600),        // before February
            inc("c", 2000, t = 1100), exp("d", 500, t = 1200), tr("x", 100, "cash", "bkash", t = 1300), // in February
            inc("e", 9999, t = 2500))                                             // after February
        val r = FinanceCalculator.monthlyReport(wallets, txs, listOf(sav("s", 400, 1150)), feb, mar)
        assertEquals(taka(5700), r.openingBalance) // 5000 + 1000 - 300
        assertEquals(taka(2000), r.income)
        assertEquals(taka(500), r.expenses)
        assertEquals(taka(1500), r.net)
        assertEquals(taka(7200), r.closingBalance)
        assertEquals(taka(400), r.savingsAllocated)
        // January report closing must equal February opening
        val januaryReport = FinanceCalculator.monthlyReport(wallets, txs, emptyList(), jan, feb)
        assertEquals(januaryReport.closingBalance, r.openingBalance)
    }

    @Test fun money_parseAndFormat_noFloatingPoint() {
        assertEquals(125050L, Money.parse("1,250.5"))
        assertEquals(125050L, Money.parse("১২৫০.৫"))
        assertEquals(10L, Money.parse("0.10"))
        assertNull(Money.parse("12.345"))
        assertNull(Money.parse("abc"))
        assertEquals("৳1,250.50", Money.format(125050L))
        assertEquals("-৳0.05", Money.format(-5L))
        assertEquals("৳১,২৫০.৫০", Money.format(125050L, bengaliDigits = true))
        assertEquals(30L, 10L + 20L) // sanity: 0.1 + 0.2 style errors impossible in integer poisha
    }
}
