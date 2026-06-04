package com.example.equipmentcatalog.data.repository

import android.content.Context
import android.util.Log
import com.example.equipmentcatalog.data.local.dao.UserDao
import com.example.equipmentcatalog.data.remote.api.ProxyRetrofitClient
import com.example.equipmentcatalog.data.dto.LoginRequestDto
import com.example.equipmentcatalog.domain.model.User
import com.example.equipmentcatalog.domain.model.AuthResponse
import com.example.equipmentcatalog.utils.TokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

class AuthRepository(
    private val userDao: UserDao,
    private val context: Context
) {

    companion object {
        private const val PREFS_NAME = "auth_prefs"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USERNAME = "username"
        private const val KEY_ROLE = "user_role"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val TAG = "AuthRepository"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private lateinit var tokenManager: TokenManager

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser

    fun initTokenManager() {
        tokenManager = TokenManager(context)
        ProxyRetrofitClient.init(tokenManager)
    }



    suspend fun loginServer(username: String, password: String): AuthResponse? = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Attempting login with username: $username")

            val api = ProxyRetrofitClient.proxyApi
            val response = api.login(LoginRequestDto(username, password))

            if (response.isSuccessful && response.body() != null) {
                val loginResponse = response.body()!!

                Log.d(TAG, "Login successful!")
                Log.d(TAG, "Token: ${loginResponse.accessToken.take(20)}...")
                Log.d(TAG, "Role: ${loginResponse.role}")

                tokenManager.saveTokens(
                    loginResponse.accessToken,
                    loginResponse.refreshToken,
                    loginResponse.expiresIn.toInt(),
                    loginResponse.username
                )
                tokenManager.saveUserRoleSync(loginResponse.role)

                val user = User(
                    id = loginResponse.userId,
                    username = loginResponse.username,
                    passwordHash = "",
                    roleId = if (loginResponse.role == "admin") 1 else 2,
                    role = loginResponse.role
                )
                saveUserSession(user)
                _currentUser.value = user

                return@withContext AuthResponse(
                    accessToken = loginResponse.accessToken,
                    refreshToken = loginResponse.refreshToken,
                    tokenType = loginResponse.tokenType,
                    expiresIn = loginResponse.expiresIn,
                    userId = loginResponse.userId,
                    username = loginResponse.username,
                    role = loginResponse.role
                )
            } else {
                Log.e(TAG, "Login failed: ${response.code()}")
                return@withContext null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Login error: ${e.message}", e)
            return@withContext null
        }
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        try {
            val refreshToken = tokenManager.getRefreshToken()
            if (refreshToken != null) {
                val api = ProxyRetrofitClient.proxyApi
                api.logout(mapOf("refreshToken" to refreshToken))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Logout API error", e)
        }

        tokenManager.clearTokens()
        clearUserSession()
        _currentUser.value = null
    }

    fun isLoggedIn(): Boolean {
        if (!::tokenManager.isInitialized) {
            initTokenManager()
        }
        val hasToken = tokenManager.getAccessToken() != null
        val hasUser = prefs.getBoolean(KEY_IS_LOGGED_IN, false)
        val tokenValid = !tokenManager.isTokenExpired()

        return hasToken && hasUser && tokenValid
    }

    fun getAccessToken(): String? {
        if (!::tokenManager.isInitialized) {
            initTokenManager()
        }
        return tokenManager.getAccessToken()
    }

    /**
     * Загрузка пользователя из сохранённой сессии
     */
    fun loadUserFromSession(): User? {
        val userId = prefs.getInt(KEY_USER_ID, -1)
        val username = prefs.getString(KEY_USERNAME, null)
        val role = prefs.getString(KEY_ROLE, "user")

        if (userId != -1 && username != null) {
            val user = User(
                id = userId,
                username = username,
                passwordHash = "",
                roleId = if (role == "admin") 1 else 2,
                role = role
            )
            _currentUser.value = user
            return user
        }
        return null
    }

    fun getRefreshToken(): String? {
        if (!::tokenManager.isInitialized) {
            initTokenManager()
        }
        return tokenManager.getRefreshToken()
    }

    private fun saveUserSession(user: User) {
        prefs.edit().apply {
            putInt(KEY_USER_ID, user.id)
            putString(KEY_USERNAME, user.username)
            putString(KEY_ROLE, user.role ?: "user")
            putBoolean(KEY_IS_LOGGED_IN, true)
            apply()
        }
        tokenManager.saveUserRoleSync(user.role ?: "user")  // ✅ ДОБАВИТЬ
        Log.d(TAG, "User session saved: ${user.username}")
    }

    private fun clearUserSession() {
        prefs.edit().apply {
            remove(KEY_USER_ID)
            remove(KEY_USERNAME)
            remove(KEY_ROLE)
            putBoolean(KEY_IS_LOGGED_IN, false)
            apply()
        }
        Log.d(TAG, "User session cleared")
    }

    fun getCurrentUser(): User? = _currentUser.value

    fun getUserRole(): String = prefs.getString(KEY_ROLE, "user") ?: "user"
}