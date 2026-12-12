package dev.ikna.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import java.io.IOException
import java.security.SecureRandom
import kotlinx.coroutines.flow.first

/** Local slot only. Not part of IknaSettings, settings backups or the sync profile. */
internal suspend fun DataStore<Preferences>.catalogueStartSeed(profile: String): Long? {
    val key = longPreferencesKey("catalogueV2StartSeed.$profile")
    return try {
        data.first()[key] ?: edit { prefs ->
            // Home and the widget can ask for the first plan concurrently.
            if (prefs[key] == null) prefs[key] = SecureRandom().nextLong()
        }[key]
    } catch (_: IOException) {
        // Keep the normal ranked start if the local preference cannot be persisted.
        null
    }
}
