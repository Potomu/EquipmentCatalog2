package com.example.equipmentcatalog.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Insert
import androidx.room.Update
import androidx.room.Transaction
import androidx.room.OnConflictStrategy
import com.example.equipmentcatalog.data.local.entities.UserEntity
import com.example.equipmentcatalog.data.local.entities.UserWithRole
import com.example.equipmentcatalog.data.local.entities.RoleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun getUserByUsername(username: String): UserEntity?

    @Transaction
    @Query("""
        SELECT users.*, roles.name as role_name 
        FROM users 
        LEFT JOIN roles ON users.role_id = roles.id
        WHERE users.username = :username
    """)
    suspend fun getUserWithRole(username: String): UserWithRole?

    @Query("SELECT * FROM users")
    fun getAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT COUNT(*) FROM users")
    suspend fun getUsersCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)  // ← Ошибка 2 и 3: OnConflictStrategy теперь доступен
    suspend fun insertAll(vararg users: UserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(user: UserEntity)

    @Query("DELETE FROM users")
    suspend fun deleteAll()
}