package com.example.equipmentcatalog.data.dto

import com.google.gson.annotations.SerializedName

data class UserMoveDto(
    @SerializedName("id")
    val id: Int,

    @SerializedName("moduleId")
    val moduleId: Int,

    @SerializedName("fromLocationId")
    val fromLocationId: Int?,

    @SerializedName("toLocationId")
    val toLocationId: Int?,

    @SerializedName("fromLocationName")
    val fromLocationName: String?,

    @SerializedName("toLocationName")
    val toLocationName: String?,

    @SerializedName("userId")
    val userId: Int?,

    @SerializedName("username")
    val username: String?,

    @SerializedName("moveDate")
    val moveDate: String?,

    @SerializedName("comment")
    val comment: String?
)