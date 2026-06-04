package com.example.equipmentcatalog.presentation.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.equipmentcatalog.data.repository.ModuleRepository
import com.example.equipmentcatalog.domain.model.Module
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import timber.log.Timber

class GlobalSearchViewModel(
    private val moduleRepository: ModuleRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _searchResults = MutableStateFlow<List<Module>>(emptyList())
    val searchResults: StateFlow<List<Module>> = _searchResults.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _allModules = MutableStateFlow<List<Module>>(emptyList())

    init {
        loadModulesFromCache()
        setupSearch()
    }

    private fun loadModulesFromCache() {
        viewModelScope.launch {
            moduleRepository.getAllModules().collect { modules ->
                Timber.d("Loaded ${modules.size} modules from cache")
                _allModules.value = modules

                //Если есть активный поиск, повторяем его
                if (_searchQuery.value.isNotEmpty()) {
                    performSearch(_searchQuery.value)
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
                    performSearch(query)
                }
        }
    }

    fun searchModules(query: String) {
        _searchQuery.value = query
    }

    private fun performSearch(query: String) {
        viewModelScope.launch {
            if (query.isEmpty()) {
                _searchResults.value = emptyList()
                _isLoading.value = false
                return@launch
            }

            _isLoading.value = true

            try {
                val allModules = _allModules.value
                    .filter { it.id > 0 }

                if (allModules.isEmpty()) {
                    _searchResults.value = emptyList()
                    _isLoading.value = false
                    return@launch
                }

                val searchTerms = query.lowercase().split(" ").filter { it.isNotEmpty() }

                val results = allModules.filter { module ->
                    searchTerms.all { term ->
                        module.name.lowercase().contains(term) ||
                                module.serialNumber.lowercase().contains(term) ||
                                (module.factoryNumber?.lowercase()?.contains(term) == true) ||
                                (module.identificationNumber?.lowercase()?.contains(term) == true) ||
                                (module.moduleType?.lowercase()?.contains(term) == true) ||
                                (module.manufacturerName?.lowercase()?.contains(term) == true) ||
                                (module.equipmentGroup?.lowercase()?.contains(term) == true) ||
                                (module.currentLocation?.lowercase()?.contains(term) == true)
                    }
                }

                _searchResults.value = results
            } catch (e: Exception) {
                _searchResults.value = emptyList()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearSearch() {
        _searchQuery.value = ""
        _searchResults.value = emptyList()
    }

    class Factory(
        private val moduleRepository: ModuleRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GlobalSearchViewModel(moduleRepository) as T
        }
    }
}