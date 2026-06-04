package com.example.equipmentcatalog.domain.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Module(
    val id: Int,
    val modelId: Int?,
    val moduleType: String? = null,
    val name: String,
    //val groupName: String? = null,
    val serialNumber: String,
    val factoryNumber: String,
    val identificationNumber: String?,
    val owner: String?,
    val manufacturerName: String? = null,
    val equipmentGroup: String? = null,
    val manufacturingDate: String? = null,
    val verificationDate: String? = null,
    val description: String? = null,
    val comments: String? = null,
    val websiteLink: String? = null,
    val location: String? = null,
    val currentLocation: String? = null,
    val currentLocationId: Int? = null,
    val image: String? = null
) : Parcelable