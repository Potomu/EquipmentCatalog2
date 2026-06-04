// EquipmentModelCreateRequest.kt
package com.example.equipmentcatalog.data.dto

import com.google.gson.annotations.SerializedName

data class EquipmentModelCreateRequest(
    @SerializedName("name")
    val name: String,

    @SerializedName("manufacturerId")
    val manufacturerId: Int?,

    @SerializedName("moduleTypeId")
    val moduleTypeId: Int?,

    @SerializedName("equipmentGroupId")
    val equipmentGroupId: Int?,

    @SerializedName("description")
    val description: String?,

    @SerializedName("websiteLink")
    val websiteLink: String?
)