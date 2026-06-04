package com.example.equipmentcatalog.data.repository

import com.example.equipmentcatalog.data.local.dao.ManufacturerDao
import com.example.equipmentcatalog.data.local.entities.ManufacturerEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ManufacturerRepository @Inject constructor(
    private val manufacturerDao: ManufacturerDao
) {

    fun getAllManufacturers(): Flow<List<ManufacturerEntity>> {
        return manufacturerDao.getAllManufacturers()
    }

    fun getManufacturerById(id: Int): Flow<ManufacturerEntity?> {
        return manufacturerDao.getManufacturerById(id)
    }

    suspend fun insertAll(manufacturers: List<ManufacturerEntity>) {
        manufacturerDao.insertAll(manufacturers)
    }

    suspend fun deleteAll() {
        manufacturerDao.deleteAll()
    }

    suspend fun getCount(): Int {
        return manufacturerDao.getCount()
    }
}