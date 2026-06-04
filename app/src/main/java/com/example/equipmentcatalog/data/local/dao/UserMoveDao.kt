package com.example.equipmentcatalog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.equipmentcatalog.data.local.entities.UserMoveEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserMoveDao {

    @Query("SELECT * FROM user_moves WHERE module_id = :moduleId ORDER BY move_date DESC")
    fun getMovesByModuleId(moduleId: Int): Flow<List<UserMoveEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(moves: List<UserMoveEntity>)

    @Query("DELETE FROM user_moves")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM user_moves")
    suspend fun getCount(): Int
}