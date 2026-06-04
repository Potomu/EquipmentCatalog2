package com.example.equipmentcatalog

import android.app.Application
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import com.example.equipmentcatalog.data.local.AppDatabase
import com.example.equipmentcatalog.data.repository.*
import com.example.equipmentcatalog.data.local.dao.*
import com.example.equipmentcatalog.presentation.ViewModelFactory
import com.example.equipmentcatalog.utils.SyncManager
import com.example.equipmentcatalog.utils.TokenManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class EquipmentCatalogApp : Application() {

    companion object {
        lateinit var instance: EquipmentCatalogApp
            private set

        fun getViewModelFactory(): ViewModelFactory = instance.viewModelFactory
        fun getModuleRepository(): ModuleRepository = instance.moduleRepository
        fun getVerificationRepository(): VerificationRepository = instance.verificationRepository
        fun getAuthRepository(): AuthRepository = instance.authRepository
        fun getEquipmentModelRepository(): EquipmentModelRepository = instance.equipmentModelRepository
        fun getLocationRepository(): LocationRepository = instance.locationRepository
    }

    val database: AppDatabase by lazy {
        Log.d("EquipmentCatalogApp", "Initializing database...")
        AppDatabase.getInstance(this)
    }

    val moduleRepository: ModuleRepository by lazy {
        Log.d("EquipmentCatalogApp", "Initializing ModuleRepository...")
        ModuleRepository(
            moduleDao = database.moduleDao(),
            equipmentModelDao = database.equipmentModelDao(),
            locationDao = database.locationDao(),
            manufacturerDao = database.manufacturerDao(),
            userMoveDao = database.userMoveDao(),
            context = this,
            pendingModuleDao = database.pendingModuleDao(),
            equipmentGroupDao = equipmentGroupDao

        )
    }

    private val equipmentGroupDao: EquipmentGroupDao by lazy {
        database.equipmentGroupDao()
    }

    val verificationRepository: VerificationRepository by lazy {
        Log.d("EquipmentCatalogApp", "Initializing VerificationRepository...")
        VerificationRepository(
            verificationDao = database.verificationDao(),
            context = this
        )
    }

    val authRepository: AuthRepository by lazy {
        Log.d("EquipmentCatalogApp", "Initializing AuthRepository...")
        AuthRepository(
            userDao = database.userDao(),
            context = this
        ).also {
            it.initTokenManager()
        }
    }

    val manufacturerRepository: ManufacturerRepository by lazy {
        ManufacturerRepository(database.manufacturerDao())
    }

    val moduleTypeRepository: ModuleTypeRepository by lazy {
        ModuleTypeRepository(database.moduleTypeDao())
    }

    val equipmentGroupRepository: EquipmentGroupRepository by lazy {
        EquipmentGroupRepository(database.equipmentGroupDao())
    }

    val locationRepository: LocationRepository by lazy {
        LocationRepository(database.locationDao())
    }

    val equipmentModelRepository: EquipmentModelRepository by lazy {
        EquipmentModelRepository(
            equipmentModelDao = database.equipmentModelDao(),
            manufacturerDao = database.manufacturerDao(),
            moduleTypeDao = database.moduleTypeDao(),
            equipmentGroupDao = database.equipmentGroupDao()
        )
    }

    val userMoveRepository: UserMoveRepository by lazy {
        UserMoveRepository(database.userMoveDao())
    }

    val viewModelFactory: ViewModelFactory by lazy {
        ViewModelFactory(
            moduleRepository = moduleRepository,
            verificationRepository = verificationRepository,
            authRepository = authRepository,
            equipmentModelRepository = equipmentModelRepository,
            locationRepository = locationRepository
        )
    }

    override fun onCreate() {
        super.onCreate()
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        instance = this

        Log.d("EquipmentCatalogApp", "Application onCreate started")

        val tokenManager = TokenManager(this)
        com.example.equipmentcatalog.data.remote.api.ProxyRetrofitClient.init(tokenManager)

        SyncManager.startPeriodicSync(this)

        authRepository.initTokenManager()

        // Используем корутину с доступом к репозиторию
        CoroutineScope(Dispatchers.IO).launch {
            delay(3000)
            try {
                // Проверяем, что репозиторий инициализирован
                val repo = moduleRepository
                repo.syncModules()
            } catch (e: Exception) {
                Log.e("EquipmentCatalogApp", "Initial sync failed: ${e.message}", e)
            }
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        Log.d("EquipmentCatalogApp", "Application terminating")
    }
}