package com.example.equipmentcatalog.data.dto

import com.google.gson.annotations.SerializedName

data class ModuleCreateRequest(
    @SerializedName("modelId")
    val modelId: Int,

    @SerializedName("serialNumber")
    val serialNumber: String,

    @SerializedName("factoryNumber")
    val factoryNumber: String?,

    @SerializedName("identificationNumber")
    val identificationNumber: String?,

    @SerializedName("owner")
    val owner: String?,

    @SerializedName("manufacturingDate")
    val manufacturingDate: String?,

    @SerializedName("verificationDate")
    val verificationDate: String?,

    @SerializedName("currentLocationId")
    val currentLocationId: Int?
)