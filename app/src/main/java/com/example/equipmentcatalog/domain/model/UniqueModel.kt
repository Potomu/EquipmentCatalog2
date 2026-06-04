package com.example.equipmentcatalog.domain.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class UniqueModel(
    val id: Int,
    val name: String,
    val moduleType: String,
    val manufacturerName: String,
    val description: String? = null,
    val websiteLink: String? = null,
    val instanceCount: Int
) : Parcelable