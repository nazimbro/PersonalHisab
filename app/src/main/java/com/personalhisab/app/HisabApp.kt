package com.personalhisab.app

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.personalhisab.app.data.HisabRepository
import com.personalhisab.app.data.local.HisabDatabase

class HisabApp : Application() {
    val repository by lazy { HisabRepository(HisabDatabase.get(this)) }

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
    }
}
