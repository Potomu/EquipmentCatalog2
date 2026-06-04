package com.example.equipmentcatalog.data.repository

import com.example.equipmentcatalog.data.local.dao.EquipmentGroupDao
import com.example.equipmentcatalog.data.local.entities.EquipmentGroupEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class EquipmentGroupRepository @Inject constructor(
    private val equipmentGroupDao: EquipmentGroupDao
) {

    fun getAllGroups(): Flow<List<EquipmentGroupEntity>> {
        return equipmentGroupDao.getAllGroups()
    }

    fun getGroupById(id: Int): Flow<EquipmentGroupEntity?> {
        return equipmentGroupDao.getGroupById(id)
    }

    suspend fun insertAll(groups: List<EquipmentGroupEntity>) {
        equipmentGroupDao.insertAll(groups)
    }

    suspend fun deleteAll() {
        equipmentGroupDao.deleteAll()
    }

    suspend fun getCount(): Int {
        return equipmentGroupDao.getCount()
    }
}