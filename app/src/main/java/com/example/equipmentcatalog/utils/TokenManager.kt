package com.example.equipmentcatalog.utils

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TokenManager(private val context: Context) {

    companion object {
        private const val PREFS_NAME = "secure_tokens"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_TOKEN_EXPIRY = "token_expiry"
        private const val KEY_USER_ROLE = "user_role"
        private const val KEY_USERNAME = "username"
    }

    private val sharedPreferences by lazy {
        val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)

        EncryptedSharedPreferences.create(
            PREFS_NAME,
            masterKeyAlias,
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    // ============= РОЛЬ =============

    suspend fun saveUserRole(role: String) = withContext(Dispatchers.IO) {
        sharedPreferences.edit().putString(KEY_USER_ROLE, role).apply()
    }

    fun saveUserRoleSync(role: String) {
        sharedPreferences.edit().putString(KEY_USER_ROLE, role).apply()
    }

    fun getUserRole(): String? = sharedPreferences.getString(KEY_USER_ROLE, null)

    // ============= USERNAME =============

    suspend fun saveUsername(username: String) = withContext(Dispatchers.IO) {
        sharedPreferences.edit().putString(KEY_USERNAME, username).apply()
    }

    fun saveUsernameSync(username: String) {
        sharedPreferences.edit().putString(KEY_USERNAME, username).apply()
    }

    fun getUsername(): String? = sharedPreferences.getString(KEY_USERNAME, null)

    // ============= ТОКЕНЫ =============

    suspend fun saveTokens(accessToken: String, refreshToken: String, expiresIn: Int, username: String) = withContext(Dispatchers.IO) {
        sharedPreferences.edit().apply {
            putString(KEY_ACCESS_TOKEN, accessToken)
            putString(KEY_REFRESH_TOKEN, refreshToken)
            putLong(KEY_TOKEN_EXPIRY, System.currentTimeMillis() + (expiresIn * 1000L))
            putString(KEY_USERNAME, username)
            apply()
        }
    }

    suspend fun clearTokens() = withContext(Dispatchers.IO) {
        sharedPreferences.edit().clear().apply()
    }

    suspend fun updateAccessToken(accessToken: String, expiresIn: Int) = withContext(Dispatchers.IO) {
        sharedPreferences.edit().apply {
            putString(KEY_ACCESS_TOKEN, accessToken)
            putLong(KEY_TOKEN_EXPIRY, System.currentTimeMillis() + (expiresIn * 1000L))
            apply()
        }
    }

    // ============= СИНХРОННЫЕ МЕТОДЫ =============

    fun saveTokensSync(accessToken: String, refreshToken: String, expiresIn: Int, username: String) {
        sharedPreferences.edit().apply {
            putString(KEY_ACCESS_TOKEN, accessToken)
            putString(KEY_REFRESH_TOKEN, refreshToken)
            putLong(KEY_TOKEN_EXPIRY, System.currentTimeMillis() + (expiresIn * 1000L))
            putString(KEY_USERNAME, username)
            apply()
        }
    }

    fun clearTokensSync() {
        sharedPreferences.edit().clear().apply()
    }

    fun updateAccessTokenSync(accessToken: String, expiresIn: Int) {
        sharedPreferences.edit().apply {
            putString(KEY_ACCESS_TOKEN, accessToken)
            putLong(KEY_TOKEN_EXPIRY, System.currentTimeMillis() + (expiresIn * 1000L))
            apply()
        }
    }

    // ============= GETTERS =============

    fun getAccessToken(): String? = sharedPreferences.getString(KEY_ACCESS_TOKEN, null)

    fun getRefreshToken(): String? = sharedPreferences.getString(KEY_REFRESH_TOKEN, null)

    fun hasTokens(): Boolean {
        return !getAccessToken().isNullOrEmpty() && !getRefreshToken().isNullOrEmpty()
    }

    fun isTokenExpired(): Boolean {
        val expiry = sharedPreferences.getLong(KEY_TOKEN_EXPIRY, 0)
        if (expiry == 0L) return true
        return System.currentTimeMillis() >= expiry
    }

    fun getTokenExpiryTime(): Long = sharedPreferences.getLong(KEY_TOKEN_EXPIRY, 0)

    fun getTimeUntilExpiry(): Long {
        val expiry = getTokenExpiryTime()
        if (expiry == 0L) return 0
        val remaining = expiry - System.currentTimeMillis()
        return if (remaining > 0) remaining else 0
    }

    fun shouldRefreshToken(): Boolean {
        val timeUntilExpiry = getTimeUntilExpiry()
        return timeUntilExpiry > 0 && timeUntilExpiry < 5 * 60 * 1000
    }
}