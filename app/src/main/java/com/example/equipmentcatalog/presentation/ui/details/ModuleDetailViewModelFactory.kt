package com.example.equipmentcatalog.presentation.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.equipmentcatalog.data.repository.ModuleRepository
import com.example.equipmentcatalog.data.repository.VerificationRepository

class ModuleDetailViewModelFactory(
    private val moduleId: Int,
    private val moduleRepository: ModuleRepository,
    private val verificationRepository: VerificationRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ModuleDetailViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ModuleDetailViewModel(moduleId, moduleRepository, verificationRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}