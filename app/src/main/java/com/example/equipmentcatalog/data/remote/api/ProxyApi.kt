package com.example.equipmentcatalog.data.remote.api

import com.example.equipmentcatalog.data.dto.*
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface ProxyApi {

    @POST("api/login")
    suspend fun login(@Body loginRequest: LoginRequestDto): Response<LoginResponseDto>

    @POST("api/refresh")
    suspend fun refreshToken(@Body refreshRequest: Map<String, String>): Response<RefreshTokenResponseDto>

    @POST("api/logout")
    suspend fun logout(@Body logoutRequest: Map<String, String>): Response<Map<String, String>>

    @GET("api/manufacturers")
    suspend fun getManufacturers(): Response<List<ManufacturerDto>>

    @GET("api/modules")
    suspend fun getModules(
        @Query("manufacturer") manufacturer: String? = null
    ): Response<List<ModuleDto>>

    @GET("api/modules/{id}")
    suspend fun getModuleById(@Path("id") id: Int): Response<ModuleDto>

    @GET("api/search")
    suspend fun searchModules(@Query("q") query: String): Response<List<ModuleDto>>

    @GET("api/locations")
    suspend fun getLocations(): Response<List<LocationDto>>

    @GET("api/equipment-models")
    suspend fun getAllEquipmentModels(): Response<List<EquipmentModelDto>>

    @GET("api/modules/{moduleId}/image")
    suspend fun getModuleImage(@Path("moduleId") moduleId: Int): Response<ResponseBody>

    @GET("health")
    suspend fun healthCheck(): Response<HealthResponse>

    @GET("api/modules/{moduleId}/verifications")
    suspend fun getVerifications(@Path("moduleId") moduleId: Int): Response<List<VerificationDto>>

    @GET("api/module-types")
    suspend fun getModuleTypes(): Response<List<ModuleTypeDto>>

    @GET("api/equipment-groups")
    suspend fun getEquipmentGroups(): Response<List<EquipmentGroupDto>>

    @GET("api/equipment-models/search")
    suspend fun searchEquipmentModelByName(
        @Query("name") name: String
    ): Response<EquipmentModelDto>

    @POST("api/equipment-models")
    suspend fun createEquipmentModel(
        @Body request: EquipmentModelCreateRequest
    ): Response<Map<String, Any>>

    @POST("api/modules")
    suspend fun createModule(
        @Body request: ModuleCreateRequest
    ): Response<Void>

    @GET("api/modules/{id}/moves")
    suspend fun getModuleMoves(
        @Path("id") id: Int
    ): Response<List<UserMoveDto>>

    @DELETE("api/modules/{id}")
    suspend fun deleteModule(
        @Path("id") id: Int
    ): Response<Void>

    @GET("/api/equipment-models/{modelId}/connection-scheme")
    suspend fun getConnectionScheme(@Path("modelId") modelId: Int): Response<ResponseBody>



    @POST("api/modules/{moduleId}/moves")
    suspend fun addMove(
        @Path("moduleId") moduleId: Int,
        @Body request: AddMoveRequest
    ): Response<Void>


}

data class LocationDto(
    val id: Int,
    val name: String,
    val address: String?
)

data class HealthResponse(
    val status: String,
    val message: String?,
    val timestamp: Long?
)