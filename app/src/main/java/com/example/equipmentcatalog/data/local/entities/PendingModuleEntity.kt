package com.example.equipmentcatalog.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pending_modules")
data class PendingModuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val modelId: Int? = null,
    val modelName: String,
    val serialNumber: String,
    val manufacturerName: String?,
    val moduleTypeName: String?,
    val equipmentGroupName: String?,
    val locationName: String?,
    val locationId: Int? = null,
    val factoryNumber: String?,
    val identificationNumber: String?,
    val owner: String?,
    val manufacturingDate: String?,
    val verificationDate: String?,
    val description: String?,
    val websiteLink: String?,
    val createdAt: Long = System.currentTimeMillis(),
    val manufacturerId: Int? = null,
    val moduleTypeId: Int? = null,
    val equipmentGroupId: Int? = null
)