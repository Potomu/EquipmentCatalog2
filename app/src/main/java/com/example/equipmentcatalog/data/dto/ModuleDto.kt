package com.example.equipmentcatalog.data.dto

import com.google.gson.annotations.SerializedName

data class ModuleDto(
    @SerializedName("id")
    val id: Int,

    @SerializedName("moduleType")
    val moduleType: String?,

    @SerializedName("name")
    val name: String,

    @SerializedName("serialNumber")
    val serialNumber: String?,

    @SerializedName("factoryNumber")
    val factoryNumber: String?,

    @SerializedName("identificationNumber")
    val identificationNumber: String?,

    @SerializedName("owner")
    val owner: String?,

    @SerializedName("manufacturerName")
    val manufacturerName: String?,

    @SerializedName("equipmentGroup")
    val equipmentGroup: String?,

    @SerializedName("manufacturingDate")
    val manufacturingDate: String?,

    @SerializedName("verificationDate")
    val verificationDate: String?,

    @SerializedName("description")
    val description: String?,

    @SerializedName("comments")
    val comments: String?,

    @SerializedName("websiteLink")
    val websiteLink: String?,

    @SerializedName("location")
    val location: String?,

    @SerializedName("currentLocation")
    val currentLocation: String?,

    @SerializedName("image")
    val image: String?,

    @SerializedName("connectionScheme")
    val connectionScheme: String?
)