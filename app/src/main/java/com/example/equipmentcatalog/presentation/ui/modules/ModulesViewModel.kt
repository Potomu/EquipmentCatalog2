package com.example.equipmentcatalog.presentation.ui.modules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.equipmentcatalog.data.repository.ModuleRepository
import com.example.equipmentcatalog.domain.model.Module
import com.example.equipmentcatalog.domain.model.ModuleTableItem
import com.example.equipmentcatalog.utils.NetworkUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import android.util.Log
import android.content.Context

class ModulesViewModel(
    private val moduleRepository: ModuleRepository,
    private val context: Context
) : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _allModules = MutableStateFlow<List<Module>>(emptyList())
    private val _baseModules = MutableStateFlow<List<Module>>(emptyList())
    private val _searchQuery = MutableStateFlow("")
    private val _tableItems = MutableStateFlow<List<ModuleTableItem>>(emptyList())
    val tableItems: StateFlow<List<ModuleTableItem>> = _tableItems.asStateFlow()

    private val _modulesByManufacturer = MutableStateFlow<List<Module>>(emptyList())
    val modulesByManufacturer: StateFlow<List<Module>> = _modulesByManufacturer.asStateFlow()

    private val _modulesByType = MutableStateFlow<List<Module>>(emptyList())
    val modulesByType: StateFlow<List<Module>> = _modulesByType.asStateFlow()

    private var currentFilterType: String = ""
    private var currentFilterValue: String = ""

    private val TAG = "ModulesViewModel"

    init {
        setupSearch()
        loadCachedData()
    }

    private fun loadCachedData() {
        viewModelScope.launch {
            moduleRepository.getAllModules().collect { cachedModules ->
                if (cachedModules.isNotEmpty()) {
                    Log.d(TAG, "Loaded ${cachedModules.size} modules from cache")
                    _allModules.value = cachedModules

                    if (currentFilterType == "manufacturer") {
                        val filtered = filterModulesByManufacturer(cachedModules, currentFilterValue)
                        _baseModules.value = filtered
                        _modulesByType.value = filtered
                    } else if (currentFilterType == "type") {
                        val filtered = filterModulesByType(cachedModules, currentFilterValue)
                        _baseModules.value = filtered
                        _modulesByType.value = filtered
                    } else {
                        _baseModules.value = cachedModules
                        _modulesByType.value = cachedModules
                    }
                    applySearchFilter(_searchQuery.value)
                }
            }
        }
    }

    private fun setupSearch() {
        viewModelScope.launch {
            _searchQuery
                .debounce(300)
                .distinctUntilChanged()
                .collect { query ->
                    applySearchFilter(query)
                }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    private fun applySearchFilter(query: String) {
        val sourceList = _baseModules.value
        if (query.isEmpty()) {
            updateTableItems(sourceList)
            return
        }

        val filtered = sourceList.filter { module ->
            module.name.contains(query, ignoreCase = true) ||
                    module.serialNumber.contains(query, ignoreCase = true) ||
                    module.factoryNumber.contains(query, ignoreCase = true) ||
                    (module.identificationNumber?.contains(query, ignoreCase = true) == true) ||
                    (module.manufacturerName?.contains(query, ignoreCase = true) == true) ||
                    (module.currentLocation?.contains(query, ignoreCase = true) == true)
        }
        updateTableItems(filtered)
    }

    fun loadModulesByManufacturer(manufacturer: String) {
        currentFilterType = "manufacturer"
        currentFilterValue = manufacturer

        viewModelScope.launch {
            moduleRepository.getAllModules().collect { cachedModules ->
                val filtered = filterModulesByManufacturer(cachedModules, manufacturer)
                _allModules.value = cachedModules
                _baseModules.value = filtered
                _modulesByType.value = filtered
                applySearchFilter(_searchQuery.value)
            }

            if (NetworkUtils.isNetworkAvailable(context)) {
                _isLoading.value = true
                try {
                    moduleRepository.syncModules()
                } catch (e: Exception) {
                    Log.e(TAG, "Sync error", e)
                }
                _isLoading.value = false
            }
        }
    }

    fun loadModulesByType(moduleType: String) {
        currentFilterType = "type"
        currentFilterValue = moduleType

        viewModelScope.launch {
            moduleRepository.getAllModules().collect { cachedModules ->
                val filtered = filterModulesByType(cachedModules, moduleType)
                _allModules.value = cachedModules
                _baseModules.value = filtered
                _modulesByType.value = filtered
                Log.d(TAG, "loadModulesByType: $moduleType, found ${filtered.size} modules")
                applySearchFilter(_searchQuery.value)
            }

            if (NetworkUtils.isNetworkAvailable(context)) {
                _isLoading.value = true
                try {
                    moduleRepository.syncModules()
                } catch (e: Exception) {
                    Log.e(TAG, "Sync error", e)
                }
                _isLoading.value = false
            }
        }
    }

    fun loadModulesByManufacturerIgnoreCase(manufacturer: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val allModules = moduleRepository.getAllModules().firstOrNull() ?: emptyList()

                // Фильтруем только по производителю (без учёта регистра)
                val filtered = allModules.filter {
                    it.manufacturerName?.equals(manufacturer, ignoreCase = true) == true
                }

                _modulesByManufacturer.value = filtered
                Log.d(TAG, "loadModulesByManufacturerIgnoreCase: manufacturer=$manufacturer, found ${filtered.size} modules")

                // Логируем найденные типы модулей для отладки
                filtered.map { it.moduleType }.distinct().forEach {
                    Log.d(TAG, "  Found module type in DB: '$it'")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading modules by manufacturer", e)
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun refreshModulesByManufacturerIgnoreCase(manufacturer: String) {
        viewModelScope.launch {
            _isRefreshing.value = true
            _errorMessage.value = null
            try {
                if (NetworkUtils.isNetworkAvailable(context)) {
                    Log.d(TAG, "Refreshing modules for manufacturer: $manufacturer")
                    val refreshResult = moduleRepository.refreshModules()
                    if (refreshResult.isSuccess) {
                        Log.d(TAG, "Refresh successful")
                        loadModulesByManufacturerIgnoreCase(manufacturer)
                    } else {
                        _errorMessage.value = "Не удалось обновить данные"
                        _isRefreshing.value = false
                    }
                } else {
                    _errorMessage.value = "Нет подключения к интернету"
                    _isRefreshing.value = false
                }
            } catch (e: Exception) {
                Log.e(TAG, "Refresh error", e)
                _errorMessage.value = "Ошибка: ${e.message}"
                _isRefreshing.value = false
            }
        }
    }

    fun loadModulesByTypeAndManufacturer(moduleType: String, manufacturer: String) {
        currentFilterType = "type_and_manufacturer"
        currentFilterValue = "$moduleType|$manufacturer"

        viewModelScope.launch {
            moduleRepository.getAllModules().collect { cachedModules ->
                val filtered = cachedModules.filter {
                    it.moduleType == moduleType && it.manufacturerName?.equals(manufacturer, ignoreCase = true) == true
                }
                _allModules.value = cachedModules
                _baseModules.value = filtered
                _modulesByType.value = filtered
                Log.d(TAG, "loadModulesByTypeAndManufacturer: type=$moduleType, manufacturer=$manufacturer, found ${filtered.size} modules")
                applySearchFilter(_searchQuery.value)
            }

            if (NetworkUtils.isNetworkAvailable(context)) {
                _isLoading.value = true
                try {
                    moduleRepository.syncModules()
                } catch (e: Exception) {
                    Log.e(TAG, "Sync error", e)
                }
                _isLoading.value = false
            }
        }
    }

    fun refreshModulesByManufacturer(manufacturer: String) {
        viewModelScope.launch {
            _isRefreshing.value = true
            _errorMessage.value = null

            try {
                if (NetworkUtils.isNetworkAvailable(context)) {
                    val refreshResult = moduleRepository.refreshModules()
                    if (refreshResult.isSuccess) {
                        Log.d(TAG, "✅ Refresh successful")
                        loadModulesByManufacturer(manufacturer)
                    } else {
                        _errorMessage.value = "Не удалось обновить данные"
                    }
                } else {
                    _errorMessage.value = "Нет подключения к интернету"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Ошибка: ${e.message}"
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun refreshModulesByType(moduleType: String) {
        viewModelScope.launch {
            _isRefreshing.value = true
            _errorMessage.value = null

            try {
                if (NetworkUtils.isNetworkAvailable(context)) {
                    val refreshResult = moduleRepository.refreshModules()
                    if (refreshResult.isSuccess) {
                        Log.d(TAG, "✅ Refresh successful")
                        loadModulesByType(moduleType)
                    } else {
                        _errorMessage.value = "Не удалось обновить данные"
                    }
                } else {
                    _errorMessage.value = "Нет подключения к интернету"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Ошибка: ${e.message}"
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun loadAllModules() {
        viewModelScope.launch {
            _isLoading.value = true
            moduleRepository.getAllModules().collect { modules ->
                _allModules.value = modules
                _baseModules.value = modules
                applySearchFilter(_searchQuery.value)
            }
            _isLoading.value = false
        }
    }

    private fun filterModulesByManufacturer(modules: List<Module>, manufacturer: String): List<Module> {
        return modules.filter { module ->
            module.manufacturerName?.equals(manufacturer, ignoreCase = true) == true
        }
    }

    private fun filterModulesByType(modules: List<Module>, moduleType: String): List<Module> {
        return modules.filter { module ->
            module.moduleType?.equals(moduleType, ignoreCase = true) == true
        }
    }

    private fun updateTableItems(modules: List<Module>) {
        val groupedByName = modules.groupBy { it.name }
        _tableItems.value = groupedByName.entries
            .sortedBy { it.key }
            .mapIndexed { index, entry ->
                ModuleTableItem(
                    id = index,
                    position = index + 1,
                    name = entry.key,
                    count = entry.value.size,
                    originalModules = entry.value
                )
            }
    }
}