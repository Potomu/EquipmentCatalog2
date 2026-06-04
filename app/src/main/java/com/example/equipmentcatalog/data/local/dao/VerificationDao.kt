package com.example.equipmentcatalog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.equipmentcatalog.data.local.entities.VerificationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VerificationDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(verification: VerificationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(verifications: List<VerificationEntity>)


    @Query("SELECT * FROM module_verifications WHERE module_id = :moduleId ORDER BY verification_date DESC")
    fun getVerificationsByModuleId(moduleId: Int): Flow<List<VerificationEntity>>


    @Query("SELECT * FROM module_verifications WHERE module_id = :moduleId ORDER BY verification_date DESC")
    fun getVerificationsByModuleIdFlow(moduleId: Int): Flow<List<VerificationEntity>>

    @Query("SELECT * FROM module_verifications")
    suspend fun getAllVerifications(): List<VerificationEntity>

    @Query("SELECT * FROM module_verifications")
    fun getAllVerificationsFlow(): Flow<List<VerificationEntity>>


    @Query("DELETE FROM module_verifications WHERE id = :id")
    suspend fun delete(id: Int)

    @Query("DELETE FROM module_verifications WHERE module_id = :moduleId")
    suspend fun deleteByModuleId(moduleId: Int)

    @Query("SELECT COUNT(*) FROM module_verifications")
    suspend fun getCount(): Int

    @Query("DELETE FROM module_verifications")
    suspend fun deleteAll()


    @Query("SELECT * FROM module_verifications WHERE verification_date >= :dateFrom AND verification_date <= :dateTo")
    suspend fun getVerificationsByDateRange(dateFrom: String, dateTo: String): List<VerificationEntity>

    @Query("SELECT * FROM module_verifications WHERE verification_organization LIKE '%' || :organization || '%'")
    suspend fun getVerificationsByOrganization(organization: String): List<VerificationEntity>

    @Query("SELECT DISTINCT verification_organization FROM module_verifications WHERE verification_organization IS NOT NULL")
    suspend fun getAllVerificationOrganizations(): List<String>


    @Query("SELECT * FROM module_verifications WHERE module_id = :moduleId ORDER BY verification_date DESC LIMIT 1")
    suspend fun getLatestVerificationForModule(moduleId: Int): VerificationEntity?
}