package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.eduservePrefs: DataStore<Preferences> by preferencesDataStore(name = "eduserve_prefs")

class PreferencesRepository(private val context: Context) {
    private val keyLang = stringPreferencesKey("language_code")
    private val keyDarkMode = booleanPreferencesKey("dark_mode")

    val languageFlow: Flow<AppLanguage> = context.eduservePrefs.data.map { prefs ->
        AppLanguage.fromCode(prefs[keyLang])
    }

    val darkModeFlow: Flow<Boolean?> = context.eduservePrefs.data.map { prefs ->
        prefs[keyDarkMode]
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.eduservePrefs.edit { it[keyLang] = language.code }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.eduservePrefs.edit { it[keyDarkMode] = enabled }
    }
}
