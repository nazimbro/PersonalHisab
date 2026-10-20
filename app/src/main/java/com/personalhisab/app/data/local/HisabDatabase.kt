package com.personalhisab.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AccountSettingsEntity::class, WalletEntity::class, CategoryEntity::class, TransactionEntity::class,
        SavingsGoalEntity::class, SavingsAllocationEntity::class, BudgetEntity::class, SyncMetadataEntity::class,
        DeletionEntity::class,
    ],
    version = 2,
    exportSchema = true, // schema JSON is written to app/schemas for migration tests
)
abstract class HisabDatabase : RoomDatabase() {
    abstract fun walletDao(): WalletDao
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun savingsDao(): SavingsDao
    abstract fun budgetDao(): BudgetDao
    abstract fun settingsDao(): SettingsDao
    abstract fun deletionDao(): DeletionDao

    companion object {
        @Volatile private var instance: HisabDatabase? = null

        /** v1 -> v2: adds the deletions table used by cloud sync. No existing data is touched. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `deletions` (`id` TEXT NOT NULL, `collection` TEXT NOT NULL, " +
                        "`recordId` TEXT NOT NULL, `deletedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
            }
        }

        // Add further Migration objects when the version increases. Never use fallbackToDestructiveMigration:
        // it would silently erase the user's financial records.
        fun get(context: Context): HisabDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, HisabDatabase::class.java, "personal_hisab.db")
                .addMigrations(MIGRATION_1_2)
                .build().also { instance = it }
        }
    }
}
