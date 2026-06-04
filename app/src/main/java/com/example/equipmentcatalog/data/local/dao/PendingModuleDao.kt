package com.example.equipmentcatalog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.equipmentcatalog.data.local.entities.PendingModuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingModuleDao {
    @Query("SELECT * FROM pending_modules ORDER BY createdAt ASC")  // ✅ created_at → createdAt
    fun getAllPending(): Flow<List<PendingModuleEntity>>

    @Query("SELECT * FROM pending_modules ORDER BY createdAt ASC")  // ✅ created_at → createdAt
    suspend fun getAllPendingSuspend(): List<PendingModuleEntity>

    @Insert
    suspend fun insert(pendingModule: PendingModuleEntity)

    @Query("DELETE FROM pending_modules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM pending_modules")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM pending_modules")
    suspend fun getCount(): Int
}