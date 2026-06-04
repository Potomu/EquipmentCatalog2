package com.example.equipmentcatalog.domain.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class ModuleType(
    val id: Int,
    val name: String
) : Parcelable