package com.personalhisab.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.personalhisab.app.ui.HisabRoot
import com.personalhisab.app.ui.theme.PersonalHisabTheme

// AppCompatActivity is required so per-app language changes (Bengali/English) apply on all API levels.
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { PersonalHisabTheme { HisabRoot() } }
    }
}
