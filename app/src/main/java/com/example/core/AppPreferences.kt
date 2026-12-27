package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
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

data class PendingRegistration(
    val fullName: String,
    val phone: String,
    val termsAccepted: Boolean
)

private val Context.rxDataStore: DataStore<Preferences> by preferencesDataStore(name = "rx_auto_prefs")

class AppPreferences(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("language_code")
    private val keyTheme = stringPreferencesKey("theme_mode")
    private val keyPendingName = stringPreferencesKey("pending_reg_name")
    private val keyPendingPhone = stringPreferencesKey("pending_reg_phone")
    private val keyPendingTerms = booleanPreferencesKey("pending_reg_terms")
    private val keyOnboardingCompleted = booleanPreferencesKey("onboarding_completed")

    val languageFlow: Flow<AppLanguage> = context.rxDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[keyLanguage])
    }

    val themeModeFlow: Flow<ThemeMode> = context.rxDataStore.data.map { prefs ->
        ThemeMode.fromCode(prefs[keyTheme])
    }

    val onboardingCompletedFlow: Flow<Boolean> = context.rxDataStore.data.map { prefs ->
        prefs[keyOnboardingCompleted] ?: false
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.rxDataStore.edit { prefs -> prefs[keyLanguage] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.rxDataStore.edit { prefs -> prefs[keyTheme] = mode.code }
    }

    suspend fun setOnboardingCompleted() {
        context.rxDataStore.edit { prefs -> prefs[keyOnboardingCompleted] = true }
    }

    suspend fun resetOnboarding() {
        context.rxDataStore.edit { prefs -> prefs[keyOnboardingCompleted] = false }
    }

    suspend fun savePendingRegistration(fullName: String, phone: String, termsAccepted: Boolean) {
        context.rxDataStore.edit { prefs ->
            prefs[keyPendingName] = fullName.trim().take(120)
            prefs[keyPendingPhone] = phone.trim().take(40)
            prefs[keyPendingTerms] = termsAccepted
        }
    }

    suspend fun consumePendingRegistration(): PendingRegistration? {
        val prefs = context.rxDataStore.data.first()
        val name = prefs[keyPendingName].orEmpty()
        val phone = prefs[keyPendingPhone].orEmpty()
        val terms = prefs[keyPendingTerms] ?: false
        if (name.isBlank() && phone.isBlank() && !terms) return null
        context.rxDataStore.edit {
            it.remove(keyPendingName)
            it.remove(keyPendingPhone)
            it.remove(keyPendingTerms)
        }
        return PendingRegistration(fullName = name, phone = phone, termsAccepted = terms)
    }
}

