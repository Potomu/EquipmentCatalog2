package com.example.equipmentcatalog.data.repository

import com.example.equipmentcatalog.data.local.dao.UserMoveDao
import com.example.equipmentcatalog.data.local.entities.UserMoveEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class UserMoveRepository @Inject constructor(
    private val userMoveDao: UserMoveDao
) {

    fun getMovesByModuleId(moduleId: Int): Flow<List<UserMoveEntity>> {
        return userMoveDao.getMovesByModuleId(moduleId)
    }

    suspend fun insertAll(moves: List<UserMoveEntity>) {
        userMoveDao.insertAll(moves)
    }

    suspend fun deleteAll() {
        userMoveDao.deleteAll()
    }

    suspend fun getCount(): Int {
        return userMoveDao.getCount()
    }
}