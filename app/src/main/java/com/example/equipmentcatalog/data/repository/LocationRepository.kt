package com.example.equipmentcatalog.data.repository

import com.example.equipmentcatalog.data.local.dao.LocationDao
import com.example.equipmentcatalog.data.local.entities.LocationEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class LocationRepository @Inject constructor(
    private val locationDao: LocationDao
) {

    fun getAllLocations(): Flow<List<LocationEntity>> {
        return locationDao.getAllLocations()
    }

    fun getLocationById(id: Int): Flow<LocationEntity?> {
        return locationDao.getLocationById(id)
    }

    suspend fun insertAll(locations: List<LocationEntity>) {
        locationDao.insertAll(locations)
    }

    suspend fun deleteAll() {
        locationDao.deleteAll()
    }

    suspend fun getCount(): Int {
        return locationDao.getCount()
    }
}