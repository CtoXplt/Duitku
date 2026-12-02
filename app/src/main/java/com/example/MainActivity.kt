package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.DuitkuDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.repository.DuitkuRepository
import com.example.ui.screens.DuitkuApp
import com.example.ui.theme.DuitkuTheme
import com.example.ui.viewmodel.DuitkuViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = DuitkuDatabase.getInstance(applicationContext)
        val settingsStore = SettingsDataStore(applicationContext)
        val repository = DuitkuRepository(database, settingsStore)
        val viewModel = ViewModelProvider(
            this,
            DuitkuViewModel.Factory(repository)
        )[DuitkuViewModel::class.java]

        setContent {
            val settings by viewModel.settingsState.collectAsStateWithLifecycle()
            DuitkuTheme(themeMode = settings.themeMode) {
                DuitkuApp(viewModel = viewModel)
            }
        }
    }
}
