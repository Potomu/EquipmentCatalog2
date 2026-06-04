package com.example.equipmentcatalog.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "module_verifications")
data class VerificationEntity(
    @PrimaryKey
    val id: Int,

    @ColumnInfo(name = "module_id")
    val moduleId: Int,

    @ColumnInfo(name = "verification_date")
    val verificationDate: String? = null,

    @ColumnInfo(name = "verification_link")
    val verificationLink: String? = null,

    @ColumnInfo(name = "verification_result")
    val verificationResult: String? = null,

    @ColumnInfo(name = "created_at")
    val createdAt: String? = null,

    @ColumnInfo(name = "verification_organization")
    val verificationOrganization: String? = null,

    @ColumnInfo(name = "verification_end_date")
    val verificationEndDate: String? = null,

    @ColumnInfo(name = "equipment_name")
    val equipmentName: String? = null
)