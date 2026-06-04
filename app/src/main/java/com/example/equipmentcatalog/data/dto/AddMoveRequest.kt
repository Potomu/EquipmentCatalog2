package com.example.equipmentcatalog.data.dto

import com.google.gson.annotations.SerializedName

data class AddMoveRequest(
    @SerializedName("moduleId")
    val moduleId: Int,

    @SerializedName("fromLocationId")
    val fromLocationId: Int?,

    @SerializedName("toLocationId")
    val toLocationId: Int,

    @SerializedName("comment")
    val comment: String? = null
)