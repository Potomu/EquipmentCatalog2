package com.example.equipmentcatalog.data.dto

import com.google.gson.annotations.SerializedName

data class RefreshTokenResponseDto(
    @SerializedName("accessToken")
    val accessToken: String,

    @SerializedName("refreshToken")
    val refreshToken: String,

    @SerializedName("tokenType")
    val tokenType: String,

    @SerializedName("expiresIn")
    val expiresIn: Int
)