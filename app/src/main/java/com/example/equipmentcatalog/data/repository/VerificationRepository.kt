package com.example.equipmentcatalog.data.repository

import android.content.Context
import android.util.Log
import com.example.equipmentcatalog.data.local.dao.VerificationDao
import com.example.equipmentcatalog.data.local.entities.VerificationEntity
import com.example.equipmentcatalog.domain.model.Verification
import com.example.equipmentcatalog.data.remote.api.ProxyRetrofitClient
import com.example.equipmentcatalog.utils.TokenManager
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class VerificationRepository(
    private val verificationDao: VerificationDao,
    private val context: Context
) {

    private val TAG = "VerificationRepository"

    private val tokenManager: TokenManager by lazy {
        TokenManager(context)
    }

    /**
     * Получение поверок по ID модуля
     */
    suspend fun getVerificationsByModuleId(moduleId: Int): List<Verification> = withContext(Dispatchers.IO) {
        try {
            Log.d("VerificationsRepo", "=== getVerificationsByModuleId($moduleId) ===")

            val accessToken = tokenManager.getAccessToken()
            Log.d("VerificationsRepo", "Access token: ${if (accessToken != null) "exists (${accessToken.take(30)}...)" else "NULL"}")

            val localVerifications = verificationDao.getVerificationsByModuleId(moduleId).first()
            Log.d("VerificationsRepo", "Local verifications: ${localVerifications.size}")

            if (localVerifications.isNotEmpty()) {
                Log.d("VerificationsRepo", "Returning ${localVerifications.size} verifications from LOCAL DB")
                return@withContext localVerifications.map { entity ->
                    Verification(
                        id = entity.id,
                        moduleId = entity.moduleId,
                        verificationDate = entity.verificationDate ?: "",
                        verificationLink = entity.verificationLink,
                        verificationResult = entity.verificationResult,
                        createdAt = entity.createdAt,
                        verificationOrganization = entity.verificationOrganization,
                        verificationEndDate = entity.verificationEndDate,
                        equipmentName = entity.equipmentName
                    )
                }
            }

            Log.d("VerificationsRepo", "Loading from server...")

            Log.d("VerificationsRepo", "Request URL: http://37.194.221.169:8081/api/modules/$moduleId/verifications")

            val response = ProxyRetrofitClient.proxyApi.getVerifications(moduleId)

            Log.d("VerificationsRepo", "Response code: ${response.code()}")

            if (response.isSuccessful && response.body() != null) {
                val dtos = response.body()!!
                Log.d("VerificationsRepo", "Server returned ${dtos.size} verifications")

                val verifications = dtos.map { dto ->
                    Verification(
                        id = dto.id,
                        moduleId = dto.moduleId,
                        verificationDate = dto.verificationDate ?: "",
                        verificationLink = dto.verificationLink,
                        verificationResult = dto.verificationResult,
                        createdAt = dto.createdAt,
                        verificationOrganization = dto.verificationOrganization,
                        verificationEndDate = dto.verificationEndDate,
                        equipmentName = dto.equipmentName
                    )
                }

                if (verifications.isNotEmpty()) {
                    saveVerificationsToDatabase(verifications)
                }

                return@withContext verifications
            } else {
                Log.e("VerificationsRepo", "Failed: ${response.code()}")
                if (response.code() == 401) {
                    Log.e("VerificationsRepo", "UNAUTHORIZED! Token may be invalid or expired")
                    Log.e("VerificationsRepo", "Token: ${accessToken?.take(50)}...")
                }
                return@withContext emptyList()
            }
        } catch (e: Exception) {
            Log.e("VerificationsRepo", "Error: ${e.message}", e)
            return@withContext emptyList()
        }
    }

    /**
     * Сохранение поверок в локальную БД
     */
    private suspend fun saveVerificationsToDatabase(verifications: List<Verification>) = withContext(Dispatchers.IO) {
        try {
            val entities = verifications.map { v ->
                VerificationEntity(
                    id = v.id,
                    moduleId = v.moduleId,
                    verificationDate = v.verificationDate,
                    verificationLink = v.verificationLink,
                    verificationResult = v.verificationResult,
                    createdAt = v.createdAt,
                    verificationOrganization = v.verificationOrganization,
                    verificationEndDate = v.verificationEndDate,
                    equipmentName = v.equipmentName
                )
            }
            verificationDao.insertAll(entities)
            Log.d(TAG, "Saved ${entities.size} verifications to database")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving verifications", e)
        }
    }

    /**
     * Загрузка поверок из JSON файла
     */
    suspend fun loadVerificationsFromAssets(): List<Verification> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Loading verifications from JSON...")
            val jsonString = context.assets.open("verifications.json")
                .bufferedReader()
                .use { it.readText() }

            val listType = object : TypeToken<List<JsonVerificationDto>>() {}.type
            val jsonVerifications = Gson().fromJson<List<JsonVerificationDto>>(jsonString, listType)

            return@withContext jsonVerifications.map { dto ->
                Verification(
                    id = dto.id,
                    moduleId = dto.moduleId,
                    verificationDate = dto.verificationDate ?: "",
                    verificationLink = dto.verificationLink ?: "",
                    verificationResult = dto.verificationResult,
                    createdAt = dto.createdAt,
                    verificationOrganization = dto.verificationOrganization,
                    verificationEndDate = dto.verificationEndDate,
                    equipmentName = dto.equipmentName
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading verifications from assets", e)
            return@withContext emptyList()
        }
    }

    /**
     * Загрузка поверок с сервера (без сохранения в кэш)
     */
    suspend fun loadVerificationsFromServer(moduleId: Int): List<Verification> = withContext(Dispatchers.IO) {
        try {
            val response = ProxyRetrofitClient.proxyApi.getVerifications(moduleId)
            if (response.isSuccessful && response.body() != null) {
                return@withContext response.body()!!.map { dto ->
                    Verification(
                        id = dto.id,
                        moduleId = dto.moduleId,
                        verificationDate = dto.verificationDate ?: "",
                        verificationLink = dto.verificationLink,
                        verificationResult = dto.verificationResult,
                        createdAt = dto.createdAt,
                        verificationOrganization = dto.verificationOrganization,
                        verificationEndDate = dto.verificationEndDate,
                        equipmentName = dto.equipmentName
                    )
                }
            }
            emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "Error loading verifications from server", e)
            emptyList()
        }
    }

    /**
     * Инициализация базы данных из JSON
     */
    suspend fun initializeFromJson(): Boolean {
        return try {
            val verifications = loadVerificationsFromAssets()
            if (verifications.isEmpty()) return false

            verificationDao.deleteAll()
            val entities = verifications.map { verification ->
                VerificationEntity(
                    id = verification.id,
                    moduleId = verification.moduleId,
                    verificationDate = verification.verificationDate,
                    verificationLink = verification.verificationLink,
                    verificationResult = verification.verificationResult,
                    createdAt = verification.createdAt,
                    verificationOrganization = verification.verificationOrganization,
                    verificationEndDate = verification.verificationEndDate,
                    equipmentName = verification.equipmentName
                )
            }
            verificationDao.insertAll(entities)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing verifications from JSON", e)
            false
        }
    }

    // DTO для JSON
    private data class JsonVerificationDto(
        @SerializedName("id") val id: Int,
        @SerializedName("module_id") val moduleId: Int,
        @SerializedName("verification_date") val verificationDate: String?,
        @SerializedName("verification_link") val verificationLink: String?,
        @SerializedName("verification_result") val verificationResult: String?,
        @SerializedName("created_at") val createdAt: String?,
        @SerializedName("verification_organization") val verificationOrganization: String?,
        @SerializedName("verification_end_date") val verificationEndDate: String?,
        @SerializedName("equipment_name") val equipmentName: String?
    )
}