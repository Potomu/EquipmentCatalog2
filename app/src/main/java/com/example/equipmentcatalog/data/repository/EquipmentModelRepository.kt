package com.example.equipmentcatalog.data.repository

import com.example.equipmentcatalog.data.local.dao.EquipmentModelDao
import com.example.equipmentcatalog.data.local.dao.ManufacturerDao
import com.example.equipmentcatalog.data.local.dao.ModuleTypeDao
import com.example.equipmentcatalog.data.local.dao.EquipmentGroupDao
import com.example.equipmentcatalog.data.local.entities.EquipmentModelEntity
import com.example.equipmentcatalog.data.local.entities.ManufacturerEntity
import com.example.equipmentcatalog.data.local.entities.ModuleTypeEntity
import com.example.equipmentcatalog.data.local.entities.EquipmentGroupEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class EquipmentModelRepository @Inject constructor(
    private val equipmentModelDao: EquipmentModelDao,
    private val manufacturerDao: ManufacturerDao,
    private val moduleTypeDao: ModuleTypeDao,
    private val equipmentGroupDao: EquipmentGroupDao
) {

    fun getAllModels(): Flow<List<EquipmentModelEntity>> {
        return equipmentModelDao.getAllModels()
    }

    fun getModelById(id: Int): Flow<EquipmentModelEntity?> {
        return equipmentModelDao.getModelById(id)
    }

    fun getModelsByManufacturer(manufacturerId: Int): Flow<List<EquipmentModelEntity>> {
        return equipmentModelDao.getModelsByManufacturer(manufacturerId)
    }

    fun getModelWithDetails(modelId: Int): Flow<ModelWithDetails?> {
        return equipmentModelDao.getModelById(modelId).map { model ->
            model?.let { modelEntity ->
                ModelWithDetails(
                    model = modelEntity,
                    manufacturer = manufacturerDao.getManufacturerById(modelEntity.manufacturerId ?: -1).let { flow ->

                        null
                    },
                    moduleType = null,
                    equipmentGroup = null
                )
            }
        }
    }

    suspend fun insertAll(models: List<EquipmentModelEntity>) {
        equipmentModelDao.insertAll(models)
    }

    suspend fun deleteAll() {
        equipmentModelDao.deleteAll()
    }

    suspend fun getCount(): Int {
        return equipmentModelDao.getCount()
    }
}

data class ModelWithDetails(
    val model: EquipmentModelEntity,
    val manufacturer: ManufacturerEntity?,
    val moduleType: ModuleTypeEntity?,
    val equipmentGroup: EquipmentGroupEntity?
)