package com.example.equipmentcatalog.domain.model

data class User(
    val id: Int,
    val username: String,
    val passwordHash: String,
    val roleId: Int,
    val role: String? = null
)

data class LoginRequest(
    val username: String,
    val password: String
)

