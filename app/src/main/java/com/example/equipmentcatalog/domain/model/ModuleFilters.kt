package com.example.equipmentcatalog.domain.model

import java.io.Serializable

data class ModuleFilters(
    val factoryNumber: String = "",
    val serialNumber: String = "",
    val identificationNumber: String = "",
    val moduleName: String = "",
    val moduleType: String = "",
    val manufacturer: String = "",
    val owner: String = "",
    val location: String = ""
) : Serializable {

    fun isEmpty(): Boolean {
        return factoryNumber.isBlank() &&
                serialNumber.isBlank() &&
                identificationNumber.isBlank() &&
                moduleName.isBlank() &&
                moduleType.isBlank() &&
                manufacturer.isBlank() &&
                owner.isBlank() &&
                location.isBlank()
    }

    fun isNotEmpty(): Boolean = !isEmpty()
}