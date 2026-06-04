package com.example.equipmentcatalog.data.dto

import com.google.gson.annotations.SerializedName

data class VerificationDto(
    @SerializedName("id")
    val id: Int,

    @SerializedName("moduleId")
    val moduleId: Int,

    @SerializedName("verificationDate")
    val verificationDate: String?,

    @SerializedName("verificationLink")
    val verificationLink: String?,

    @SerializedName("verificationResult")
    val verificationResult: String?,

    @SerializedName("createdAt")
    val createdAt: String?,

    @SerializedName("verificationOrganization")
    val verificationOrganization: String?,

    @SerializedName("verificationEndDate")
    val verificationEndDate: String?,

    @SerializedName("equipmentName")
    val equipmentName: String?
)