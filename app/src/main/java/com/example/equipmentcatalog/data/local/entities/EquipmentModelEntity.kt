package com.example.equipmentcatalog.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "equipment_models",
    /*foreignKeys = [
        ForeignKey(
            entity = ModuleTypeEntity::class,
            parentColumns = ["id"],
            childColumns = ["module_type_id"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = ManufacturerEntity::class,
            parentColumns = ["id"],
            childColumns = ["manufacturer_id"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = EquipmentGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["equipment_group_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["module_type_id"]),
        Index(value = ["manufacturer_id"]),
        Index(value = ["equipment_group_id"])
    ]*/
)
data class EquipmentModelEntity(
    @PrimaryKey
    val id: Int,

    val name: String,

    @ColumnInfo(name = "module_type_id")
    val moduleTypeId: Int?,

    @ColumnInfo(name = "manufacturer_id")
    val manufacturerId: Int?,

    @ColumnInfo(name = "equipment_group_id")
    val equipmentGroupId: Int?,

    val description: String?,

    @ColumnInfo(name = "website_link")
    val websiteLink: String?,

    val image: ByteArray?,

    @ColumnInfo(name = "connection_scheme")
    val connectionScheme: ByteArray?,

    @ColumnInfo(name = "created_at")
    val createdAt: String?
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as EquipmentModelEntity

        if (id != other.id) return false
        if (image != null) {
            if (other.image == null) return false
            if (!image.contentEquals(other.image)) return false
        } else if (other.image != null) return false
        if (connectionScheme != null) {
            if (other.connectionScheme == null) return false
            if (!connectionScheme.contentEquals(other.connectionScheme)) return false
        } else if (other.connectionScheme != null) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id
        result = 31 * result + (image?.contentHashCode() ?: 0)
        result = 31 * result + (connectionScheme?.contentHashCode() ?: 0)
        return result
    }
}