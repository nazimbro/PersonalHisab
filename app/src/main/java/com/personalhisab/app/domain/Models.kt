package com.personalhisab.app.domain

/** All money is a Long number of POISHA (1 taka = 100 poisha). No floating point anywhere. */
typealias Poisha = Long

enum class TxType { INCOME, EXPENSE, TRANSFER }

/**
 * A balance-affecting record.
 * - INCOME/EXPENSE: affect [walletId].
 * - TRANSFER: moves [amount] from [walletId] to [toWalletId]; never income/expense.
 *   A transfer fee is recorded as a SEPARATE EXPENSE transaction on the source wallet.
 */
data class MoneyTx(
    val id: String,
    val type: TxType,
    val amount: Poisha,
    val walletId: String,
    val toWalletId: String? = null,
    val epochMillis: Long,
)

data class WalletInfo(val id: String, val openingBalance: Poisha)

/** Signed: positive = allocate to goal, negative = withdraw from goal. Not income, not expense. */
data class SavingsEntry(val id: String, val goalId: String, val amount: Poisha, val epochMillis: Long)

data class Summary(
    val currentBalance: Poisha,
    val availableBalance: Poisha,
    val totalSavings: Poisha,
    val totalIncome: Poisha,
    val totalExpenses: Poisha,
)

data class MonthlyReport(
    val openingBalance: Poisha,
    val income: Poisha,
    val expenses: Poisha,
    val net: Poisha,
    val closingBalance: Poisha,
    val savingsAllocated: Poisha,   // gross allocations in the month
    val savingsWithdrawn: Poisha,   // gross withdrawals in the month (positive number)
)
