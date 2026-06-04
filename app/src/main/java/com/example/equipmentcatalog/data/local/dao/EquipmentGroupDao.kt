package com.example.equipmentcatalog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.equipmentcatalog.data.local.entities.EquipmentGroupEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EquipmentGroupDao {

    @Query("SELECT * FROM equipment_groups ORDER BY name")
    fun getAllGroups(): Flow<List<EquipmentGroupEntity>>

    @Query("SELECT * FROM equipment_groups WHERE id = :id")
    fun getGroupById(id: Int): Flow<EquipmentGroupEntity?>

    @Query("SELECT * FROM equipment_groups WHERE name = :name")
    fun getGroupByName(name: String): Flow<EquipmentGroupEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(groups: List<EquipmentGroupEntity>)

    @Query("DELETE FROM equipment_groups")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM equipment_groups")
    suspend fun getCount(): Int
}