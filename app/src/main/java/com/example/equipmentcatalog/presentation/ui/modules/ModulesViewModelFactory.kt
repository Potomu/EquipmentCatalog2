package com.example.equipmentcatalog.presentation.ui.modules

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.equipmentcatalog.EquipmentCatalogApp
import com.example.equipmentcatalog.data.repository.ModuleRepository

class ModulesViewModelFactory(
    private val moduleRepository: ModuleRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ModulesViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ModulesViewModel(moduleRepository, EquipmentCatalogApp.instance) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}