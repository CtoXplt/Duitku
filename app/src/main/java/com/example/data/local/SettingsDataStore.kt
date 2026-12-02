package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.SettingsState
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.duitkuDataStore: DataStore<Preferences> by preferencesDataStore(name = "duitku_v1_settings")

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val MONTHLY_BUDGET = longPreferencesKey("monthly_budget")
        val BUDGET_ALERT_80 = booleanPreferencesKey("budget_alert_80")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val SHOW_CUMULATIVE = booleanPreferencesKey("show_cumulative_balance")
    }

    val settingsFlow: Flow<SettingsState> = context.duitkuDataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val theme = ThemeMode.entries.firstOrNull { it.name == themeStr } ?: ThemeMode.SYSTEM
        SettingsState(
            themeMode = theme,
            monthlyBudget = prefs[Keys.MONTHLY_BUDGET] ?: 0L,
            budgetAlert80Enabled = prefs[Keys.BUDGET_ALERT_80] ?: true,
            pinHash = prefs[Keys.PIN_HASH]?.takeIf { it.isNotBlank() },
            showCumulativeBalance = prefs[Keys.SHOW_CUMULATIVE] ?: false
        )
    }

    suspend fun getSnapshot(): SettingsState = settingsFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.duitkuDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setMonthlyBudget(budget: Long) {
        context.duitkuDataStore.edit { it[Keys.MONTHLY_BUDGET] = budget.coerceAtLeast(0L) }
    }

    suspend fun setBudgetAlert80Enabled(enabled: Boolean) {
        context.duitkuDataStore.edit { it[Keys.BUDGET_ALERT_80] = enabled }
    }

    suspend fun setPinHash(hash: String?) {
        context.duitkuDataStore.edit { prefs ->
            if (hash.isNullOrBlank()) prefs.remove(Keys.PIN_HASH) else prefs[Keys.PIN_HASH] = hash
        }
    }

    suspend fun setShowCumulativeBalance(showCumulative: Boolean) {
        context.duitkuDataStore.edit { it[Keys.SHOW_CUMULATIVE] = showCumulative }
    }

    suspend fun resetAllSettings() {
        context.duitkuDataStore.edit { it.clear() }
    }
}
