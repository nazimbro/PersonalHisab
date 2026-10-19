package com.personalhisab.app.ui

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.personalhisab.app.HisabApp
import com.personalhisab.app.R
import com.personalhisab.app.data.local.*
import com.personalhisab.app.domain.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class WalletUi(val wallet: WalletEntity, val balance: Poisha)
data class GoalUi(val goal: SavingsGoalEntity, val allocated: Poisha)

data class AppState(
    val loaded: Boolean = false,
    val nickname: String = "",
    val wallets: List<WalletUi> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val summary: Summary = Summary(0, 0, 0, 0, 0),
    val todayIncome: Poisha = 0,
    val todayExpense: Poisha = 0,
    val weekDays: List<Long> = emptyList(),      // start-of-day epoch millis, oldest first
    val weekSpend: List<Poisha> = emptyList(),
    val monthBudget: Poisha? = null,             // overall budget for current month
    val monthSpent: Poisha = 0,
    val goals: List<GoalUi> = emptyList(),
)

sealed interface SaveResult {
    data object Ok : SaveResult
    data class Error(@StringRes val message: Int) : SaveResult
}

private data class Raw(
    val wallets: List<WalletEntity>, val txs: List<TransactionEntity>, val cats: List<CategoryEntity>,
    val alloc: List<SavingsAllocationEntity>, val budgets: List<BudgetEntity>,
)

class HisabViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as HisabApp).repository
    private val zone get() = ZoneId.systemDefault()

    init { viewModelScope.launch { repo.seedCategoriesIfEmpty(System.currentTimeMillis()) } }

    val state: StateFlow<AppState> = combine(
        combine(repo.wallets, repo.transactions, repo.categories, repo.allocations, repo.budgets, ::Raw),
        repo.goals, repo.settings,
    ) { raw, goals, settings -> buildState(raw, goals, settings?.nickname.orEmpty()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppState())

    private fun dayStart(date: LocalDate) = date.atStartOfDay(zone).toInstant().toEpochMilli()

    private fun buildState(raw: Raw, goals: List<SavingsGoalEntity>, nickname: String): AppState {
        val money = raw.txs.map { MoneyTx(it.id, TxType.valueOf(it.type), it.amount, it.walletId, it.toWalletId, it.epochMillis) }
        val infos = raw.wallets.map { WalletInfo(it.id, it.openingBalance) }
        val savings = raw.alloc.map { SavingsEntry(it.id, it.goalId, it.amount, it.epochMillis) }
        val today = LocalDate.now(zone)
        val todayStart = dayStart(today); val tomorrow = dayStart(today.plusDays(1))
        val todayTx = money.filter { it.epochMillis in todayStart until tomorrow }
        val days = (6 downTo 0).map { dayStart(today.minusDays(it.toLong())) }
        val spend = days.map { s ->
            FinanceCalculator.totalExpenses(money.filter { it.epochMillis in s until s + 86_400_000L })
        }
        val monthStart = dayStart(today.withDayOfMonth(1)); val monthEnd = dayStart(today.withDayOfMonth(1).plusMonths(1))
        val spent = FinanceCalculator.totalExpenses(money.filter { it.epochMillis in monthStart until monthEnd })
        val budget = raw.budgets.firstOrNull { it.categoryId == null && it.year == today.year && it.month == today.monthValue }
        return AppState(
            loaded = true, nickname = nickname,
            wallets = raw.wallets.map { WalletUi(it, FinanceCalculator.walletBalance(WalletInfo(it.id, it.openingBalance), money)) },
            categories = raw.cats, transactions = raw.txs,
            summary = FinanceCalculator.summary(infos, money, savings),
            todayIncome = FinanceCalculator.totalIncome(todayTx), todayExpense = FinanceCalculator.totalExpenses(todayTx),
            weekDays = days, weekSpend = spend, monthBudget = budget?.limitAmount, monthSpent = spent,
            goals = goals.map { g -> GoalUi(g, FinanceCalculator.goalAllocated(savings, g.id)) },
        )
    }

    private fun launchSafe(block: suspend () -> Unit) = viewModelScope.launch { runCatching { block() } }

    fun saveNickname(name: String) = launchSafe { repo.saveNickname(name) }

    fun addWallet(name: String, iconKey: String, opening: Poisha) =
        launchSafe { repo.addWallet(name, iconKey, opening, System.currentTimeMillis()) }
    fun updateWallet(w: WalletEntity) = launchSafe { repo.updateWallet(w, System.currentTimeMillis()) }
    fun deleteOrArchiveWallet(id: String) = launchSafe { repo.deleteOrArchiveWallet(id, System.currentTimeMillis()) }

    /** Validates then writes. Runs on viewModelScope; [onResult] is called on the main thread. */
    fun saveTransaction(
        type: TxType, amount: Poisha?, fee: Poisha?, walletId: String?, toWalletId: String?, categoryId: String?,
        epochMillis: Long, hasTime: Boolean, description: String, note: String, onResult: (SaveResult) -> Unit,
    ) {
        if (amount == null || amount <= 0) return onResult(SaveResult.Error(R.string.error_amount_required))
        if (walletId == null) return onResult(SaveResult.Error(R.string.error_wallet_required))
        viewModelScope.launch {
            val result = runCatching {
                val now = System.currentTimeMillis()
                if (type == TxType.TRANSFER) {
                    if (toWalletId == null) return@runCatching SaveResult.Error(R.string.error_wallet_required)
                    if (toWalletId == walletId) return@runCatching SaveResult.Error(R.string.error_same_wallet)
                    val f = fee ?: 0L
                    val src = state.value.wallets.firstOrNull { it.wallet.id == walletId }?.balance ?: 0L
                    if (!FinanceCalculator.canTransfer(src, amount, f, walletId, toWalletId))
                        return@runCatching SaveResult.Error(R.string.error_insufficient_available)
                    repo.addTransfer(amount, f, walletId, toWalletId, epochMillis, hasTime, description, note, now)
                } else {
                    repo.addIncomeExpense(type.name, amount, walletId, categoryId, epochMillis, hasTime, description, note, now)
                }
                SaveResult.Ok
            }.getOrElse { SaveResult.Error(R.string.error_generic) }
            onResult(result)
        }
    }
}
