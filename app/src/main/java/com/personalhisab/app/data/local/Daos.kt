package com.personalhisab.app.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WalletDao {
    @Query("SELECT * FROM wallets ORDER BY archived, createdAt")
    fun observeAll(): Flow<List<WalletEntity>>
    @Query("SELECT * FROM wallets")
    suspend fun getAll(): List<WalletEntity>
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insert(w: WalletEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAllIgnore(w: List<WalletEntity>): List<Long>
    @Update suspend fun update(w: WalletEntity)
    /** Insert-or-update WITHOUT delete+insert, so RESTRICT foreign keys are not tripped (used by cloud sync). */
    @Upsert suspend fun upsert(w: WalletEntity)
    @Query("SELECT COUNT(*) FROM transactions WHERE walletId = :id OR toWalletId = :id")
    suspend fun transactionCount(id: String): Int
    @Query("DELETE FROM wallets WHERE id = :id") suspend fun delete(id: String)

    /** Safe delete: wallets with history are archived instead, so no history is ever lost. */
    @Transaction
    suspend fun deleteOrArchive(id: String, now: Long): Boolean {
        return if (transactionCount(id) == 0) { delete(id); true }
        else { getAll().firstOrNull { it.id == id }?.let { update(it.copy(archived = true, updatedAt = now)) }; false }
    }
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY epochMillis DESC")
    fun observeAll(): Flow<List<TransactionEntity>>
    @Query("SELECT * FROM transactions ORDER BY epochMillis DESC")
    suspend fun getAll(): List<TransactionEntity>
    @Query("SELECT * FROM transactions WHERE id = :id") suspend fun get(id: String): TransactionEntity?
    @Query("SELECT * FROM transactions WHERE groupId = :groupId") suspend fun byGroup(groupId: String): List<TransactionEntity>
    @Query("SELECT * FROM transactions WHERE walletId = :w OR toWalletId = :w ORDER BY epochMillis DESC")
    fun observeForWallet(w: String): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insert(t: TransactionEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAllIgnore(t: List<TransactionEntity>): List<Long>
    @Update suspend fun update(t: TransactionEntity)
    @Upsert suspend fun upsert(t: TransactionEntity)
    @Query("DELETE FROM transactions WHERE id = :id") suspend fun delete(id: String)
    @Query("DELETE FROM transactions WHERE groupId = :groupId") suspend fun deleteGroup(groupId: String)

    /** Transfer + optional fee are written in ONE database transaction; the transfer itself is never an expense. */
    @Transaction
    suspend fun insertTransfer(transfer: TransactionEntity, fee: TransactionEntity?) {
        insert(transfer)
        if (fee != null) insert(fee)
    }

    /** Deleting a transfer also deletes its fee so balances stay reconciled. */
    @Transaction
    suspend fun deleteWithGroup(t: TransactionEntity) {
        if (t.groupId != null) deleteGroup(t.groupId) else delete(t.id)
    }
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE archived = 0 ORDER BY kind, isCustom, name")
    fun observeActive(): Flow<List<CategoryEntity>>
    @Query("SELECT * FROM categories") suspend fun getAll(): List<CategoryEntity>
    @Query("SELECT COUNT(*) FROM categories") suspend fun count(): Int
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAllIgnore(c: List<CategoryEntity>): List<Long>
    @Update suspend fun update(c: CategoryEntity)
    @Upsert suspend fun upsert(c: CategoryEntity)
}

@Dao
interface SavingsDao {
    @Query("SELECT * FROM savings_goals ORDER BY archived, createdAt")
    fun observeGoals(): Flow<List<SavingsGoalEntity>>
    @Query("SELECT * FROM savings_goals") suspend fun getGoals(): List<SavingsGoalEntity>
    @Query("SELECT * FROM savings_allocations ORDER BY epochMillis DESC")
    fun observeAllocations(): Flow<List<SavingsAllocationEntity>>
    @Query("SELECT * FROM savings_allocations") suspend fun getAllocations(): List<SavingsAllocationEntity>
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertGoal(g: SavingsGoalEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertGoalsIgnore(g: List<SavingsGoalEntity>): List<Long>
    @Update suspend fun updateGoal(g: SavingsGoalEntity)
    @Upsert suspend fun upsertGoal(g: SavingsGoalEntity)
    @Upsert suspend fun upsertAllocation(a: SavingsAllocationEntity)
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertAllocation(a: SavingsAllocationEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAllocationsIgnore(a: List<SavingsAllocationEntity>): List<Long>
    @Query("SELECT COALESCE(SUM(amount),0) FROM savings_allocations WHERE goalId = :goalId")
    suspend fun goalTotal(goalId: String): Long
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets ORDER BY year DESC, month DESC")
    fun observeAll(): Flow<List<BudgetEntity>>
    @Query("SELECT * FROM budgets") suspend fun getAll(): List<BudgetEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(b: BudgetEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAllIgnore(b: List<BudgetEntity>): List<Long>
    @Query("DELETE FROM budgets WHERE id = :id") suspend fun delete(id: String)
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM account_settings WHERE id = 1") fun observe(): Flow<AccountSettingsEntity?>
    @Query("SELECT * FROM account_settings WHERE id = 1") suspend fun get(): AccountSettingsEntity?
    @Query("SELECT * FROM sync_metadata WHERE id = 1") suspend fun getSync(): SyncMetadataEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun save(s: AccountSettingsEntity)
    @Query("SELECT * FROM sync_metadata WHERE id = 1") fun observeSync(): Flow<SyncMetadataEntity?>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveSync(s: SyncMetadataEntity)
}

@Dao
interface DeletionDao {
    @Query("SELECT * FROM deletions") suspend fun getAll(): List<DeletionEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(d: DeletionEntity)
}
