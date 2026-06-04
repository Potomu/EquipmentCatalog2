package com.example.equipmentcatalog.domain.model

data class AuthResponse(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String = "Bearer",
    val expiresIn: Long,
    val userId: Int,
    val username: String,
    val role: String
)