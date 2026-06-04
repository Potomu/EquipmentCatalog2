package com.example.equipmentcatalog.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "equipment_groups")
data class EquipmentGroupEntity(
    @PrimaryKey
    val id: Int,
    val name: String
)