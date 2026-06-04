package com.example.equipmentcatalog.data.dto

import com.google.gson.annotations.SerializedName

data class EquipmentGroupDto(
    @SerializedName("id")
    val id: Int,

    @SerializedName("name")
    val name: String
)