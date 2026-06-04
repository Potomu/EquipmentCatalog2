package com.example.equipmentcatalog.presentation.modules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.equipmentcatalog.data.repository.ModuleRepository
import com.example.equipmentcatalog.domain.model.Module
import com.example.equipmentcatalog.domain.model.ModuleUiState
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

class ModuleListViewModel(
    private val repository: ModuleRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ModuleUiState>(ModuleUiState.FirstLoad)
    private val _isRefreshing = MutableStateFlow(false)

    val uiState: StateFlow<ModuleUiState> = _uiState.asStateFlow()
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init {
        loadModules()
    }

    /**
     * Основная логика: кэш + фоновая загрузка
     */
    private fun loadModules() {
        viewModelScope.launch {
            var hasCachedData = false

            repository.getAllModules()
                .collect { modulesFromCache ->

                    if (modulesFromCache.isNotEmpty()) {
                        hasCachedData = true

                        if (_isRefreshing.value) {
                            _uiState.value = ModuleUiState.Refreshing(modulesFromCache)
                        } else {
                            _uiState.value = ModuleUiState.Success(modulesFromCache)
                        }
                    } else if (!hasCachedData && !_isRefreshing.value) {
                        _uiState.value = ModuleUiState.FirstLoad
                    }
                }
        }

        viewModelScope.launch {
            try {
                val result = repository.syncModules()

                if (result.isSuccess) {
                    _isRefreshing.value = false
                } else {
                    if (_uiState.value is ModuleUiState.FirstLoad) {
                        _uiState.value = ModuleUiState.Error("Не удалось загрузить данные")
                    } else {
                        _uiState.value = ModuleUiState.Error("Не удалось обновить данные")

                        kotlinx.coroutines.delay(2000)
                        val currentModules = (_uiState.value as? ModuleUiState.Success)?.modules ?: emptyList()
                        if (currentModules.isNotEmpty()) {
                            _uiState.value = ModuleUiState.Success(currentModules)
                        }
                    }
                    _isRefreshing.value = false
                }
            } catch (e: Exception) {
                _isRefreshing.value = false
                if (_uiState.value is ModuleUiState.FirstLoad) {
                    _uiState.value = ModuleUiState.Error("Ошибка сети: ${e.message}")
                }
            }
        }
    }

    /**
     * Принудительное обновление (pull-to-refresh)
     */
    fun refresh() {
        if (_isRefreshing.value) return

        viewModelScope.launch {
            _isRefreshing.value = true

            val currentModules = (_uiState.value as? ModuleUiState.Success)?.modules
                ?: (_uiState.value as? ModuleUiState.Refreshing)?.modules
                ?: emptyList()

            if (currentModules.isNotEmpty()) {
                _uiState.value = ModuleUiState.Refreshing(currentModules)
            }

            val result = repository.refreshModules()

            _isRefreshing.value = false

            if (!result.isSuccess) {
                _uiState.value = ModuleUiState.Error("Ошибка обновления")

                delay(2000)
                val modules = repository.getModulesFromLocal().first()
                _uiState.value = ModuleUiState.Success(modules)
            }
        }
    }
}