package com.example.equipmentcatalog.data.dto

import com.google.gson.annotations.SerializedName

data class EquipmentModelDto(
    @SerializedName("id")
    val id: Int,

    @SerializedName("name")
    val name: String,

    @SerializedName("moduleTypeId")      // ← исправлено (было module_type_id)
    val moduleTypeId: Int?,

    @SerializedName("manufacturerId")    // ← исправлено (было manufacturer_id)
    val manufacturerId: Int?,

    @SerializedName("equipmentGroupId")  // ← исправлено (было equipment_group_id)
    val equipmentGroupId: Int?,

    @SerializedName("description")
    val description: String?,

    @SerializedName("websiteLink")       // ← исправлено (было website_link)
    val websiteLink: String?,

    @SerializedName("image")
    val image: String?,

    @SerializedName("connectionScheme")  // ← исправлено (было connection_scheme)
    val connectionScheme: String?,

    @SerializedName("createdAt")         // ← исправлено (было created_at)
    val createdAt: String?
)