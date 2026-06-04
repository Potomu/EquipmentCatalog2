package com.example.equipmentcatalog.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "module_verifications",
    foreignKeys = [
        ForeignKey(
            entity = ModuleEntity::class,
            parentColumns = ["id"],
            childColumns = ["module_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["module_id"])]
)
data class ModuleVerificationEntity(
    @PrimaryKey
    val id: Int,

    @ColumnInfo(name = "module_id")
    val moduleId: Int,

    @ColumnInfo(name = "verification_date")
    val verificationDate: String,

    @ColumnInfo(name = "verification_link")
    val verificationLink: String?,

    @ColumnInfo(name = "verification_result")
    val verificationResult: String?,

    @ColumnInfo(name = "created_at")
    val createdAt: String?,

    @ColumnInfo(name = "verification_organization")
    val verificationOrganization: String?,

    @ColumnInfo(name = "verification_end_date")
    val verificationEndDate: String?
)