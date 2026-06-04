package com.example.equipmentcatalog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.equipmentcatalog.data.local.entities.ModuleVerificationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ModuleVerificationDao {

    @Query("SELECT * FROM module_verifications WHERE module_id = :moduleId ORDER BY verification_date DESC")
    fun getVerificationsByModuleId(moduleId: Int): Flow<List<ModuleVerificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(verifications: List<ModuleVerificationEntity>)

    @Query("DELETE FROM module_verifications")
    suspend fun deleteAll()
}