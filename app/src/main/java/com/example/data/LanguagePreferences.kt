package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "fitriq_prefs")

class LanguagePreferences(private val context: Context) {
    private val arabicKey = booleanPreferencesKey("is_arabic")

    val isArabicFlow: Flow<Boolean> = context.applicationContext.dataStore.data
        .map { prefs -> prefs[arabicKey] ?: false }

    suspend fun setArabic(enabled: Boolean) {
        context.applicationContext.dataStore.edit { prefs ->
            prefs[arabicKey] = enabled
        }
    }
}
