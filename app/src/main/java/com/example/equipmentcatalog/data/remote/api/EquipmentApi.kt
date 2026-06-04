package com.example.equipmentcatalog.data.remote.api

import com.example.equipmentcatalog.data.dto.*
import retrofit2.Response
import retrofit2.http.*

interface EquipmentApi {

    //
    @GET("login/")
    suspend fun getCsrfToken(): Response<Unit>

    @FormUrlEncoded
    @POST("login/")
    suspend fun loginWithForm(
        @Field("username") username: String,
        @Field("password") password: String
    ): Response<Unit>

    @POST("logout/")
    suspend fun logout(@Header("Authorization") token: String): Response<Unit>

    //
    @GET("api/manufacturers/")
    suspend fun getManufacturers(): Response<List<ManufacturerDto>>

    //
    @GET("list_module/")
    suspend fun getModules(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
        @Query("search") search: String? = null
    ): Response<List<ModuleDto>>

    @GET("detail_module/{id}/")
    suspend fun getModule(@Path("id") id: Int): Response<ModuleDto>

    @POST("add_module/")
    suspend fun createModule(@Body module: ModuleDto): Response<ModuleDto>

    @POST("api/module_change_comment/")
    suspend fun updateModule(
        @Query("module_id") id: Int,
        @Body comment: Map<String, String>
    ): Response<ModuleDto>

    @POST("api/module_change_storage/")
    suspend fun deleteModule(@Query("module_id") id: Int): Response<Unit>

    @GET("filter/")
    suspend fun searchModules(@Query("q") query: String): Response<List<ModuleDto>>

    @POST("api/module_add_verification/")
    suspend fun addVerification(@Body verification: VerificationDto): Response<VerificationDto>

    @GET("list_group/")
    suspend fun getGroups(): Response<List<EquipmentGroupDto>>
}