package com.example.equipmentcatalog.domain.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class EquipmentGroup(
    val id: Int,
    val name: String
) : Parcelable