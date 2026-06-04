package com.example.equipmentcatalog.domain.model

data class ModuleTableItem(
    val id: Int,                     // Уникальный ID для адаптера
    val position: Int,                // Номер по порядку
    val name: String,                 // Наименование модуля
    val count: Int,                   // Количество
    val originalModules: List<Module> // Список оригинальных модулей для перехода к деталям
)