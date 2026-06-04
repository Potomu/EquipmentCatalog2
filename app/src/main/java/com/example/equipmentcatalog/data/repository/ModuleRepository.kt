package com.example.equipmentcatalog.data.repository

import android.content.Context
import android.util.Log
import com.example.equipmentcatalog.data.local.dao.ModuleDao
import com.example.equipmentcatalog.data.local.entities.ModuleEntity
import com.example.equipmentcatalog.domain.model.Module
import com.google.gson.Gson
import android.net.ConnectivityManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.NetworkCapabilities
import com.example.equipmentcatalog.data.repository.ProxyModuleRepository
import com.example.equipmentcatalog.data.local.dao.*
import com.example.equipmentcatalog.data.local.entities.*
import kotlinx.coroutines.delay
import com.example.equipmentcatalog.domain.model.UserMove
import com.example.equipmentcatalog.data.local.dao.EquipmentModelDao
import com.example.equipmentcatalog.data.local.dao.LocationDao
import com.example.equipmentcatalog.data.local.dao.ManufacturerDao
import com.example.equipmentcatalog.data.local.dao.UserMoveDao
import com.example.equipmentcatalog.data.local.entities.ManufacturerEntity
import com.example.equipmentcatalog.data.dto.ModuleDto
import com.example.equipmentcatalog.data.remote.api.ProxyRetrofitClient
import com.example.equipmentcatalog.domain.model.Manufacturer
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.firstOrNull
import com.example.equipmentcatalog.data.local.dao.PendingModuleDao
import com.example.equipmentcatalog.data.local.entities.PendingModuleEntity

class ModuleRepository(
    private val moduleDao: ModuleDao,
    private val equipmentModelDao: EquipmentModelDao,
    private val locationDao: LocationDao,
    private val manufacturerDao: ManufacturerDao,
    private val userMoveDao: UserMoveDao,
    private val context: Context,
    private val pendingModuleDao: PendingModuleDao,
    private val equipmentGroupDao: EquipmentGroupDao
) {

    private val api get() = ProxyRetrofitClient.proxyApi
    private val TAG = "ModuleRepository"
    private val proxyRepository = ProxyModuleRepository()

    suspend fun saveModuleOffline(pendingModule: PendingModuleEntity): Boolean {
        return try {
            pendingModuleDao.insert(pendingModule)
            Log.d(TAG, "Module saved offline, id: ${pendingModule.id}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error saving offline module", e)
            false
        }
    }

    suspend fun deletePendingModuleById(id: Long) {
        pendingModuleDao.deleteById(id)
    }

    suspend fun syncPendingModules(): Int = withContext(Dispatchers.IO) {
        try {
            val pendingModules = pendingModuleDao.getAllPendingSuspend()

            if (pendingModules.isEmpty()) {
                Log.d(TAG, "No pending modules to sync")
                return@withContext 0
            }

            if (!isServerReachable()) {
                Log.d(TAG, "Server not reachable, will sync later")
                return@withContext 0
            }

            Log.d(TAG, "Server reachable, syncing ${pendingModules.size} modules...")

            var syncedCount = 0
            for (pending in pendingModules) {
                try {
                    val modelId = proxyRepository.getOrCreateEquipmentModel(
                        name = pending.modelName,
                        manufacturerId = pending.manufacturerId,
                        moduleTypeId = pending.moduleTypeId,
                        equipmentGroupId = pending.equipmentGroupId,
                        description = pending.description ?: "",
                        websiteLink = pending.websiteLink ?: ""
                    )

                    if (modelId != null) {
                        val success = proxyRepository.createModule(
                            modelId = modelId,
                            serialNumber = pending.serialNumber,
                            factoryNumber = pending.factoryNumber ?: "",
                            identificationNumber = pending.identificationNumber ?: "",
                            owner = pending.owner ?: "",
                            manufacturingDate = pending.manufacturingDate,
                            verificationDate = pending.verificationDate,
                            locationId = pending.locationId
                        )

                        if (success) {
                            val newModule = Module(
                                id = modelId,
                                modelId = modelId,
                                moduleType = pending.moduleTypeName,
                                name = pending.modelName,
                                serialNumber = pending.serialNumber,
                                factoryNumber = pending.factoryNumber ?: "",
                                identificationNumber = pending.identificationNumber ?: "",
                                owner = pending.owner ?: "",
                                manufacturerName = pending.manufacturerName,
                                equipmentGroup = pending.equipmentGroupName,
                                manufacturingDate = pending.manufacturingDate,
                                verificationDate = pending.verificationDate,
                                description = pending.description ?: "",
                                comments = null,
                                websiteLink = pending.websiteLink ?: "",
                                location = pending.locationName,
                                currentLocation = pending.locationName
                            )
                            insertModule(newModule)
                            pendingModuleDao.deleteById(pending.id)
                            syncedCount++
                            Log.d(TAG, "✅ Synced: ${pending.modelName}")
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error syncing: ${pending.modelName}", e)
                }
            }

            Log.d(TAG, "Sync completed: $syncedCount/${pendingModules.size} modules")
            return@withContext syncedCount
        } catch (e: Exception) {
            Log.e(TAG, "syncPendingModules error", e)
            return@withContext 0
        }
    }

    suspend fun getEquipmentModelByName(name: String): EquipmentModelEntity? {
        return withContext(Dispatchers.IO) {
            try {
                val allModels = equipmentModelDao.getAllModels().first()
                return@withContext allModels.find { it.name == name }
            } catch (e: Exception) {
                Log.e(TAG, "Error getting equipment model by name", e)
                return@withContext null
            }
        }
    }



    suspend fun getConnectionSchemeByModelId(modelId: Int): Bitmap? {
        return withContext(Dispatchers.IO) {
            try {
                val response = api.getConnectionScheme(modelId)
                if (response.isSuccessful && response.body() != null) {
                    val bytes = response.body()!!.bytes()
                    if (bytes.isNotEmpty()) {
                        return@withContext BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    }
                }
                null
            } catch (e: Exception) {
                Log.e(TAG, "Error getting connection scheme by modelId", e)
                null
            }
        }
    }

    suspend fun getConnectionScheme(moduleId: Int): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val module = moduleDao.getModuleById(moduleId).firstOrNull()
            Log.d(TAG, "Module $moduleId has modelId = ${module?.modelId}")
            val modelId = module?.modelId ?: return@withContext null

            Log.d(TAG, "Getting connection scheme for modelId: $modelId")

            val response = api.getConnectionScheme(modelId)
            if (response.isSuccessful && response.body() != null) {
                val bytes = response.body()!!.bytes()
                if (bytes.isNotEmpty()) {
                    return@withContext BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
            }
            Log.d(TAG, "Connection scheme not found for modelId: $modelId")
            null
        } catch (e: Exception) {
            Log.e(TAG, "Error getting connection scheme", e)
            null
        }
    }

    suspend fun isNetworkAvailable(): Boolean = withContext(Dispatchers.IO) {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork
        val capabilities = connectivityManager.getNetworkCapabilities(network)
        return@withContext capabilities != null && (
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                )
    }

    suspend fun getPendingModulesList(): List<PendingModuleEntity> = withContext(Dispatchers.IO) {
        try {
            pendingModuleDao.getAllPendingSuspend()
        } catch (e: Exception) {
            Log.e(TAG, "Error getting pending list", e)
            emptyList()
        }
    }

    suspend fun findBySerialNumber(serialNumber: String): Module? = withContext(Dispatchers.IO) {
        try {
            val entity = moduleDao.findBySerialNumber(serialNumber)
            entity?.let {
                Module(
                    id = it.id,
                    modelId = it.modelId,
                    moduleType = it.moduleType,
                    name = it.name,
                    serialNumber = it.serialNumber ?: "",
                    factoryNumber = it.factoryNumber ?: "",
                    identificationNumber = it.identificationNumber,
                    owner = it.owner,
                    manufacturerName = it.manufacturerName,
                    equipmentGroup = it.equipmentGroup,
                    manufacturingDate = it.manufacturingDate,
                    verificationDate = it.verificationDate,
                    description = it.description,
                    comments = it.comments,
                    websiteLink = it.websiteLink,
                    location = it.location,
                    currentLocation = it.currentLocation
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error finding module by serial number", e)
            null
        }
    }

    suspend fun getPendingModulesCount(): Int = withContext(Dispatchers.IO) {
        try {
            pendingModuleDao.getAllPendingSuspend().size
        } catch (e: Exception) {
            0
        }
    }

    suspend fun loadAllModulesFromServer(): List<Module> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Loading all modules from server...")
            val response = api.getModules(manufacturer = null)
            if (response.isSuccessful && response.body() != null) {
                val moduleDtos = response.body()!!
                Log.d(TAG, "Loaded ${moduleDtos.size} modules from server")

                val modules = moduleDtos.map { dto ->
                    Module(
                        id = dto.id,
                        modelId = dto.id,
                        moduleType = dto.moduleType,
                        name = dto.name,
                        serialNumber = dto.serialNumber ?: "",
                        factoryNumber = dto.factoryNumber ?: "",
                        identificationNumber = dto.identificationNumber,
                        owner = dto.owner,
                        manufacturerName = dto.manufacturerName,
                        equipmentGroup = dto.equipmentGroup,
                        manufacturingDate = dto.manufacturingDate,
                        verificationDate = dto.verificationDate,
                        description = dto.description,
                        comments = dto.comments,
                        websiteLink = dto.websiteLink,
                        location = dto.location,
                        currentLocation = dto.currentLocation
                    )
                }
                saveModulesToDatabase(modules)
                return@withContext modules
            } else {
                Log.e(TAG, "Failed to load modules: ${response.code()}")
                return@withContext emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading modules from server", e)
            return@withContext emptyList()
        }
    }

    suspend fun loadModuleFromServer(moduleId: Int): Module? = withContext(Dispatchers.IO) {
        try {
            val response = api.getModuleById(moduleId)
            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!
                return@withContext Module(
                    id = dto.id,
                    modelId = dto.id,
                    moduleType = dto.moduleType,
                    name = dto.name,
                    serialNumber = dto.serialNumber ?: "",
                    factoryNumber = dto.factoryNumber ?: "",
                    identificationNumber = dto.identificationNumber,
                    owner = dto.owner,
                    manufacturerName = dto.manufacturerName,
                    equipmentGroup = dto.equipmentGroup,
                    manufacturingDate = dto.manufacturingDate,
                    verificationDate = dto.verificationDate,
                    description = dto.description,
                    comments = dto.comments,
                    websiteLink = dto.websiteLink,
                    location = dto.location,
                    currentLocation = dto.currentLocation
                )
            }
            null
        } catch (e: Exception) {
            Log.e(TAG, "Error loading module from server", e)
            null
        }
    }

    suspend fun getModelImage(moduleId: Int): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val response = api.getModuleImage(moduleId)
            if (response.isSuccessful && response.body() != null) {
                val bytes = response.body()!!.bytes()
                if (bytes.isNotEmpty()) {
                    return@withContext BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
            }
            null
        } catch (e: Exception) {
            Log.e(TAG, "Error getting image: ${e.message}", e)
            null
        }
    }

    suspend fun updateModule(module: Module) = withContext(Dispatchers.IO) {
        try {
            val entity = ModuleEntity(
                id = module.id,
                modelId = module.modelId ?: 0,
                moduleType = module.moduleType,
                name = module.name,
                serialNumber = module.serialNumber,
                factoryNumber = module.factoryNumber,
                identificationNumber = module.identificationNumber,
                owner = module.owner,
                manufacturingDate = module.manufacturingDate,
                verificationDate = module.verificationDate,
                description = module.description,
                websiteLink = module.websiteLink,
                image = null,
                comments = module.comments,
                manufacturerName = module.manufacturerName,
                equipmentGroup = module.equipmentGroup,
                connectionScheme = null,
                location = module.location,
                currentLocation = module.currentLocation
            )
            moduleDao.update(entity)
            Log.d(TAG, "Module ${module.id} updated in database")
        } catch (e: Exception) {
            Log.e(TAG, "Error updating module: ${e.message}", e)
        }
    }

    suspend fun syncWithServer(): Boolean = withContext(Dispatchers.IO) {
        try {
            val result = syncModules()
            return@withContext result.isSuccess
        } catch (e: Exception) {
            Log.e(TAG, "syncWithServer error: ${e.message}", e)
            return@withContext false
        }
    }

    suspend fun getMovesByModuleId(moduleId: Int): List<UserMove> = withContext(Dispatchers.IO) {
        try {
            val response = api.getModuleMoves(moduleId)
            if (response.isSuccessful && response.body() != null) {
                return@withContext response.body()!!.map { dto ->
                    UserMove(
                        id = dto.id,
                        moduleId = dto.moduleId,
                        fromLocationId = dto.fromLocationId,
                        toLocationId = dto.toLocationId,
                        fromLocationName = dto.fromLocationName,
                        toLocationName = dto.toLocationName,
                        userId = dto.userId ?: 0,
                        userName = dto.username,
                        moveDate = dto.moveDate,
                        comment = dto.comment
                    )
                }
            }
            emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "Error getting moves", e)
            emptyList()
        }
    }

    suspend fun deleteModule(moduleId: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            val success = proxyRepository.deleteModule(moduleId)
            if (success) {
                moduleDao.deleteById(moduleId)
                Log.d(TAG, "Module $moduleId deleted from local DB")
                return@withContext true
            }
            return@withContext false
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting module: ${e.message}", e)
            return@withContext false
        }
    }

    suspend fun loadModulesByManufacturerFromServer(manufacturer: String): List<Module> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Loading modules for manufacturer: $manufacturer")
            val response = api.getModules(manufacturer = manufacturer)
            if (response.isSuccessful && response.body() != null) {
                val moduleDtos = response.body()!!
                val modules = moduleDtos.map { dto ->
                    Module(
                        id = dto.id,
                        modelId = dto.id,
                        moduleType = dto.moduleType,
                        name = dto.name,
                        serialNumber = dto.serialNumber ?: "",
                        factoryNumber = dto.factoryNumber ?: "",
                        identificationNumber = dto.identificationNumber,
                        owner = dto.owner,
                        manufacturerName = dto.manufacturerName,
                        equipmentGroup = dto.equipmentGroup,
                        manufacturingDate = dto.manufacturingDate,
                        verificationDate = dto.verificationDate,
                        description = dto.description,
                        comments = dto.comments,
                        websiteLink = dto.websiteLink,
                        location = dto.location,
                        currentLocation = dto.currentLocation
                    )
                }
                saveModulesToDatabase(modules)
                return@withContext modules
            } else {
                Log.e(TAG, "Failed to load modules: ${response.code()}")
                return@withContext emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading modules by manufacturer", e)
            return@withContext emptyList()
        }
    }

    suspend fun isServerReachable(): Boolean = withContext(Dispatchers.IO) {
        try {
            proxyRepository.isServerReachable()
        } catch (e: Exception) {
            Log.e(TAG, "Server reachability check failed", e)
            false
        }
    }

    private suspend fun saveModulesToDatabase(modules: List<Module>) = withContext(Dispatchers.IO) {
        try {
            // 1. Производители
            val manufacturersResponse = api.getManufacturers()
            if (manufacturersResponse.isSuccessful && manufacturersResponse.body() != null) {
                val manufacturers = manufacturersResponse.body()!!.map { dto ->
                    ManufacturerEntity(id = dto.id, name = dto.name)
                }
                manufacturerDao.deleteAll()
                manufacturerDao.insertAll(manufacturers)
                Log.d(TAG, "✅ Saved ${manufacturers.size} manufacturers")
            }

            delay(100)

            // 2. Модели оборудования
            val modelsResponse = api.getAllEquipmentModels()
            if (modelsResponse.isSuccessful && modelsResponse.body() != null) {
                val equipmentModels = modelsResponse.body()!!.map { dto ->
                    EquipmentModelEntity(
                        id = dto.id,
                        name = dto.name,
                        manufacturerId = dto.manufacturerId,
                        moduleTypeId = dto.moduleTypeId,
                        equipmentGroupId = dto.equipmentGroupId,
                        description = dto.description,
                        websiteLink = dto.websiteLink,
                        image = dto.image?.toByteArray(),
                        connectionScheme = dto.connectionScheme?.toByteArray(),
                        createdAt = dto.createdAt
                    )
                }
                equipmentModelDao.deleteAll()
                equipmentModelDao.insertAll(equipmentModels)
                Log.d(TAG, "✅ Saved ${equipmentModels.size} equipment models")
            }

            // 2.5. Создаём карту для поиска modelId по имени модели
            val modelsMap = equipmentModelDao.getAllModels().first().associateBy { it.name }
            Log.d(TAG, "Models map size: ${modelsMap.size}")

            // 3. Модули
            val allLocalModules = moduleDao.getAllModules().first()
            val unsyncedModules = allLocalModules.filter { it.id < 0 }
            Log.d(TAG, "Found ${unsyncedModules.size} unsynced modules")

            // Создаём модули с правильным modelId
            val syncedEntities = modules.map { module ->
                // Пытаемся найти модель по имени
                val model = modelsMap[module.name]
                val correctModelId = model?.id ?: module.modelId ?: 0

                if (model != null && model.id != module.modelId) {
                    Log.d(TAG, "🔄 Updating modelId for module '${module.name}': ${module.modelId} -> ${model.id}")
                } else if (model == null) {
                    Log.w(TAG, "⚠️ Model not found for module name: ${module.name}")
                }

                ModuleEntity(
                    id = module.id,
                    modelId = correctModelId,  // ← исправленный modelId
                    moduleType = module.moduleType,
                    name = module.name,
                    serialNumber = module.serialNumber,
                    factoryNumber = module.factoryNumber,
                    identificationNumber = module.identificationNumber,
                    owner = module.owner,
                    manufacturingDate = module.manufacturingDate,
                    verificationDate = module.verificationDate,
                    websiteLink = module.websiteLink,
                    description = module.description,
                    image = null,
                    comments = module.comments,
                    manufacturerName = module.manufacturerName,
                    equipmentGroup = module.equipmentGroup,
                    connectionScheme = null,
                    location = module.location,
                    currentLocation = module.currentLocation
                )
            }

            moduleDao.deleteAllSynced()
            moduleDao.insertAll(syncedEntities)

            unsyncedModules.forEach { pending ->
                moduleDao.insert(pending)
            }

            Log.d(TAG, "✅ Saved ${syncedEntities.size} synced + ${unsyncedModules.size} pending modules")

        } catch (e: Exception) {
            Log.e(TAG, "Error saving modules to database", e)
        }
    }

    fun getModulesFromLocal(): Flow<List<Module>> {
        return moduleDao.getAllModules()
            .map { entities ->
                entities.map { entity ->
                    Module(
                        id = entity.id,
                        modelId = entity.modelId,
                        moduleType = entity.moduleType,
                        name = entity.name,
                        serialNumber = entity.serialNumber ?: "",
                        factoryNumber = entity.factoryNumber ?: "",
                        identificationNumber = entity.identificationNumber,
                        owner = entity.owner,
                        manufacturerName = entity.manufacturerName,
                        equipmentGroup = entity.equipmentGroup,
                        manufacturingDate = entity.manufacturingDate,
                        verificationDate = entity.verificationDate,
                        description = entity.description,
                        comments = entity.comments,
                        websiteLink = entity.websiteLink,
                        location = entity.location,
                        currentLocation = entity.currentLocation
                    )
                }
            }
    }

    private fun getStaticManufacturers(): List<Manufacturer> {
        return listOf(
            Manufacturer(1, "National Instruments"),
            Manufacturer(2, "АО Элистех"),
            Manufacturer(3, "Moxa"),
            Manufacturer(4, "Sea")
        )
    }

    suspend fun getManufacturersFromModules(): List<Manufacturer> = withContext(Dispatchers.IO) {
        try {
            val allModules = moduleDao.getAllModules().first()
            val manufacturersSet = mutableSetOf<String>()
            allModules.forEach { entity ->
                entity.manufacturerName?.let { name ->
                    if (name.isNotBlank()) {
                        manufacturersSet.add(name)
                    }
                }
            }
            val manufacturers = manufacturersSet.mapIndexed { index, name ->
                Manufacturer(index + 1, name)
            }
            Log.d(TAG, "Found ${manufacturers.size} manufacturers from modules")
            return@withContext manufacturers
        } catch (e: Exception) {
            Log.e(TAG, "Error getting manufacturers from modules", e)
            return@withContext getStaticManufacturers()
        }
    }

    suspend fun loadManufacturersFromServer(): List<Manufacturer> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Loading manufacturers from server...")
            val response = api.getManufacturers()
            if (response.isSuccessful && response.body() != null) {
                val manufacturers = response.body()!!.map { dto ->
                    Manufacturer(id = dto.id, name = dto.name)
                }
                saveManufacturers(manufacturers)
                Log.d(TAG, "Loaded ${manufacturers.size} manufacturers from server")
                return@withContext manufacturers
            } else {
                Log.e(TAG, "Failed to load manufacturers: ${response.code()}")
                return@withContext getManufacturersFromModules()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading manufacturers from server", e)
            return@withContext getManufacturersFromModules()
        }
    }

    suspend fun getLocalManufacturers(): List<Manufacturer> = withContext(Dispatchers.IO) {
        try {
            val entities = manufacturerDao.getAllManufacturers().first()
            if (entities.isNotEmpty()) {
                entities.map { Manufacturer(id = it.id, name = it.name) }
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting local manufacturers", e)
            emptyList()
        }
    }

    suspend fun saveManufacturers(manufacturers: List<Manufacturer>) = withContext(Dispatchers.IO) {
        try {
            manufacturerDao.deleteAll()
            val entities = manufacturers.map {
                ManufacturerEntity(id = it.id, name = it.name)
            }
            manufacturerDao.insertAll(entities)
            Log.d(TAG, "Saved ${entities.size} manufacturers to database")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving manufacturers", e)
        }
    }

    suspend fun getManufacturers(): List<Manufacturer> = withContext(Dispatchers.IO) {
        val local = getLocalManufacturers()
        if (local.isNotEmpty()) {
            Log.d(TAG, "Using ${local.size} manufacturers from local DB")
            return@withContext local
        }
        Log.d(TAG, "Local DB empty, loading from server or modules")
        return@withContext loadManufacturersFromServer()
    }

    fun getAllModules(): Flow<List<Module>> {
        return moduleDao.getAllModules()
            .map { entities ->
                entities
                    .filter { it.id > 0 }
                    .map { entity ->
                        Module(
                            id = entity.id,
                            modelId = entity.modelId,
                            moduleType = entity.moduleType,
                            name = entity.name,
                            serialNumber = entity.serialNumber ?: "",
                            factoryNumber = entity.factoryNumber ?: "",
                            identificationNumber = entity.identificationNumber,
                            owner = entity.owner,
                            manufacturerName = entity.manufacturerName,
                            equipmentGroup = entity.equipmentGroup,
                            manufacturingDate = entity.manufacturingDate,
                            verificationDate = entity.verificationDate,
                            description = entity.description,
                            comments = entity.comments,
                            websiteLink = entity.websiteLink,
                            location = entity.location,
                            currentLocation = entity.currentLocation
                        )
                    }
            }
    }

    fun getModuleById(moduleId: Int): Flow<Module?> {
        return moduleDao.getModuleById(moduleId)
            .map { entity ->
                entity?.let {
                    Module(
                        id = it.id,
                        modelId = it.modelId,
                        moduleType = it.moduleType,
                        name = it.name,
                        serialNumber = it.serialNumber ?: "",
                        factoryNumber = it.factoryNumber ?: "",
                        identificationNumber = it.identificationNumber,
                        owner = it.owner,
                        manufacturerName = it.manufacturerName,
                        equipmentGroup = it.equipmentGroup,
                        manufacturingDate = it.manufacturingDate,
                        verificationDate = it.verificationDate,
                        description = it.description,
                        comments = it.comments,
                        websiteLink = it.websiteLink,
                        location = it.location,
                        currentLocation = it.currentLocation
                    )
                }
            }
    }

    suspend fun insertModules(modules: List<Module>) {
        val entities = modules.map { module ->
            ModuleEntity(
                id = module.id,
                modelId = module.modelId ?: 0,
                moduleType = module.moduleType,
                name = module.name,
                serialNumber = module.serialNumber,
                factoryNumber = module.factoryNumber,
                identificationNumber = module.identificationNumber,
                owner = module.owner,
                manufacturingDate = module.manufacturingDate,
                verificationDate = module.verificationDate,
                description = module.description,
                websiteLink = module.websiteLink,
                image = null,
                comments = module.comments,
                manufacturerName = module.manufacturerName,
                equipmentGroup = module.equipmentGroup,
                connectionScheme = null,
                location = module.location,
                currentLocation = module.currentLocation
            )
        }
        Log.d(TAG, "Inserting ${entities.size} modules into database")
        moduleDao.insertAll(entities)
    }

    suspend fun getModuleByIdOnce(moduleId: Int): Module? {
        return moduleDao.getModuleById(moduleId)
            .firstOrNull()
            ?.let { entity ->
                Module(
                    id = entity.id,
                    modelId = entity.modelId,
                    moduleType = entity.moduleType,
                    name = entity.name,
                    serialNumber = entity.serialNumber ?: "",
                    factoryNumber = entity.factoryNumber ?: "",
                    identificationNumber = entity.identificationNumber,
                    owner = entity.owner,
                    manufacturerName = entity.manufacturerName,
                    equipmentGroup = entity.equipmentGroup,
                    manufacturingDate = entity.manufacturingDate,
                    verificationDate = entity.verificationDate,
                    description = entity.description,
                    comments = entity.comments,
                    websiteLink = entity.websiteLink,
                    location = entity.location,
                    currentLocation = entity.currentLocation
                )
            }
    }

    suspend fun insertModule(module: Module) {
        val entity = ModuleEntity(
            id = module.id,
            modelId = module.modelId ?: 0,
            moduleType = module.moduleType,
            name = module.name,
            serialNumber = module.serialNumber,
            factoryNumber = module.factoryNumber,
            identificationNumber = module.identificationNumber,
            owner = module.owner,
            manufacturingDate = module.manufacturingDate,
            verificationDate = module.verificationDate,
            description = module.description,
            websiteLink = module.websiteLink,
            image = null,
            comments = module.comments,
            manufacturerName = module.manufacturerName,
            equipmentGroup = module.equipmentGroup,
            connectionScheme = null,
            location = module.location,
            currentLocation = module.currentLocation
        )
        moduleDao.insert(entity)
    }

    suspend fun getNextId(): Int = withContext(Dispatchers.IO) {
        try {
            val maxId = moduleDao.getMaxId()
            if (maxId == 0) 1 else maxId + 1
        } catch (e: Exception) {
            1
        }
    }

    suspend fun insertModuleWithAutoId(module: Module): Int {
        return withContext(Dispatchers.IO) {
            val nextId = getNextId()
            val moduleWithId = module.copy(id = nextId)
            insertModule(moduleWithId)
            nextId
        }
    }

    suspend fun loadEquipmentGroupsFromServer(): List<EquipmentGroupEntity> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Loading equipment groups from server...")
            val response = api.getEquipmentGroups()
            if (!response.isSuccessful || response.body() == null) {
                Log.e(TAG, "Failed to load groups: ${response.code()}")
                return@withContext emptyList()
            }
            val groups = response.body()!!.map { dto ->
                Log.d(TAG, "Group from server: id=${dto.id}, name=${dto.name}")
                EquipmentGroupEntity(id = dto.id, name = dto.name)
            }
            saveEquipmentGroups(groups)
            Log.d(TAG, "Loaded ${groups.size} groups from server")
            return@withContext groups
        } catch (e: Exception) {
            Log.e(TAG, "Error loading groups from server", e)
            return@withContext emptyList()
        }
    }

    suspend fun saveEquipmentGroups(groups: List<EquipmentGroupEntity>) {
        withContext(Dispatchers.IO) {
            try {
                if (groups.isEmpty()) return@withContext
                equipmentGroupDao.deleteAll()
                equipmentGroupDao.insertAll(groups)
                Log.d(TAG, "Saved ${groups.size} groups to database")
            } catch (e: Exception) {
                Log.e(TAG, "Error saving groups", e)
            }
        }
    }

    suspend fun syncEquipmentGroups(): Boolean = withContext(Dispatchers.IO) {
        try {
            val groups = loadEquipmentGroupsFromServer()
            return@withContext groups.isNotEmpty()
        } catch (e: Exception) {
            Log.e(TAG, "Error syncing equipment groups", e)
            return@withContext false
        }
    }

    suspend fun getEquipmentGroups(): List<EquipmentGroupEntity> = withContext(Dispatchers.IO) {
        try {
            val local = equipmentGroupDao.getAllGroups().first()
            if (local.isNotEmpty()) {
                return@withContext local
            }
            return@withContext loadEquipmentGroupsFromServer()
        } catch (e: Exception) {
            Log.e(TAG, "Error getting groups", e)
            return@withContext emptyList()
        }
    }

    suspend fun getManufacturersByEquipmentGroup(equipmentGroupName: String): List<Manufacturer> = withContext(Dispatchers.IO) {
        try {
            val groups = equipmentGroupDao.getAllGroups().first()
            Log.d(TAG, "All groups in DB: ${groups.map { "${it.name} (id=${it.id})" }}")

            val targetGroup = groups.find { it.name.equals(equipmentGroupName, ignoreCase = true) }

            if (targetGroup == null) {
                Log.e(TAG, "Group not found: $equipmentGroupName")
                Log.d(TAG, "Available groups: ${groups.map { it.name }}")
                return@withContext emptyList()
            }

            Log.d(TAG, "Found target group: ${targetGroup.name} (id=${targetGroup.id})")

            val allModels = equipmentModelDao.getAllModels().first()
            Log.d(TAG, "Total equipment models in DB: ${allModels.size}")

            if (allModels.isEmpty()) {
                Log.w(TAG, "No equipment models found in database")
                return@withContext emptyList()
            }

            val filteredModels = allModels.filter { model ->
                model.equipmentGroupId == targetGroup.id
            }
            Log.d(TAG, "Models for group '${targetGroup.name}': ${filteredModels.size}")

            filteredModels.take(5).forEach { model ->
                Log.d(TAG, "  Model: id=${model.id}, name=${model.name}, manufacturerId=${model.manufacturerId}")
            }

            val manufacturerIds = filteredModels
                .mapNotNull { it.manufacturerId }
                .distinct()

            Log.d(TAG, "Unique manufacturer IDs: $manufacturerIds")

            if (manufacturerIds.isEmpty()) {
                Log.w(TAG, "No manufacturers found for group: $equipmentGroupName")
                return@withContext emptyList()
            }

            val manufacturers = manufacturerDao.getManufacturersByIdsSuspend(manufacturerIds)
            Log.d(TAG, "Found ${manufacturers.size} manufacturers: ${manufacturers.map { it.name }}")

            return@withContext manufacturers.map { Manufacturer(it.id, it.name) }

        } catch (e: Exception) {
            Log.e(TAG, "Error getting manufacturers by equipment group: ${e.message}", e)
            return@withContext emptyList()
        }
    }

    suspend fun getManufacturerNames(): List<String> = withContext(Dispatchers.IO) {
        val manufacturers = getManufacturers()
        return@withContext manufacturers.map { it.name }
    }

    fun searchModules(query: String): Flow<List<Module>> {
        return moduleDao.searchModules(query)
            .map { entities ->
                entities
                    .filter { it.id > 0 }
                    .map { entity ->
                        Module(
                            id = entity.id,
                            modelId = entity.modelId,
                            moduleType = entity.moduleType,
                            name = entity.name,
                            serialNumber = entity.serialNumber ?: "",
                            factoryNumber = entity.factoryNumber ?: "",
                            identificationNumber = entity.identificationNumber,
                            owner = entity.owner,
                            manufacturerName = entity.manufacturerName,
                            equipmentGroup = entity.equipmentGroup,
                            manufacturingDate = entity.manufacturingDate,
                            verificationDate = entity.verificationDate,
                            description = entity.description,
                            comments = entity.comments,
                            websiteLink = entity.websiteLink,
                            location = entity.location,
                            currentLocation = entity.currentLocation
                        )
                    }
            }
    }

    suspend fun findModuleByBarcode(barcode: String): Module? {
        return withContext(Dispatchers.IO) {
            try {
                val entity = moduleDao.findByBarcode(barcode)
                entity?.let {
                    Module(
                        id = it.id,
                        modelId = it.modelId,
                        moduleType = it.moduleType,
                        name = it.name,
                        serialNumber = it.serialNumber ?: "",
                        factoryNumber = it.factoryNumber ?: "",
                        identificationNumber = it.identificationNumber,
                        owner = it.owner,
                        manufacturerName = it.manufacturerName,
                        equipmentGroup = it.equipmentGroup,
                        manufacturingDate = it.manufacturingDate,
                        verificationDate = it.verificationDate,
                        description = it.description,
                        comments = it.comments,
                        websiteLink = it.websiteLink,
                        location = it.location,
                        currentLocation = it.currentLocation
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error finding module by barcode", e)
                null
            }
        }
    }

    suspend fun getCount(): Int {
        return moduleDao.getCount()
    }

    suspend fun initializeFromJson(): Boolean {
        return try {
            val modules = loadModulesFromAssets()
            if (modules.isEmpty()) return false
            moduleDao.deleteAll()
            insertModules(modules)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error during initialization", e)
            false
        }
    }

    suspend fun syncModules(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "=== SYNC MODULES STARTED ===")
            if (!isServerReachable()) {
                Log.d(TAG, "Server not reachable, using cached data")
                return@withContext Result.success(Unit)
            }
            Log.d(TAG, "Server reachable, starting sync...")
            val syncedCount = syncPendingModules()
            Log.d(TAG, "Synced $syncedCount pending modules to server")
            val response = api.getModules(manufacturer = null)
            if (response.isSuccessful && response.body() != null) {
                val modulesFromServer = response.body()!!
                val modules = modulesFromServer.map { dto ->
                    Module(
                        id = dto.id,
                        modelId = dto.id,
                        moduleType = dto.moduleType,
                        name = dto.name,
                        serialNumber = dto.serialNumber ?: "",
                        factoryNumber = dto.factoryNumber ?: "",
                        identificationNumber = dto.identificationNumber,
                        owner = dto.owner,
                        manufacturerName = dto.manufacturerName,
                        equipmentGroup = dto.equipmentGroup,
                        manufacturingDate = dto.manufacturingDate,
                        verificationDate = dto.verificationDate,
                        description = dto.description,
                        comments = dto.comments,
                        websiteLink = dto.websiteLink,
                        location = dto.location,
                        currentLocation = dto.currentLocation
                    )
                }
                saveModulesToDatabase(modules)
                Log.d(TAG, "Synced ${modules.size} modules from server")
                Result.success(Unit)
            } else {
                Result.failure(Exception("Server error: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Sync error: ${e.message}", e)
            Result.failure(e)
        }
    }

    fun getModulesByManufacturerFromLocal(manufacturerName: String): Flow<List<Module>> {
        return moduleDao.getModulesByManufacturer(manufacturerName)
            .map { entities ->
                entities.map { entity ->
                    Module(
                        id = entity.id,
                        modelId = entity.modelId,
                        moduleType = entity.moduleType,
                        name = entity.name,
                        serialNumber = entity.serialNumber ?: "",
                        factoryNumber = entity.factoryNumber ?: "",
                        identificationNumber = entity.identificationNumber,
                        owner = entity.owner,
                        manufacturerName = entity.manufacturerName,
                        equipmentGroup = entity.equipmentGroup,
                        manufacturingDate = entity.manufacturingDate,
                        verificationDate = entity.verificationDate,
                        description = entity.description,
                        comments = entity.comments,
                        websiteLink = entity.websiteLink,
                        location = entity.location,
                        currentLocation = entity.currentLocation ?: entity.location
                    )
                }
            }
    }

    suspend fun refreshModules(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "refreshModules: START")
            if (!isNetworkAvailable()) {
                Log.w(TAG, "No network, cannot refresh")
                return@withContext Result.failure(Exception("No network connection"))
            }
            val response = api.getModules(manufacturer = null)
            if (response.isSuccessful && response.body() != null) {
                val modulesFromServer = response.body()!!
                Log.d(TAG, "refreshModules: Got ${modulesFromServer.size} modules from server")
                val allLocalModules = moduleDao.getAllModules().first()
                val unsyncedModules = allLocalModules.filter { it.id < 0 }
                Log.d(TAG, "Found ${unsyncedModules.size} unsynced modules to preserve")
                val syncedEntities = modulesFromServer.map { dto ->
                    ModuleEntity(
                        id = dto.id,
                        modelId = dto.id,
                        moduleType = dto.moduleType,
                        name = dto.name,
                        serialNumber = dto.serialNumber ?: "",
                        factoryNumber = dto.factoryNumber ?: "",
                        identificationNumber = dto.identificationNumber,
                        owner = dto.owner,
                        manufacturerName = dto.manufacturerName,
                        equipmentGroup = dto.equipmentGroup,
                        manufacturingDate = dto.manufacturingDate,
                        verificationDate = dto.verificationDate,
                        description = dto.description,
                        websiteLink = dto.websiteLink,
                        image = null,
                        comments = dto.comments,
                        connectionScheme = null,
                        location = dto.location,
                        currentLocation = dto.currentLocation
                    )
                }
                moduleDao.deleteAllSynced()
                moduleDao.insertAll(syncedEntities)
                if (unsyncedModules.isNotEmpty()) {
                    Log.d(TAG, "Restoring ${unsyncedModules.size} unsynced modules")
                    unsyncedModules.forEach { pendingModule ->
                        moduleDao.insert(pendingModule)
                    }
                }
                Log.d(TAG, "refreshModules: Saved ${syncedEntities.size} synced + ${unsyncedModules.size} pending modules")
                Result.success(Unit)
            } else {
                Log.e(TAG, "refreshModules failed: ${response.code()}")
                Result.failure(Exception("Server error: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "refreshModules error: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun loadModulesFromAssets(): List<Module> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "=== LOADING MODULES FROM JSON ===")
            val jsonString = context.assets.open("modules.json")
                .bufferedReader()
                .use { it.readText() }
            val listType = object : TypeToken<List<JsonModuleDto>>() {}.type
            val jsonModules = Gson().fromJson<List<JsonModuleDto>>(jsonString, listType)
            val modules = jsonModules.map { dto ->
                Module(
                    id = dto.id,
                    modelId = dto.id,
                    moduleType = dto.moduleType,
                    name = dto.name,
                    serialNumber = dto.serialNumber ?: "",
                    factoryNumber = dto.factoryNumber ?: "",
                    identificationNumber = dto.identificationNumber,
                    owner = dto.owner,
                    manufacturerName = dto.manufacturerName,
                    equipmentGroup = dto.equipmentGroup,
                    manufacturingDate = dto.manufacturingDate,
                    verificationDate = dto.verificationDate,
                    description = dto.description,
                    comments = null,
                    websiteLink = dto.websiteLink,
                    location = null,
                    currentLocation = null
                )
            }
            Log.d(TAG, "Loaded ${modules.size} modules from JSON")
            modules
        } catch (e: Exception) {
            Log.e(TAG, "ERROR loading modules from assets", e)
            emptyList()
        }
    }

    private data class JsonModuleDto(
        @SerializedName("id") val id: Int,
        @SerializedName("module_type") val moduleType: String?,
        @SerializedName("name") val name: String,
        @SerializedName("serial_number") val serialNumber: String?,
        @SerializedName("factory_number") val factoryNumber: String?,
        @SerializedName("identification_number") val identificationNumber: String?,
        @SerializedName("owner") val owner: String?,
        @SerializedName("manufacturing_date") val manufacturingDate: String?,
        @SerializedName("verification_date") val verificationDate: String?,
        @SerializedName("description") val description: String?,
        @SerializedName("website_link") val websiteLink: String?,
        @SerializedName("manufacturer_name") val manufacturerName: String?,
        @SerializedName("equipment_group") val equipmentGroup: String?
    )
}