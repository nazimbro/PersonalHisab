package com.personalhisab.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AccountSettingsEntity::class, WalletEntity::class, CategoryEntity::class, TransactionEntity::class,
        SavingsGoalEntity::class, SavingsAllocationEntity::class, BudgetEntity::class, SyncMetadataEntity::class,
    ],
    version = 1,
    exportSchema = true, // schema JSON is written to app/schemas for migration tests
)
abstract class HisabDatabase : RoomDatabase() {
    abstract fun walletDao(): WalletDao
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun savingsDao(): SavingsDao
    abstract fun budgetDao(): BudgetDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        @Volatile private var instance: HisabDatabase? = null

        // Add Migration objects here when version increases. Never use fallbackToDestructiveMigration:
        // it would silently erase the user's financial records.
        fun get(context: Context): HisabDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, HisabDatabase::class.java, "personal_hisab.db")
                .build().also { instance = it }
        }
    }
}
