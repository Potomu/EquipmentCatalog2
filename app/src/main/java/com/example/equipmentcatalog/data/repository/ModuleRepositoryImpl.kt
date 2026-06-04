package com.example.equipmentcatalog.data.repository

import android.content.Context
import com.example.equipmentcatalog.data.local.dao.ModuleDao
import com.example.equipmentcatalog.data.local.entities.ModuleEntity
import com.example.equipmentcatalog.data.mappers.toDomain
import com.example.equipmentcatalog.data.mappers.toDto
import com.example.equipmentcatalog.data.remote.api.ProxyRetrofitClient
import com.example.equipmentcatalog.domain.model.Module
import com.example.equipmentcatalog.domain.repository.IModuleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class ModuleRepositoryImpl(
    private val moduleDao: ModuleDao,
    private val context: Context
) : IModuleRepository {

    private val api get() = ProxyRetrofitClient.proxyApi

    override fun getAllModules(): Flow<List<Module>> {
        return moduleDao.getAllModules().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getModuleById(id: Int): Flow<Module?> {
        return moduleDao.getModuleById(id).map { entity ->
            entity?.toDomain()
        }
    }

    override fun searchModules(query: String): Flow<List<Module>> {
        return moduleDao.searchModules(query).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun syncModules(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = api.getModules(manufacturer = null)

            if (response.isSuccessful && response.body() != null) {
                val modules = response.body()!!
                val entities = modules.map { dto ->
                    ModuleEntity(
                        id = dto.id,
                        modelId = dto.id,  // ← добавить
                        moduleType = dto.moduleType,
                        name = dto.name,
                        serialNumber = dto.serialNumber ?: "",
                        factoryNumber = dto.factoryNumber ?: "",
                        identificationNumber = dto.identificationNumber,
                        owner = dto.owner,
                        manufacturingDate = dto.manufacturingDate,
                        verificationDate = dto.verificationDate,
                        description = dto.description,
                        websiteLink = dto.websiteLink,
                        image = null,
                        comments = dto.comments,
                        manufacturerName = dto.manufacturerName,
                        equipmentGroup = dto.equipmentGroup,
                        connectionScheme = null,
                        location = dto.location,
                        currentLocation = dto.currentLocation
                    )
                }
                moduleDao.insertAll(entities)
                Result.success(Unit)
            } else {
                Result.failure(Exception("Ошибка сервера: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun uploadModule(module: Module): Result<Module> = withContext(Dispatchers.IO) {
        try {
            Result.failure(Exception("Метод"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteModule(id: Int): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = api.deleteModule(id)
            if (response.isSuccessful) {
                moduleDao.deleteById(id)
                Result.success(Unit)
            } else {
                Result.failure(Exception("Ошибка удаления: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}