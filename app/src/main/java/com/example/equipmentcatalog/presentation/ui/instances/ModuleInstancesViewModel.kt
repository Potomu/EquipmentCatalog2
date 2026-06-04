package com.example.equipmentcatalog.presentation.ui.instances

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.equipmentcatalog.data.repository.ModuleRepository
import com.example.equipmentcatalog.domain.model.Module
import com.example.equipmentcatalog.domain.model.ModuleInstanceItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber

class ModuleInstancesViewModel(
    private val moduleRepository: ModuleRepository
) : ViewModel() {

    private val _instances = MutableStateFlow<List<ModuleInstanceItem>>(emptyList())
    val instances: StateFlow<List<ModuleInstanceItem>> = _instances

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val TAG = "ModuleInstancesVM"

    fun loadInstances(moduleName: String, modules: List<Module>) {
        viewModelScope.launch {
            _isLoading.value = true
            Timber.d("Loading instances for module: $moduleName")

            try {
                val sourceModules = if (modules.isNotEmpty()) {
                    modules
                } else {
                    val allModulesFlow = moduleRepository.getAllModules()
                    val allModules = allModulesFlow.first()
                    allModules.filter { it.name == moduleName }
                }

                val sortedModules = sourceModules.sortedBy { it.serialNumber }

                val items = sortedModules.mapIndexed { index, module ->
                    ModuleInstanceItem(
                        id = module.id,
                        position = index + 1,
                        name = module.name,
                        serialNumber = module.serialNumber,
                        location = module.location ?: "Не указано"
                    )
                }

                _instances.value = items
                Timber.d("Loaded ${items.size} instances for $moduleName")

            } catch (e: Exception) {
                Timber.e(e, "Error loading instances")
                _instances.value = emptyList()
            } finally {
                _isLoading.value = false
            }
        }
    }

    class Factory(
        private val moduleRepository: ModuleRepository
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ModuleInstancesViewModel(moduleRepository) as T
        }
    }
}