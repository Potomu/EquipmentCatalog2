package com.example.equipmentcatalog.domain.model

import java.io.Serializable

data class FilterOptions(
    val factoryNumbers: List<String>,
    val serialNumbers: List<String>,
    val identificationNumbers: List<String>,
    val moduleNames: List<String>,
    val moduleTypes: List<String>,
    val manufacturers: List<String>,
    val owners: List<String>,
    val locations: List<String>
) : Serializable