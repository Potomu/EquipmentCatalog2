package com.example.equipmentcatalog.data.remote.api

import android.util.Log
import com.example.equipmentcatalog.utils.TokenManager
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Interceptor
import okhttp3.Response
import java.util.concurrent.TimeUnit

class AuthInterceptor(
    private val tokenManager: TokenManager,
    private val proxyApi: ProxyApi
) : Interceptor {

    companion object {
        private const val TAG = "AuthInterceptor"
        private const val REFRESH_TIMEOUT_SECONDS = 10L
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        var request = chain.request()

        val accessToken = tokenManager.getAccessToken()

        Log.d(TAG, "Token exists: ${accessToken != null}")
        Log.d(TAG, "Token: ${accessToken?.take(30)}...")

        if (!accessToken.isNullOrEmpty()) {
            request = request.newBuilder()
                .header("Authorization", "Bearer $accessToken")
                .build()
            Log.d(TAG, "Header added: Authorization: Bearer ${accessToken.take(20)}...")
        } else {
            Log.w(TAG, "No token available")
        }

        val response = chain.proceed(request)

        Log.d(TAG, "Response code: ${response.code}")

        if (response.code == 401 && !tokenManager.getRefreshToken().isNullOrEmpty()) {
            response.close()
            return refreshTokenAndRetry(chain)
        }

        return response
    }

    private fun refreshTokenAndRetry(chain: Interceptor.Chain): Response {
        return try {
            val refreshToken = tokenManager.getRefreshToken()
            if (refreshToken.isNullOrEmpty()) {
                Log.e(TAG, "No refresh token")
                return chain.proceed(chain.request())
            }

            Log.d(TAG, "Refreshing token...")

            val result = runBlocking {
                withTimeoutOrNull(TimeUnit.SECONDS.toMillis(REFRESH_TIMEOUT_SECONDS)) {
                    proxyApi.refreshToken(mapOf("refreshToken" to refreshToken))
                }
            }

            if (result != null && result.isSuccessful && result.body() != null) {
                val body = result.body()!!
                Log.d(TAG, "Token refreshed")

                val username = tokenManager.getUsername() ?: ""

                runBlocking {
                    tokenManager.saveTokens(
                        body.accessToken,
                        body.refreshToken,
                        body.expiresIn,
                        username
                    )
                }

                val newRequest = chain.request().newBuilder()
                    .header("Authorization", "Bearer ${body.accessToken}")
                    .build()

                return chain.proceed(newRequest)
            } else {
                Log.e(TAG, "Refresh failed: ${result?.code()}")
                runBlocking { tokenManager.clearTokens() }
                chain.proceed(chain.request())
            }
        } catch (e: Exception) {
            Log.e(TAG, "Refresh error: ${e.message}")
            runBlocking { tokenManager.clearTokens() }
            chain.proceed(chain.request())
        }
    }
}