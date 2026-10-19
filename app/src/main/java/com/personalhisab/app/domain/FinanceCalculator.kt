package com.personalhisab.app.domain

/** Pure, Android-free calculation engine so it can be unit-tested on the JVM. */
object FinanceCalculator {

    /** Remove duplicate records by id, keeping the first occurrence. */
    fun dedupeTx(txs: List<MoneyTx>): List<MoneyTx> = txs.distinctBy { it.id }
    fun dedupeSavings(e: List<SavingsEntry>): List<SavingsEntry> = e.distinctBy { it.id }

    /** Wallet balance = opening + income - expense - transfers out + transfers in. */
    fun walletBalance(wallet: WalletInfo, txs: List<MoneyTx>): Poisha {
        var b = wallet.openingBalance
        for (t in dedupeTx(txs)) {
            when (t.type) {
                TxType.INCOME -> if (t.walletId == wallet.id) b += t.amount
                TxType.EXPENSE -> if (t.walletId == wallet.id) b -= t.amount
                TxType.TRANSFER -> {
                    if (t.walletId == wallet.id) b -= t.amount
                    if (t.toWalletId == wallet.id) b += t.amount
                }
            }
        }
        return b
    }

    fun totalIncome(txs: List<MoneyTx>): Poisha =
        dedupeTx(txs).filter { it.type == TxType.INCOME }.sumOf { it.amount }

    fun totalExpenses(txs: List<MoneyTx>): Poisha =
        dedupeTx(txs).filter { it.type == TxType.EXPENSE }.sumOf { it.amount }

    fun totalSavings(entries: List<SavingsEntry>): Poisha = dedupeSavings(entries).sumOf { it.amount }

    fun goalAllocated(entries: List<SavingsEntry>, goalId: String): Poisha =
        dedupeSavings(entries).filter { it.goalId == goalId }.sumOf { it.amount }

    /**
     * Current Balance   = Opening Balance + Total Income - Total Expenses
     * Available Balance = Current Balance - Total Savings Allocated
     * Transfers net to zero; savings never touch income/expenses.
     */
    fun summary(wallets: List<WalletInfo>, txs: List<MoneyTx>, savings: List<SavingsEntry>): Summary {
        val opening = wallets.sumOf { it.openingBalance }
        val income = totalIncome(txs)
        val expenses = totalExpenses(txs)
        val current = opening + income - expenses
        val saved = totalSavings(savings)
        return Summary(current, current - saved, saved, income, expenses)
    }

    /** Savings can only be set aside from money that is actually available. */
    fun canAllocate(summary: Summary, amount: Poisha) = amount > 0 && amount <= summary.availableBalance

    /** A withdrawal cannot exceed what that goal currently holds. */
    fun canWithdraw(goalAllocated: Poisha, amount: Poisha) = amount > 0 && amount <= goalAllocated

    /** Transfer needs a different, sufficient source wallet; fee is separate and also deducted from source. */
    fun canTransfer(sourceBalance: Poisha, amount: Poisha, fee: Poisha, from: String, to: String) =
        from != to && amount > 0 && fee >= 0 && amount + fee <= sourceBalance

    /**
     * Report for [startMillis, endMillis). Closing = opening + net, where opening is everything
     * that happened before [startMillis] (wallet opening balances + prior income - prior expenses).
     * Monthly figures never include lifetime totals.
     */
    fun monthlyReport(
        wallets: List<WalletInfo>,
        txs: List<MoneyTx>,
        savings: List<SavingsEntry>,
        startMillis: Long,
        endMillis: Long,
    ): MonthlyReport {
        val all = dedupeTx(txs)
        val before = all.filter { it.epochMillis < startMillis }
        val inRange = all.filter { it.epochMillis in startMillis until endMillis }
        val opening = wallets.sumOf { it.openingBalance } + totalIncome(before) - totalExpenses(before)
        val income = totalIncome(inRange)
        val expenses = totalExpenses(inRange)
        val net = income - expenses
        val s = dedupeSavings(savings).filter { it.epochMillis in startMillis until endMillis }
        return MonthlyReport(
            openingBalance = opening, income = income, expenses = expenses, net = net,
            closingBalance = opening + net,
            savingsAllocated = s.filter { it.amount > 0 }.sumOf { it.amount },
            savingsWithdrawn = s.filter { it.amount < 0 }.sumOf { -it.amount },
        )
    }

    /** Expense/income totals per category id for the given (already-filtered) records. */
    fun byCategory(txs: List<Pair<String?, Poisha>>): Map<String?, Poisha> =
        txs.groupBy({ it.first }, { it.second }).mapValues { it.value.sum() }
}
