package com.example.equipmentcatalog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.equipmentcatalog.data.local.entities.RoleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RoleDao {

    @Query("SELECT * FROM roles")
    fun getAllRoles(): Flow<List<RoleEntity>>

    @Query("SELECT * FROM roles WHERE id = :id")
    fun getRoleById(id: Int): Flow<RoleEntity?>

    @Query("SELECT * FROM roles WHERE name = :name")
    fun getRoleByName(name: String): Flow<RoleEntity?>

    @Query("SELECT COUNT(*) FROM roles")
    suspend fun getRolesCount(): Int  // ДОБАВИТЬ этот метод!

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(vararg roles: RoleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(role: RoleEntity)

    @Query("DELETE FROM roles")
    suspend fun deleteAll()
}