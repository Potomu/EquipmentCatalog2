package com.example.equipmentcatalog.domain.model

data class ModuleInstanceItem(
    val id: Int,
    val position: Int,
    val name: String,
    val serialNumber: String,
    val location: String
)