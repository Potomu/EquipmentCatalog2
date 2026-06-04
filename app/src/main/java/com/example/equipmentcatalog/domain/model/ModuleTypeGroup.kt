package com.example.equipmentcatalog.domain.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class ModuleTypeGroup(
    val typeName: String,
    val modules: List<Module>
) : Parcelable {

    val uniqueModelsCount: Int
        get() = modules.map { it.name }.distinct().size

    val totalInstancesCount: Int
        get() = modules.size
}