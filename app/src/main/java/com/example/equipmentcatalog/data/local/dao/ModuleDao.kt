package com.example.equipmentcatalog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.equipmentcatalog.data.local.entities.ModuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ModuleDao {

    @Query("SELECT * FROM modules")
    fun getAllModules(): Flow<List<ModuleEntity>>

    @Query("SELECT COUNT(*) FROM modules")
    suspend fun getCount(): Int

    @Query("SELECT * FROM modules WHERE id = :moduleId")
    fun getModuleById(moduleId: Int): Flow<ModuleEntity?>

    @Query("SELECT MAX(id) FROM modules")
    suspend fun getMaxId(): Int

    @Query("DELETE FROM modules WHERE id > 0")
    suspend fun deleteAllSynced()

    @Query("SELECT * FROM modules WHERE id < 0")
    suspend fun getUnsyncedModules(): List<ModuleEntity>

    @Query("""
        SELECT * FROM modules 
        WHERE LOWER(serial_number) LIKE '%' || LOWER(:query) || '%'
        OR LOWER(factory_number) LIKE '%' || LOWER(:query) || '%'
        OR LOWER(identification_number) LIKE '%' || LOWER(:query) || '%'
        OR LOWER(owner) LIKE '%' || LOWER(:query) || '%'
    """)
    fun searchModules(query: String): Flow<List<ModuleEntity>>

    @Query("""
        SELECT * FROM modules 
        WHERE serial_number = :barcode 
           OR factory_number = :barcode 
           OR identification_number = :barcode 
        LIMIT 1
    """)
    suspend fun findByBarcode(barcode: String): ModuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(modules: List<ModuleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(module: ModuleEntity)

    @Query("DELETE FROM modules")
    suspend fun deleteAll()


    @Query("DELETE FROM modules WHERE id = :moduleId")
    suspend fun deleteById(moduleId: Int)

    @Update
    suspend fun update(module: ModuleEntity)

    @Query("SELECT * FROM modules WHERE serial_number = :serialNumber LIMIT 1")
    suspend fun findBySerialNumber(serialNumber: String): ModuleEntity?

    @Query("SELECT * FROM modules WHERE serial_number = :serialNumber LIMIT 1")
    fun findBySerialNumberFlow(serialNumber: String): Flow<ModuleEntity?>

    @Query("SELECT * FROM modules WHERE manufacturer_name = :manufacturerName ORDER BY name")
    fun getModulesByManufacturer(manufacturerName: String): Flow<List<ModuleEntity>>
}