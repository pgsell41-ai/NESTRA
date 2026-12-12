package com.example.nestra.data.repository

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

private val Context.nestraDataStore: DataStore<Preferences> by preferencesDataStore(name = "nestra_preferences")

enum class ThemeMode(val label: String) {
    DARK("Dark Navy (Default)"),
    LIGHT("Light"),
    SYSTEM("Follow System")
}

enum class AppLanguage(val label: String) {
    ENGLISH("English"),
    HINGLISH("English + Hinglish Search")
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val language: AppLanguage = AppLanguage.HINGLISH,
    val notificationsEnabled: Boolean = true,
    val appLockEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val biometricEnabled: Boolean = false
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
    }

    val preferences: Flow<UserPreferences> = context.nestraDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { name ->
            ThemeMode.entries.firstOrNull { it.name == name }
        } ?: ThemeMode.DARK

        val lang = prefs[Keys.LANGUAGE]?.let { name ->
            AppLanguage.entries.firstOrNull { it.name == name }
        } ?: AppLanguage.HINGLISH

        UserPreferences(
            themeMode = theme,
            language = lang,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            pinSalt = prefs[Keys.PIN_SALT] ?: "",
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferences.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.nestraDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.nestraDataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.nestraDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setAppLock(enabled: Boolean, pinHash: String, pinSalt: String, biometric: Boolean) {
        context.nestraDataStore.edit {
            it[Keys.APP_LOCK_ENABLED] = enabled
            it[Keys.PIN_HASH] = pinHash
            it[Keys.PIN_SALT] = pinSalt
            it[Keys.BIOMETRIC_ENABLED] = biometric
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.nestraDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun resetAllPreferences() {
        context.nestraDataStore.edit { it.clear() }
    }
}
