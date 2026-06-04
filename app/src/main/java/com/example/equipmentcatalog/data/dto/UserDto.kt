package com.example.equipmentcatalog.data.dto

import com.google.gson.annotations.SerializedName

data class UserDto(
    @SerializedName("id")
    val id: Int,

    @SerializedName("username")
    val username: String,

    @SerializedName("role_id")
    val roleId: Int?,

    @SerializedName("created_at")
    val createdAt: Long?
)