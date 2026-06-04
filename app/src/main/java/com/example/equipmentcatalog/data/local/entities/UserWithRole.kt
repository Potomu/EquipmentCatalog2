package com.example.equipmentcatalog.data.local.entities

import androidx.room.Embedded
import androidx.room.ColumnInfo
import androidx.room.Relation

data class UserWithRole(
    @Embedded
    val user: UserEntity,

    @Relation(
        parentColumn = "role_id",
        entityColumn = "id"
    )
    val role: RoleEntity?
)