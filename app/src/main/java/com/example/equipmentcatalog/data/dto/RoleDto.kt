package com.example.equipmentcatalog.data.dto

import com.google.gson.annotations.SerializedName

data class RoleDto(
    @SerializedName("id")
    val id: Int,

    @SerializedName("role_name")
    val roleName: String
)