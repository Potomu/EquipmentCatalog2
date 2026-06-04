package com.example.equipmentcatalog.domain.model

/**
 * Состояние экрана для UI
 */
sealed class ModuleUiState {

    /**
     * Первая загрузка (показываем большой ProgressBar)
     */
    object FirstLoad : ModuleUiState()

    /**
     * Успешная загрузка с данными
     */
    data class Success(val modules: List<Module>) : ModuleUiState()

    /**
     * Обновление в фоне (показываем SwipeRefreshLayout)
     */
    data class Refreshing(val modules: List<Module>) : ModuleUiState()

    /**
     * Ошибка загрузки
     */
    data class Error(val message: String) : ModuleUiState()
}