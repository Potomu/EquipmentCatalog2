package com.example.equipmentcatalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.equipmentcatalog.EquipmentCatalogApp
import com.example.equipmentcatalog.data.repository.*
import com.example.equipmentcatalog.presentation.auth.AuthViewModel
import com.example.equipmentcatalog.presentation.ui.details.ModuleDetailViewModel
import com.example.equipmentcatalog.presentation.ui.modules.ModulesViewModel
import com.example.equipmentcatalog.presentation.ui.search.GlobalSearchViewModel

class ViewModelFactory(
    private val moduleRepository: ModuleRepository,
    private val verificationRepository: VerificationRepository,
    private val authRepository: AuthRepository,
    private val equipmentModelRepository: EquipmentModelRepository,
    private val locationRepository: LocationRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(AuthViewModel::class.java) -> {
                AuthViewModel(authRepository) as T
            }
            modelClass.isAssignableFrom(GlobalSearchViewModel::class.java) -> {
                GlobalSearchViewModel(moduleRepository) as T
            }
            modelClass.isAssignableFrom(ModulesViewModel::class.java) -> {
                ModulesViewModel(moduleRepository, EquipmentCatalogApp.instance) as T
            }
            modelClass.isAssignableFrom(ModuleDetailViewModel::class.java) -> {
                throw IllegalArgumentException("ModuleDetailViewModel requires factory with moduleId")
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}