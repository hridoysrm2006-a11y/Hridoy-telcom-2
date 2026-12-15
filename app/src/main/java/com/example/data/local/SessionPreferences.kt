package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

enum class SessionRole {
    ADMIN,
    CUSTOMER
}

data class ActiveSession(
    val userId: String,
    val role: SessionRole
)

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "hridoy_telecom_session"
)

class SessionPreferences(private val context: Context) {
    private object Keys {
        val USER_ID = stringPreferencesKey("logged_in_customer_id")
        val USER_ROLE = stringPreferencesKey("logged_in_user_role")
        val SESSION_EXPIRES_AT = longPreferencesKey("session_expires_at_millis")
        val LANGUAGE_CODE = stringPreferencesKey("app_language_code")
        val DEVICE_ID = stringPreferencesKey("device_id")
        val FAILED_ATTEMPTS = intPreferencesKey("failed_login_attempts")
        val LOCKOUT_UNTIL = longPreferencesKey("lockout_until_millis")
        val CLOUD_TOKEN = stringPreferencesKey("cloud_session_token")
        val LAST_CLOUD_SYNC = longPreferencesKey("last_cloud_sync_millis")
    }

    companion object {
        private const val SESSION_TTL_MILLIS = 30L * 24L * 60L * 60L * 1000L
    }

    val activeSession: Flow<ActiveSession?> = context.sessionDataStore.data.map { prefs ->
        val id = prefs[Keys.USER_ID]
        val expiresAt = prefs[Keys.SESSION_EXPIRES_AT] ?: 0L
        if (id != null && System.currentTimeMillis() < expiresAt) {
            val roleName = prefs[Keys.USER_ROLE] ?: SessionRole.CUSTOMER.name
            val role = SessionRole.entries.firstOrNull { it.name == roleName } ?: SessionRole.CUSTOMER
            ActiveSession(userId = id, role = role)
        } else {
            null
        }
    }

    val currentLanguage: Flow<AppLanguage> = context.sessionDataStore.data.map { prefs ->
        val code = prefs[Keys.LANGUAGE_CODE] ?: AppLanguage.ENGLISH.code
        AppLanguage.entries.firstOrNull { it.code == code } ?: AppLanguage.ENGLISH
    }

    suspend fun saveSession(userId: String, role: SessionRole, cloudToken: String? = null) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.USER_ID] = userId
            prefs[Keys.USER_ROLE] = role.name
            prefs[Keys.SESSION_EXPIRES_AT] = System.currentTimeMillis() + SESSION_TTL_MILLIS
            if (prefs[Keys.DEVICE_ID] == null) {
                prefs[Keys.DEVICE_ID] = UUID.randomUUID().toString()
            }
            if (!cloudToken.isNullOrBlank()) {
                prefs[Keys.CLOUD_TOKEN] = cloudToken
            }
            prefs[Keys.FAILED_ATTEMPTS] = 0
            prefs[Keys.LOCKOUT_UNTIL] = 0L
        }
    }

    suspend fun setCloudToken(cloudToken: String?) {
        context.sessionDataStore.edit { prefs ->
            if (cloudToken.isNullOrBlank()) prefs.remove(Keys.CLOUD_TOKEN)
            else prefs[Keys.CLOUD_TOKEN] = cloudToken
        }
    }

    suspend fun getCloudToken(): String? =
        context.sessionDataStore.data.first()[Keys.CLOUD_TOKEN]

    suspend fun getOrCreateDeviceId(): String {
        val current = context.sessionDataStore.data.first()[Keys.DEVICE_ID]
        if (!current.isNullOrBlank()) return current
        val created = UUID.randomUUID().toString()
        context.sessionDataStore.edit { prefs -> prefs[Keys.DEVICE_ID] = created }
        return created
    }

    suspend fun saveLastCloudSync(millis: Long) {
        context.sessionDataStore.edit { prefs -> prefs[Keys.LAST_CLOUD_SYNC] = millis }
    }

    suspend fun getLastCloudSync(): Long? =
        context.sessionDataStore.data.first()[Keys.LAST_CLOUD_SYNC]

    suspend fun clearSession() {
        context.sessionDataStore.edit { prefs ->
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.USER_ROLE)
            prefs.remove(Keys.SESSION_EXPIRES_AT)
            prefs.remove(Keys.CLOUD_TOKEN)
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = language.code
        }
    }

    suspend fun getRemainingLockoutSeconds(): Int {
        val prefs = context.sessionDataStore.data.first()
        val lockoutUntil = prefs[Keys.LOCKOUT_UNTIL] ?: 0L
        val diff = lockoutUntil - System.currentTimeMillis()
        return if (diff > 0L) ((diff + 999L) / 1000L).toInt() else 0
    }

    suspend fun recordFailedAttempt(): Int {
        var remainingSeconds = 0
        context.sessionDataStore.edit { prefs ->
            val current = (prefs[Keys.FAILED_ATTEMPTS] ?: 0) + 1
            prefs[Keys.FAILED_ATTEMPTS] = current
            if (current >= 5) {
                val lockoutMillis = 60_000L
                prefs[Keys.LOCKOUT_UNTIL] = System.currentTimeMillis() + lockoutMillis
                prefs[Keys.FAILED_ATTEMPTS] = 0
                remainingSeconds = 60
            }
        }
        return remainingSeconds
    }

    suspend fun resetFailedAttempts() {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.FAILED_ATTEMPTS] = 0
            prefs[Keys.LOCKOUT_UNTIL] = 0L
        }
    }
}
