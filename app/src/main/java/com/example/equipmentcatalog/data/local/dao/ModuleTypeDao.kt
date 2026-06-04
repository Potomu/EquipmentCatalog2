package com.example.equipmentcatalog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.equipmentcatalog.data.local.entities.ModuleTypeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ModuleTypeDao {

    @Query("SELECT * FROM module_types")
    fun getAllModuleTypes(): Flow<List<ModuleTypeEntity>>

    @Query("SELECT * FROM module_types WHERE id = :id")
    fun getModuleTypeById(id: Int): Flow<ModuleTypeEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(moduleTypes: List<ModuleTypeEntity>)

    @Query("DELETE FROM module_types")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM module_types")
    suspend fun getCount(): Int
}