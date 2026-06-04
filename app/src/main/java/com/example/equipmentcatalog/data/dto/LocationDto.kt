package com.example.equipmentcatalog.data.dto

import com.google.gson.annotations.SerializedName

data class LocationDto(
    @SerializedName("id")
    val id: Int,

    @SerializedName("location_name")
    val locationName: String,

    @SerializedName("address")
    val address: String?
)