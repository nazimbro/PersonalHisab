package com.personalhisab.app

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.personalhisab.app.data.HisabRepository
import com.personalhisab.app.data.cloud.AuthRepository
import com.personalhisab.app.data.cloud.SyncManager
import com.personalhisab.app.data.local.HisabDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class HisabApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val database by lazy { HisabDatabase.get(this) }
    val repository by lazy { HisabRepository(database) }
    val auth by lazy { AuthRepository(this) }
    val sync by lazy { SyncManager(this, database, auth, repository) }

    override fun onCreate() {
        super.onCreate()
        // Bengali is the default language on first launch; the user's later choice is stored by AppCompat.
        val prefs = getSharedPreferences("boot", MODE_PRIVATE)
        if (!prefs.getBoolean("language_initialised", false)) {
            if (AppCompatDelegate.getApplicationLocales().isEmpty) {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("bn"))
            }
            prefs.edit().putBoolean("language_initialised", true).apply()
        }
        sync.start(appScope) // login/cloud sync; does nothing when Firebase is not configured
    }
}
