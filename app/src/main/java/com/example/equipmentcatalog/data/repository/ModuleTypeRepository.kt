package com.example.equipmentcatalog.data.repository

import com.example.equipmentcatalog.data.local.dao.ModuleTypeDao
import com.example.equipmentcatalog.data.local.entities.ModuleTypeEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ModuleTypeRepository @Inject constructor(
    private val moduleTypeDao: ModuleTypeDao
) {

    fun getAllModuleTypes(): Flow<List<ModuleTypeEntity>> {
        return moduleTypeDao.getAllModuleTypes()
    }

    fun getModuleTypeById(id: Int): Flow<ModuleTypeEntity?> {
        return moduleTypeDao.getModuleTypeById(id)
    }

    suspend fun insertAll(moduleTypes: List<ModuleTypeEntity>) {
        moduleTypeDao.insertAll(moduleTypes)
    }

    suspend fun deleteAll() {
        moduleTypeDao.deleteAll()
    }

    suspend fun getCount(): Int {
        return moduleTypeDao.getCount()
    }
}