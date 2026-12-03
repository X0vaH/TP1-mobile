package com.example.tp1.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "settings")

object Keys {
    val LOCK_ENABLED = booleanPreferencesKey("lock_enabled")
}

class SettingsRepository(private val context: Context) {

    // Lecture : un Flow qui se met à jour automatiquement
    val lockEnabled: Flow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[Keys.LOCK_ENABLED] ?: false }

    // Écriture : fonction suspend
    suspend fun setLockEnabled(value: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LOCK_ENABLED] = value
        }
    }
}