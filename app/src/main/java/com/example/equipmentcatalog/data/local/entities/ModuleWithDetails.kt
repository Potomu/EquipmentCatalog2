package com.example.equipmentcatalog.data.local.entities

import androidx.room.Embedded
import androidx.room.Relation

data class ModuleWithDetails(
    @Embedded
    val module: ModuleEntity,

    @Relation(
        parentColumn = "model_id",
        entityColumn = "id"
    )
    val model: EquipmentModelEntity?,

    @Relation(
        parentColumn = "current_location_id",
        entityColumn = "id"
    )
    val currentLocation: LocationEntity?,

    @Relation(
        parentColumn = "id",
        entityColumn = "module_id"
    )
    val verifications: List<ModuleVerificationEntity>
)