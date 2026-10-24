package com.personalhisab.app.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.personalhisab.app.data.local.AccountSettingsEntity
import com.personalhisab.app.data.local.HisabDatabase
import com.personalhisab.app.data.local.SyncMetadataEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Exports everything to one JSON file and restores from one. Restore MERGES: records that already exist
 * (same id) are kept as they are, missing ones are added. It runs in a single database transaction, so a
 * damaged file changes nothing.
 */
class BackupManager(private val context: Context, private val db: HisabDatabase) {

    suspend fun export(uri: Uri) = withContext(Dispatchers.IO) {
        val json = BackupCodec.encode(snapshot())
        val stream = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("Cannot open file")
        stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
    }

    /** @return the number of records that were added. */
    suspend fun import(uri: Uri): Int = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openInputStream(uri) ?: throw IOException("Cannot open file")
        val bytes = stream.use { it.readBytes() }
        if (bytes.size > MAX_BYTES) throw BackupFormatException("File is too large")
        restore(BackupCodec.decode(bytes.toString(Charsets.UTF_8)))
    }

    private suspend fun snapshot(): BackupData = BackupData(
        exportedAt = System.currentTimeMillis(),
        nickname = db.settingsDao().get()?.nickname.orEmpty(),
        wallets = db.walletDao().getAll(),
        categories = db.categoryDao().getAll(),
        goals = db.savingsDao().getGoals(),
        transactions = db.transactionDao().getAll(),
        allocations = db.savingsDao().getAllocations(),
        budgets = db.budgetDao().getAll(),
    )

    private suspend fun restore(d: BackupData): Int = db.withTransaction {
        var added = 0
        // Parents first so foreign keys are satisfied.
        added += db.walletDao().insertAllIgnore(d.wallets).count { it != -1L }
        added += db.categoryDao().insertAllIgnore(d.categories).count { it != -1L }
        added += db.savingsDao().insertGoalsIgnore(d.goals).count { it != -1L }
        added += db.transactionDao().insertAllIgnore(d.transactions).count { it != -1L }
        added += db.savingsDao().insertAllocationsIgnore(d.allocations).count { it != -1L }
        added += db.budgetDao().insertAllIgnore(d.budgets).count { it != -1L }
        if (d.nickname.isNotBlank() && db.settingsDao().get()?.nickname.isNullOrBlank()) {
            db.settingsDao().save(AccountSettingsEntity(nickname = d.nickname))
        }
        // Forget the last sync time so the restored (older) records are uploaded by the next cloud sync.
        db.settingsDao().saveSync(SyncMetadataEntity(lastSuccessfulSync = null, lastStatus = "RESTORED"))
        added
    }

    private companion object {
        const val MAX_BYTES = 50 * 1024 * 1024
    }
}
