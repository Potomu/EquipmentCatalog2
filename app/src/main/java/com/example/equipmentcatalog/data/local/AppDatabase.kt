package com.example.equipmentcatalog.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.equipmentcatalog.data.local.dao.*
import com.example.equipmentcatalog.data.local.entities.*

@Database(
    entities = [
        ModuleEntity::class,
        VerificationEntity::class,
        UserEntity::class,
        RoleEntity::class,
        ManufacturerEntity::class,
        ModuleTypeEntity::class,
        EquipmentGroupEntity::class,
        LocationEntity::class,
        EquipmentModelEntity::class,
        UserMoveEntity::class,
        PendingModuleEntity::class
    ],
    version = 19,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun moduleDao(): ModuleDao
    abstract fun verificationDao(): VerificationDao
    abstract fun userDao(): UserDao
    abstract fun roleDao(): RoleDao
    abstract fun manufacturerDao(): ManufacturerDao
    abstract fun moduleTypeDao(): ModuleTypeDao
    abstract fun equipmentGroupDao(): EquipmentGroupDao
    abstract fun locationDao(): LocationDao
    abstract fun equipmentModelDao(): EquipmentModelDao
    abstract fun userMoveDao(): UserMoveDao
    abstract fun pendingModuleDao(): PendingModuleDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "equipment_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}