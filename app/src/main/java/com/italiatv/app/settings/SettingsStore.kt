package com.italiatv.app.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import androidx.datastore.preferences.core.emptyPreferences

private val Context.dataStore by preferencesDataStore("impostazioni")

/** [updateHours] = 0 significa solo aggiornamento manuale. */
data class Settings(val startOnLast: Boolean = true, val updateHours: Int = 24, val lastChannel: String? = null)

class SettingsStore(private val context: Context) {
    val settings: Flow<Settings> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { Settings(it[START_ON_LAST] ?: true, it[UPDATE_HOURS] ?: 24, it[LAST_CHANNEL]) }

    suspend fun current() = settings.first()

    suspend fun setStartOnLast(value: Boolean) { context.dataStore.edit { it[START_ON_LAST] = value } }
    suspend fun setUpdateHours(value: Int) { context.dataStore.edit { it[UPDATE_HOURS] = value } }
    suspend fun setLastChannel(value: String) { context.dataStore.edit { it[LAST_CHANNEL] = value } }

    private companion object {
        val START_ON_LAST = booleanPreferencesKey("avvio_ultimo_canale")
        val UPDATE_HOURS = intPreferencesKey("ore_aggiornamento")
        val LAST_CHANNEL = stringPreferencesKey("ultimo_canale")
    }
}
