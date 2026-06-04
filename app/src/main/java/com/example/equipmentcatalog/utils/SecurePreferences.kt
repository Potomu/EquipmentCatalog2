package com.example.equipmentcatalog.utils

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import java.security.GeneralSecurityException

class SecurePreferences(context: Context) {

    companion object {
        private const val PREFS_NAME = "secure_prefs"
        private const val KEY_DB_URL = "db_url"
        private const val KEY_DB_USER = "db_user"
        private const val KEY_DB_PASSWORD = "db_password"
    }

    private val sharedPreferences: SharedPreferences

    init {
        sharedPreferences = try {
            val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)

            EncryptedSharedPreferences.create(
                PREFS_NAME,
                masterKeyAlias,
                context,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: GeneralSecurityException) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    fun saveDatabaseCredentials(url: String, user: String, password: String) {
        sharedPreferences.edit().apply {
            putString(KEY_DB_URL, url)
            putString(KEY_DB_USER, user)
            putString(KEY_DB_PASSWORD, password)
            apply()
        }
    }

    fun getDbUrl(): String? = sharedPreferences.getString(KEY_DB_URL, null)
    fun getDbUser(): String? = sharedPreferences.getString(KEY_DB_USER, null)
    fun getDbPassword(): String? = sharedPreferences.getString(KEY_DB_PASSWORD, null)

    fun clearCredentials() {
        sharedPreferences.edit().clear().apply()
    }
}