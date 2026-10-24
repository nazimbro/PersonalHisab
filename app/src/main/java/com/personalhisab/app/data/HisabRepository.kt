package com.personalhisab.app.data

import androidx.room.withTransaction
import com.personalhisab.app.data.local.*
import java.util.UUID

const val COLLECTION_WALLETS = "wallets"
const val COLLECTION_TRANSACTIONS = "transactions"
const val COLLECTION_BUDGETS = "budgets"

class HisabRepository(private val db: HisabDatabase) {
    private val walletDao = db.walletDao()
    private val txDao = db.transactionDao()
    private val categoryDao = db.categoryDao()
    private val savingsDao = db.savingsDao()
    private val budgetDao = db.budgetDao()
    private val settingsDao = db.settingsDao()
    private val deletionDao = db.deletionDao()

    val wallets = walletDao.observeAll()
    val categories = categoryDao.observeActive()
    val transactions = txDao.observeAll()
    val goals = savingsDao.observeGoals()
    val allocations = savingsDao.observeAllocations()
    val budgets = budgetDao.observeAll()
    val settings = settingsDao.observe()

    private fun id() = UUID.randomUUID().toString()

    /** Built-in categories have stable ids so backup merges can detect duplicates. */
    suspend fun seedCategoriesIfEmpty(now: Long) {
        if (categoryDao.count() > 0) return
        fun c(kind: String, key: String, icon: String) =
            CategoryEntity("builtin_${kind.lowercase()}_$key", "", key, kind, icon, false, false, now)
        categoryDao.insertAllIgnore(
            listOf(
                c("INCOME", "salary", "work"), c("INCOME", "business", "business"),
                c("INCOME", "freelancing", "laptop"), c("INCOME", "gift", "gift"),
                c("INCOME", "refund", "refund"), c("INCOME", "other_income", "more"),
                c("EXPENSE", "food", "food"), c("EXPENSE", "transport", "bus"),
                c("EXPENSE", "shopping", "shopping"), c("EXPENSE", "recharge", "phone"),
                c("EXPENSE", "internet", "wifi"), c("EXPENSE", "bills", "bill"),
                c("EXPENSE", "education", "school"), c("EXPENSE", "health", "health"),
                c("EXPENSE", "family", "family"), c("EXPENSE", "entertainment", "movie"),
                c("EXPENSE", "other_expense", "more"),
            )
        )
    }

    suspend fun addWallet(name: String, iconKey: String, opening: Long, now: Long) =
        walletDao.insert(WalletEntity(id(), name.trim(), iconKey, opening, false, now, now))

    suspend fun updateWallet(w: WalletEntity, now: Long) = walletDao.update(w.copy(updatedAt = now))

    /** @return true if deleted, false if archived because it has history. */
    suspend fun deleteOrArchiveWallet(id: String, now: Long): Boolean {
        val deleted = walletDao.deleteOrArchive(id, now)
        if (deleted) recordDeletion(COLLECTION_WALLETS, id, now) // so cloud sync removes it on other devices
        return deleted
    }

    /** Must be called whenever a synced record is hard-deleted (wallets, transactions, budgets). */
    suspend fun recordDeletion(collection: String, recordId: String, now: Long) =
        deletionDao.insert(DeletionEntity("$collection:$recordId", collection, recordId, now))

    suspend fun saveNickname(name: String) = settingsDao.save(AccountSettingsEntity(nickname = name.trim()))

    suspend fun addIncomeExpense(
        type: String, amount: Long, walletId: String, categoryId: String?,
        epochMillis: Long, hasTime: Boolean, description: String, note: String, now: Long,
    ) = txDao.insert(
        TransactionEntity(id(), type, amount, walletId, null, categoryId, epochMillis, hasTime,
            description.trim(), note.trim(), null, false, now, now)
    )

    /** Transfer and its optional fee expense are written atomically and share a groupId. */
    suspend fun addTransfer(
        amount: Long, fee: Long, fromId: String, toId: String,
        epochMillis: Long, hasTime: Boolean, description: String, note: String, now: Long,
    ) {
        val group = id()
        val transfer = TransactionEntity(id(), "TRANSFER", amount, fromId, toId, null, epochMillis, hasTime,
            description.trim(), note.trim(), group, false, now, now)
        val feeTx = if (fee > 0) TransactionEntity(id(), "EXPENSE", fee, fromId, null, null, epochMillis, hasTime,
            "", "", group, true, now, now) else null
        txDao.insertTransfer(transfer, feeTx)
    }
    // ---- transactions: edit / delete -------------------------------------------------------------

    suspend fun updateTransaction(t: TransactionEntity, now: Long) = txDao.update(t.copy(updatedAt = now))

    /** Edits a transfer and keeps its fee row in step (update, create or remove) in ONE database transaction. */
    suspend fun updateTransfer(
        original: TransactionEntity, feeRow: TransactionEntity?, amount: Long, newFee: Long,
        fromId: String, toId: String, epochMillis: Long, hasTime: Boolean, description: String, note: String, now: Long,
    ) {
        db.withTransaction {
            txDao.update(
                original.copy(amount = amount, walletId = fromId, toWalletId = toId, epochMillis = epochMillis,
                    hasTime = hasTime, description = description.trim(), note = note.trim(), updatedAt = now)
            )
            applyFee(original, feeRow, newFee, fromId, epochMillis, hasTime, now)
        }
    }

    private suspend fun applyFee(
        transfer: TransactionEntity, feeRow: TransactionEntity?, newFee: Long,
        fromId: String, epochMillis: Long, hasTime: Boolean, now: Long,
    ) {
        if (newFee > 0 && feeRow != null) {
            txDao.update(feeRow.copy(amount = newFee, walletId = fromId, epochMillis = epochMillis, hasTime = hasTime, updatedAt = now))
        } else if (newFee > 0) {
            txDao.insert(
                TransactionEntity(id(), "EXPENSE", newFee, fromId, null, null, epochMillis, hasTime, "", "",
                    transfer.groupId, true, now, now)
            )
        } else if (feeRow != null) {
            txDao.delete(feeRow.id)
            recordDeletion(COLLECTION_TRANSACTIONS, feeRow.id, now)
        }
    }

    /** Deletes a transaction (a transfer takes its fee row with it) and records tombstones for cloud sync. */
    suspend fun deleteTransaction(t: TransactionEntity, now: Long) {
        db.withTransaction {
            val rows = if (t.groupId != null) txDao.byGroup(t.groupId) else listOf(t)
            txDao.deleteWithGroup(t)
            rows.forEach { recordDeletion(COLLECTION_TRANSACTIONS, it.id, now) }
        }
    }

    // ---- budgets ---------------------------------------------------------------------------------

    /** Sets (or, with limit <= 0, removes) the budget for a month. [categoryId] null = overall monthly budget. */
    suspend fun setBudget(year: Int, month: Int, categoryId: String?, limit: Long, now: Long) {
        val existing = budgetDao.getAll().firstOrNull { it.year == year && it.month == month && it.categoryId == categoryId }
        if (limit <= 0) {
            if (existing != null) deleteBudget(existing.id, now)
            return
        }
        budgetDao.upsert(BudgetEntity(existing?.id ?: id(), year, month, categoryId, limit, now))
    }

    suspend fun deleteBudget(budgetId: String, now: Long) {
        budgetDao.delete(budgetId)
        recordDeletion(COLLECTION_BUDGETS, budgetId, now)
    }

    /** Copies every budget of one month into another, without overwriting budgets that already exist there. */
    suspend fun copyBudgets(fromYear: Int, fromMonth: Int, toYear: Int, toMonth: Int, now: Long) {
        val all = budgetDao.getAll()
        all.filter { it.year == fromYear && it.month == fromMonth }.forEach { b ->
            val exists = all.any { it.year == toYear && it.month == toMonth && it.categoryId == b.categoryId }
            if (!exists) budgetDao.upsert(BudgetEntity(id(), toYear, toMonth, b.categoryId, b.limitAmount, now))
        }
    }

    // ---- savings goals ---------------------------------------------------------------------------

    suspend fun addGoal(name: String, target: Long, targetDate: Long?, now: Long) =
        savingsDao.insertGoal(SavingsGoalEntity(id(), name.trim(), target, targetDate, false, now, now))

    suspend fun updateGoal(g: SavingsGoalEntity, now: Long) = savingsDao.updateGoal(g.copy(updatedAt = now))

    /** [signedAmount]: positive = set aside for the goal, negative = take back out. Never touches income/expense. */
    suspend fun addAllocation(goalId: String, signedAmount: Long, note: String, epochMillis: Long, now: Long) =
        savingsDao.insertAllocation(SavingsAllocationEntity(id(), goalId, signedAmount, epochMillis, note.trim(), now))
}
