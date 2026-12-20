package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class AppLanguage(val code: String, val label: String) {
    AZ("AZ", "Azərbaycan"),
    EN("EN", "English"),
    RU("RU", "Русский");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: AZ
    }
}

enum class ThemeMode(val code: String) {
    DARK("DARK"),
    LIGHT("LIGHT"),
    SYSTEM("SYSTEM");

    companion object {
        fun fromCode(raw: String?): ThemeMode =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: DARK
    }
}

private val Context.rxDataStore: DataStore<Preferences> by preferencesDataStore(name = "rx_auto_prefs")

class AppPreferences(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("language_code")
    private val keyTheme = stringPreferencesKey("theme_mode")

    val languageFlow: Flow<AppLanguage> = context.rxDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[keyLanguage])
    }

    val themeModeFlow: Flow<ThemeMode> = context.rxDataStore.data.map { prefs ->
        ThemeMode.fromCode(prefs[keyTheme])
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.rxDataStore.edit { prefs -> prefs[keyLanguage] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.rxDataStore.edit { prefs -> prefs[keyTheme] = mode.code }
    }
}
