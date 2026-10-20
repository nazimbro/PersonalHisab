package com.personalhisab.app.data.cloud

import android.content.Context
import android.util.Log
import androidx.annotation.StringRes
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.personalhisab.app.R
import com.personalhisab.app.data.COLLECTION_BUDGETS
import com.personalhisab.app.data.COLLECTION_TRANSACTIONS
import com.personalhisab.app.data.COLLECTION_WALLETS
import com.personalhisab.app.data.HisabRepository
import com.personalhisab.app.data.local.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

sealed interface SyncState {
    data object Idle : SyncState
    data object Syncing : SyncState
    data class Done(val at: Long) : SyncState
    data class Failed(@StringRes val message: Int) : SyncState
}

/**
 * Two-way sync between the local Room database (the source of truth, works offline) and Firestore at
 * `users/{uid}/...`. Conflict rule: the record with the newer `updatedAt` wins (last write wins).
 * Hard deletes travel as tombstones (`deletions`). Only changes newer than the last successful sync
 * (minus a small overlap for clock skew) are transferred.
 *
 * If a different account signs in on this phone than the one that owned the local data, the local
 * data is cleared first so two accounts are never mixed.
 */
class SyncManager(
    private val context: Context,
    private val db: HisabDatabase,
    private val auth: AuthRepository,
    private val repo: HisabRepository,
) {
    private val mutex = Mutex()
    private val _state = MutableStateFlow<SyncState>(SyncState.Idle)
    val state: StateFlow<SyncState> = _state.asStateFlow()

    private val firestore get() = FirebaseFirestore.getInstance()

    /** Syncs after login/app start and a few seconds after any local change. No-op if Firebase is not configured. */
    @OptIn(FlowPreview::class)
    fun start(scope: CoroutineScope) {
        if (!auth.isConfigured) return
        scope.launch {
            auth.user.map { it?.uid }.distinctUntilChanged().collect { uid -> if (uid != null) syncNow() }
        }
        scope.launch {
            merge(
                repo.wallets.map { }, repo.transactions.map { }, repo.categories.map { }, repo.allocations.map { },
                repo.budgets.map { }, repo.goals.map { }, repo.settings.map { },
            ).debounce(CHANGE_DEBOUNCE_MS).collect { if (auth.currentUser() != null) syncNow() }
        }
    }

    /** @return true when the sync finished successfully. Never throws except for coroutine cancellation. */
    suspend fun syncNow(): Boolean = mutex.withLock {
        val user = auth.currentUser() ?: return@withLock false
        _state.value = SyncState.Syncing
        val startedAt = System.currentTimeMillis()
        try {
            val finished = withTimeoutOrNull(SYNC_TIMEOUT_MS) { doSync(user.uid, startedAt); true }
            if (finished == true) {
                _state.value = SyncState.Done(startedAt)
                true
            } else {
                _state.value = SyncState.Failed(R.string.sync_error_network)
                false
            }
        } catch (e: CancellationException) {
            _state.value = SyncState.Idle
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Sync failed", e)
            _state.value = SyncState.Failed(errorMessage(e))
            false
        }
    }

    private suspend fun doSync(uid: String, startedAt: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val owner = prefs.getString(KEY_OWNER, null)
        var last = db.settingsDao().getSync()?.lastSuccessfulSync
        if (owner != null && owner != uid) {
            withContext(Dispatchers.IO) { db.clearAllTables() }
            repo.seedCategoriesIfEmpty(startedAt)
            last = null
        }
        prefs.edit().putString(KEY_OWNER, uid).apply()

        val since = if (last == null) 0L else maxOf(0L, last - OVERLAP_MS)
        val userDoc = firestore.collection("users").document(uid)

        val tombs = pullTombstones(userDoc, since).toMutableMap()
        db.deletionDao().getAll().forEach { t -> tombs[t.id] = maxOf(tombs[t.id] ?: 0L, t.deletedAt) }

        // Parents first so foreign keys are satisfied: wallets, categories, goals -> transactions, allocations, budgets.
        val wallets = db.walletDao()
        syncCollection("wallets", userDoc, since, tombs, wallets.getAll(), { it.id }, { it.updatedAt },
            { CloudMapper.walletToMap(it) }, { CloudMapper.walletFrom(it) }) { wallets.upsert(it) }
        val categories = db.categoryDao()
        syncCollection("categories", userDoc, since, tombs, categories.getAll(), { it.id }, { it.updatedAt },
            { CloudMapper.categoryToMap(it) }, { CloudMapper.categoryFrom(it) }) { categories.upsert(it) }
        val savings = db.savingsDao()
        syncCollection("goals", userDoc, since, tombs, savings.getGoals(), { it.id }, { it.updatedAt },
            { CloudMapper.goalToMap(it) }, { CloudMapper.goalFrom(it) }) { savings.upsertGoal(it) }
        val transactions = db.transactionDao()
        syncCollection("transactions", userDoc, since, tombs, transactions.getAll(), { it.id }, { it.updatedAt },
            { CloudMapper.transactionToMap(it) }, { CloudMapper.transactionFrom(it) }) { transactions.upsert(it) }
        syncCollection("allocations", userDoc, since, tombs, savings.getAllocations(), { it.id }, { it.updatedAt },
            { CloudMapper.allocationToMap(it) }, { CloudMapper.allocationFrom(it) }) { savings.upsertAllocation(it) }
        val budgets = db.budgetDao()
        syncCollection("budgets", userDoc, since, tombs, budgets.getAll(), { it.id }, { it.updatedAt },
            { CloudMapper.budgetToMap(it) }, { CloudMapper.budgetFrom(it) }) { budgets.upsert(it) }

        pushTombstones(userDoc, since)
        syncNickname(userDoc)

        db.settingsDao().saveSync(SyncMetadataEntity(lastSuccessfulSync = startedAt, lastStatus = "OK", pendingRetry = false))
    }

    /** Pull remote changes (newer wins), then push local changes the cloud does not have yet. */
    private suspend fun <T : Any> syncCollection(
        name: String, userDoc: DocumentReference, since: Long, tombs: Map<String, Long>,
        local: List<T>, idOf: (T) -> String, stampOf: (T) -> Long,
        toMap: (T) -> Map<String, Any?>, fromMap: (Map<String, Any?>) -> T?,
        upsertLocal: suspend (T) -> Unit,
    ) {
        val col = userDoc.collection(name)
        // Source.SERVER fails when offline instead of silently returning an empty cache.
        val remote = col.whereGreaterThan("updatedAt", since).get(Source.SERVER).await()
            .documents.mapNotNull { d -> d.data?.let(fromMap) }
        val remoteById = remote.associateBy(idOf)
        val localById = local.associateBy(idOf)
        fun deleted(id: String, stamp: Long) = (tombs["$name:$id"] ?: Long.MIN_VALUE) >= stamp

        for (r in remote) {
            val id = idOf(r)
            if (deleted(id, stampOf(r))) continue
            val l = localById[id]
            if (l == null || stampOf(r) > stampOf(l)) tryStep("apply $name/$id") { upsertLocal(r) }
        }

        val toPush = local.filter { l ->
            stampOf(l) > since && !deleted(idOf(l), stampOf(l)) &&
                (remoteById[idOf(l)]?.let { stampOf(l) > stampOf(it) } ?: true)
        }
        toPush.chunked(BATCH_SIZE).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { batch.set(col.document(idOf(it)), toMap(it)) }
            batch.commit().await()
        }
    }

    private suspend fun pullTombstones(userDoc: DocumentReference, since: Long): Map<String, Long> {
        val docs = userDoc.collection("deletions").whereGreaterThan("deletedAt", since).get(Source.SERVER).await().documents
        val result = mutableMapOf<String, Long>()
        for (d in docs) {
            val data = d.data ?: continue
            val collection = data["collection"] as? String ?: continue
            val recordId = data["recordId"] as? String ?: continue
            val at = (data["deletedAt"] as? Number)?.toLong() ?: continue
            result["$collection:$recordId"] = at
            tryStep("delete $collection/$recordId") { applyRemoteDeletion(collection, recordId, at) }
        }
        return result
    }

    /** Deletes the local row only if it was not edited after the deletion. Wallets with history are protected by the database. */
    private suspend fun applyRemoteDeletion(collection: String, recordId: String, at: Long) {
        when (collection) {
            COLLECTION_WALLETS -> db.walletDao().getAll().firstOrNull { it.id == recordId }
                ?.takeIf { it.updatedAt <= at }?.let { db.walletDao().delete(recordId) }
            COLLECTION_TRANSACTIONS -> db.transactionDao().get(recordId)
                ?.takeIf { it.updatedAt <= at }?.let { db.transactionDao().delete(recordId) }
            COLLECTION_BUDGETS -> db.budgetDao().getAll().firstOrNull { it.id == recordId }
                ?.takeIf { it.updatedAt <= at }?.let { db.budgetDao().delete(recordId) }
            else -> Unit
        }
    }

    private suspend fun pushTombstones(userDoc: DocumentReference, since: Long) {
        db.deletionDao().getAll().filter { it.deletedAt > since }.chunked(BATCH_SIZE / 2).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { t ->
                batch.set(
                    userDoc.collection("deletions").document(t.id),
                    mapOf("collection" to t.collection, "recordId" to t.recordId, "deletedAt" to t.deletedAt),
                )
                batch.delete(userDoc.collection(t.collection).document(t.recordId))
            }
            batch.commit().await()
        }
    }

    /** The nickname has no timestamp, so it only fills a blank on either side and never overwrites. */
    private suspend fun syncNickname(userDoc: DocumentReference) {
        val ref = userDoc.collection("profile").document("main")
        val local = db.settingsDao().get()?.nickname.orEmpty()
        val remote = ref.get(Source.SERVER).await().getString("nickname").orEmpty()
        when {
            local.isBlank() && remote.isNotBlank() -> db.settingsDao().save(AccountSettingsEntity(nickname = remote))
            local.isNotBlank() && remote.isBlank() -> ref.set(mapOf("nickname" to local)).await()
        }
    }

    /** One bad record must not abort the whole sync. */
    private suspend fun tryStep(what: String, block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Skipped: $what", e)
        }
    }

    private fun errorMessage(e: Exception): Int = when ((e as? FirebaseFirestoreException)?.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> R.string.sync_error_rules
        FirebaseFirestoreException.Code.UNAVAILABLE, FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> R.string.sync_error_network
        else -> R.string.sync_error_generic
    }

    private companion object {
        const val TAG = "HisabSync"
        const val PREFS = "sync"
        const val KEY_OWNER = "ownerUid"
        const val SYNC_TIMEOUT_MS = 60_000L
        const val CHANGE_DEBOUNCE_MS = 4_000L
        const val OVERLAP_MS = 5 * 60_000L // tolerates small clock differences between devices
        const val BATCH_SIZE = 400          // Firestore limit is 500 writes per batch
    }
}
