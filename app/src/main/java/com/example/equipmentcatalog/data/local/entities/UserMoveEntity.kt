package com.example.equipmentcatalog.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_moves")
data class UserMoveEntity(
    @PrimaryKey
    val id: Int,

    @ColumnInfo(name = "module_id")
    val moduleId: Int,

    @ColumnInfo(name = "from_location_id")
    val fromLocationId: Int? = null,

    @ColumnInfo(name = "to_location_id")
    val toLocationId: Int? = null,

    @ColumnInfo(name = "user_id")
    val userId: Int,

    @ColumnInfo(name = "move_date")
    val moveDate: String? = null,

    @ColumnInfo(name = "comment")
    val comment: String? = null,

    @ColumnInfo(name = "from_location_name")
    val fromLocationName: String? = null,

    @ColumnInfo(name = "to_location_name")
    val toLocationName: String? = null
)