package com.example.equipmentcatalog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Embedded
import androidx.room.ColumnInfo
import com.example.equipmentcatalog.data.local.entities.EquipmentModelEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EquipmentModelDao {

    @Query("SELECT * FROM equipment_models")
    fun getAllModels(): Flow<List<EquipmentModelEntity>>

    @Query("SELECT * FROM equipment_models WHERE id = :modelId")
    fun getModelById(modelId: Int): Flow<EquipmentModelEntity?>

    @Query("SELECT * FROM equipment_models WHERE manufacturer_id = :manufacturerId")
    fun getModelsByManufacturer(manufacturerId: Int): Flow<List<EquipmentModelEntity>>

    @Query("""
        SELECT em.*, eg.name as equipmentGroupName 
        FROM equipment_models em
        LEFT JOIN equipment_groups eg ON em.equipment_group_id = eg.id
    """)
    fun getAllModelsWithGroup(): Flow<List<EquipmentModelWithGroup>>

    @Query("""
        SELECT em.*, eg.name as equipmentGroupName 
        FROM equipment_models em
        LEFT JOIN equipment_groups eg ON em.equipment_group_id = eg.id
    """)
    suspend fun getAllModelsWithGroupSuspend(): List<EquipmentModelWithGroup>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(models: List<EquipmentModelEntity>)

    @Query("DELETE FROM equipment_models")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM equipment_models")
    suspend fun getCount(): Int

    // Data class для объединения модели с названием группы
    data class EquipmentModelWithGroup(
        @Embedded val model: EquipmentModelEntity,
        @ColumnInfo(name = "equipmentGroupName") val equipmentGroupName: String?
    )
}