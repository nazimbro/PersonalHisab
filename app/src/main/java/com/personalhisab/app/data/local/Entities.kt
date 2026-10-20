package com.personalhisab.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// IDs are random UUID strings so records stay unique across devices, backups and cloud sync.
// Money = Long poisha. Timestamps = epoch millis (UTC); local date is derived at display time.

@Entity(tableName = "account_settings")
data class AccountSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val nickname: String = "",
    val currencyCode: String = "BDT",
)

@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey val id: String,
    val name: String,
    val iconKey: String,
    val openingBalance: Long,
    val archived: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "categories", indices = [Index("kind")])
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,          // custom name, or empty when [nameKey] is a built-in
    val nameKey: String? = null, // built-in key, translated via string resources
    val kind: String,          // "INCOME" | "EXPENSE"
    val iconKey: String,
    val isCustom: Boolean,
    val archived: Boolean = false,
    val updatedAt: Long,
)

/**
 * Wallets use RESTRICT so deleting a wallet that has history is blocked by the database itself
 * (archive instead). Category uses SET_NULL so history survives a deleted category.
 */
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(WalletEntity::class, ["id"], ["walletId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(WalletEntity::class, ["id"], ["toWalletId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(CategoryEntity::class, ["id"], ["categoryId"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("walletId"), Index("toWalletId"), Index("categoryId"), Index("epochMillis"), Index("groupId")],
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: String,          // "INCOME" | "EXPENSE" | "TRANSFER"
    val amount: Long,
    val walletId: String,
    val toWalletId: String? = null,
    val categoryId: String? = null,
    val epochMillis: Long,
    val hasTime: Boolean = true,
    val description: String = "",
    val note: String = "",
    /** Links a transfer to its fee expense so both are edited/deleted together. */
    val groupId: String? = null,
    val isTransferFee: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey val id: String,
    val name: String,
    val targetAmount: Long,
    val targetDate: Long? = null,
    val archived: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
)

/** Signed amount: + allocate, - withdraw. This is the ONLY place savings are stored (no double counting). */
@Entity(
    tableName = "savings_allocations",
    foreignKeys = [ForeignKey(SavingsGoalEntity::class, ["id"], ["goalId"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index("goalId"), Index("epochMillis")],
)
data class SavingsAllocationEntity(
    @PrimaryKey val id: String,
    val goalId: String,
    val amount: Long,
    val epochMillis: Long,
    val note: String = "",
    val updatedAt: Long,
)

/** categoryId null = overall monthly budget. */
@Entity(tableName = "budgets", indices = [Index(value = ["year", "month", "categoryId"], unique = true)])
data class BudgetEntity(
    @PrimaryKey val id: String,
    val year: Int,
    val month: Int,
    val categoryId: String? = null,
    val limitAmount: Long,
    val updatedAt: Long,
)

@Entity(tableName = "sync_metadata")
data class SyncMetadataEntity(
    @PrimaryKey val id: Int = 1,
    val lastSuccessfulSync: Long? = null,
    val lastStatus: String = "NOT_CONFIGURED",
    val pendingRetry: Boolean = false,
)

/** Tombstone: remembers a deleted record so cloud sync can delete it on the user's other devices too. */
@Entity(tableName = "deletions")
data class DeletionEntity(
    @PrimaryKey val id: String, // "<collection>:<recordId>"
    val collection: String,
    val recordId: String,
    val deletedAt: Long,
)
