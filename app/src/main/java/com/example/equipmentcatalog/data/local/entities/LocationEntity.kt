package com.example.equipmentcatalog.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "locations")
data class LocationEntity(
    @PrimaryKey
    val id: Int,

    @ColumnInfo(name = "location_name")
    val locationName: String,

    @ColumnInfo(name = "address")
    val address: String? = null
)