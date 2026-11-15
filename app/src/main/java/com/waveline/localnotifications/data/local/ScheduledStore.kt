package com.waveline.localnotifications.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.scheduledDataStore by preferencesDataStore(name = "scheduled_notifications")

/**
 * Remembers which notification ids currently have a pending alarm, so that
 * "Cancel All" and the per-item scheduled state survive process death.
 *
 * Backed by Preferences DataStore: [scheduledIds] is a native [Flow] that emits
 * whenever the set changes (schedule, cancel, or a fired alarm clearing itself).
 */
@Singleton
class ScheduledStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {

    private val dataStore get() = context.scheduledDataStore

    val scheduledIds: Flow<Set<Int>> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs -> prefs[KEY_IDS].orEmpty().mapNotNull { it.toIntOrNull() }.toSet() }

    suspend fun add(id: Int) {
        dataStore.edit { prefs -> prefs[KEY_IDS] = prefs[KEY_IDS].orEmpty() + id.toString() }
    }

    suspend fun remove(id: Int) {
        dataStore.edit { prefs -> prefs[KEY_IDS] = prefs[KEY_IDS].orEmpty() - id.toString() }
    }

    suspend fun clear() {
        dataStore.edit { prefs -> prefs.remove(KEY_IDS) }
    }

    private companion object {
        val KEY_IDS = stringSetPreferencesKey("scheduled_ids")
    }
}
