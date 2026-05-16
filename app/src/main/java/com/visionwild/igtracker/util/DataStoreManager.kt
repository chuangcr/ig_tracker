package com.visionwild.igtracker.util

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ig_tracker_prefs")

class DataStoreManager(private val context: Context) {

    companion object {
        private val KEY_UNLOCK_TIMESTAMP = longPreferencesKey("unlock_timestamp_ms")
        private val KEY_LAST_FETCHED_AT = longPreferencesKey("last_fetched_at_ms")
        private val KEY_USER_PK = stringPreferencesKey("ig_user_pk")
        private val KEY_USERNAME = stringPreferencesKey("ig_username")

        // sessionid 是 IG 帳號 bearer token，必須加密。其他欄位（pk/username）不敏感留 DataStore。
        private const val ENCRYPTED_PREFS_NAME = "ig_tracker_secure"
        private const val ENCRYPTED_KEY_SESSION_ID = "ig_session_id"

        const val AD_UNLOCK_DURATION_MS = 60 * 60 * 1000L // 1 hour
    }

    // Keystore-backed AES-256-GCM master key. EncryptedSharedPreferences 內部用它加密 entries.
    private val securePrefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            ENCRYPTED_PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    suspend fun saveUnlockTimestamp(timestampMs: Long = System.currentTimeMillis()) {
        context.dataStore.edit { it[KEY_UNLOCK_TIMESTAMP] = timestampMs }
    }

    suspend fun getUnlockTimestamp(): Long {
        return context.dataStore.data.map { it[KEY_UNLOCK_TIMESTAMP] ?: 0L }.first()
    }

    suspend fun isUnlockValid(): Boolean {
        val unlockTime = getUnlockTimestamp()
        val elapsed = System.currentTimeMillis() - unlockTime
        return elapsed < AD_UNLOCK_DURATION_MS
    }

    suspend fun saveLastFetchedAt(timestampMs: Long = System.currentTimeMillis()) {
        context.dataStore.edit { it[KEY_LAST_FETCHED_AT] = timestampMs }
    }

    /** Returns 0 if never fetched */
    suspend fun getLastFetchedAt(): Long {
        return context.dataStore.data.map { it[KEY_LAST_FETCHED_AT] ?: 0L }.first()
    }

    suspend fun saveSession(sessionId: String, userPk: String, username: String) {
        withContext(Dispatchers.IO) {
            securePrefs.edit().putString(ENCRYPTED_KEY_SESSION_ID, sessionId).apply()
        }
        context.dataStore.edit {
            it[KEY_USER_PK] = userPk
            it[KEY_USERNAME] = username
        }
    }

    suspend fun getSessionId(): String = withContext(Dispatchers.IO) {
        securePrefs.getString(ENCRYPTED_KEY_SESSION_ID, "") ?: ""
    }

    suspend fun getUserPk(): String {
        return context.dataStore.data.map { it[KEY_USER_PK] ?: "" }.first()
    }

    suspend fun getUsername(): String {
        return context.dataStore.data.map { it[KEY_USERNAME] ?: "" }.first()
    }

    suspend fun clearSession() {
        withContext(Dispatchers.IO) {
            securePrefs.edit().remove(ENCRYPTED_KEY_SESSION_ID).apply()
        }
        context.dataStore.edit {
            it.remove(KEY_USER_PK)
            it.remove(KEY_USERNAME)
        }
    }

    suspend fun isLoggedIn(): Boolean {
        return getSessionId().isNotEmpty()
    }
}
