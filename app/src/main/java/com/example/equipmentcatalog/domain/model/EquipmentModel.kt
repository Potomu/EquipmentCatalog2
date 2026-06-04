package com.example.equipmentcatalog.domain.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class EquipmentModel(
    val id: Int,
    val name: String,
    val moduleTypeId: Int?,
    val manufacturerId: Int?,
    val equipmentGroupId: Int?,
    val description: String?,
    val websiteLink: String?,
    val image: ByteArray?,
    val connectionScheme: ByteArray?,
    val createdAt: String?
) : Parcelable {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as EquipmentModel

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