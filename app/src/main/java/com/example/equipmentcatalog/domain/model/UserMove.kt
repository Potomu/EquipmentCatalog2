package com.example.equipmentcatalog.domain.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class UserMove(
    val id: Int,
    val moduleId: Int,
    val fromLocationId: Int?,
    val toLocationId: Int?,
    val userId: Int,
    val moveDate: String?,
    val comment: String?,
    val fromLocationName: String? = null,
    val toLocationName: String? = null,
    val userName: String? = null
) : Parcelable