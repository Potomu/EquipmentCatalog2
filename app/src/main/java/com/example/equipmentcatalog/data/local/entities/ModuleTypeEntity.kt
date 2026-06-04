package com.example.equipmentcatalog.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "module_types")
data class ModuleTypeEntity(
    @PrimaryKey
    val id: Int,
    val name: String
)