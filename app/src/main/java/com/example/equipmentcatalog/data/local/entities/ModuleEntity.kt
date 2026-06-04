package com.example.equipmentcatalog.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "modules")
data class ModuleEntity(
    @PrimaryKey
    val id: Int,

    @ColumnInfo(name = "model_id")
    val modelId: Int,

    @ColumnInfo(name = "module_type")
    val moduleType: String? = null,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "serial_number")
    val serialNumber: String? = null,

    @ColumnInfo(name = "factory_number")
    val factoryNumber: String? = null,

    @ColumnInfo(name = "identification_number")
    val identificationNumber: String? = null,

    @ColumnInfo(name = "owner")
    val owner: String? = null,

    @ColumnInfo(name = "manufacturing_date")
    val manufacturingDate: String? = null,

    @ColumnInfo(name = "verification_date")
    val verificationDate: String? = null,

    @ColumnInfo(name = "description")
    val description: String? = null,

    @ColumnInfo(name = "website_link")
    val websiteLink: String? = null,

    @ColumnInfo(name = "image")
    val image: ByteArray? = null,

    @ColumnInfo(name = "location")
    val location: String? = null,

    @ColumnInfo(name = "comments")
    val comments: String? = null,

    @ColumnInfo(name = "manufacturer_name")
    val manufacturerName: String? = null,

    @ColumnInfo(name = "current_location")
    val currentLocation: String? = null,

    @ColumnInfo(name = "equipment_group")
    val equipmentGroup: String? = null,

    @ColumnInfo(name = "connection_scheme")
    val connectionScheme: ByteArray? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as ModuleEntity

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