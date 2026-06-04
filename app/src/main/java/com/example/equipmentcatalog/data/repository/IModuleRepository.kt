package com.example.equipmentcatalog.domain.repository

import com.example.equipmentcatalog.domain.model.Module
import kotlinx.coroutines.flow.Flow

interface IModuleRepository {
    fun getAllModules(): Flow<List<Module>>
    fun getModuleById(id: Int): Flow<Module?>
    fun searchModules(query: String): Flow<List<Module>>
    suspend fun syncModules(): Result<Unit>
    suspend fun uploadModule(module: Module): Result<Module>
    suspend fun deleteModule(id: Int): Result<Unit>
}