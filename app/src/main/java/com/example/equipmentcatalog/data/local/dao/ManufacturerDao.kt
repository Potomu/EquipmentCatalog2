package com.example.equipmentcatalog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.equipmentcatalog.data.local.entities.ManufacturerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ManufacturerDao {

    @Query("SELECT * FROM manufacturers ORDER BY name")
    fun getAllManufacturers(): Flow<List<ManufacturerEntity>>

    @Query("SELECT * FROM manufacturers WHERE id = :id")
    fun getManufacturerById(id: Int): Flow<ManufacturerEntity?>

    @Query("SELECT * FROM manufacturers WHERE id IN (:ids)")
    fun getManufacturersByIds(ids: List<Int>): Flow<List<ManufacturerEntity>>

    @Query("SELECT * FROM manufacturers WHERE id IN (:ids)")
    suspend fun getManufacturersByIdsSuspend(ids: List<Int>): List<ManufacturerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(manufacturers: List<ManufacturerEntity>)

    @Query("DELETE FROM manufacturers")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM manufacturers")
    suspend fun getCount(): Int
}