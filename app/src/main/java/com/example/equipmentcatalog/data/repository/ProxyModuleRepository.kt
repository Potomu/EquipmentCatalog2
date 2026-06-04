package com.example.equipmentcatalog.data.repository

import android.util.Log
import com.example.equipmentcatalog.data.remote.api.ProxyRetrofitClient
import com.example.equipmentcatalog.domain.model.Module
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.equipmentcatalog.data.dto.*
import com.example.equipmentcatalog.EquipmentCatalogApp
import com.example.equipmentcatalog.utils.NetworkUtils
import android.util.Base64
import com.example.equipmentcatalog.domain.model.*
import com.example.equipmentcatalog.domain.model.Manufacturer
import com.example.equipmentcatalog.domain.model.UniqueModel
import com.example.equipmentcatalog.domain.model.ModuleTypeGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ProxyModuleRepository {

    private val api = ProxyRetrofitClient.proxyApi
    private val TAG = "ProxyModuleRepository"

    suspend fun getManufacturers(): List<Manufacturer> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Getting manufacturers from proxy...")
            val response = api.getManufacturers()

            if (response.isSuccessful && response.body() != null) {
                val manufacturers = response.body()!!.map { dto ->
                    Manufacturer(
                        id = dto.id,
                        name = dto.name
                    )
                }
                Log.d(TAG, "Got ${manufacturers.size} manufacturers")
                return@withContext manufacturers
            } else {
                Log.e(TAG, "Failed to get manufacturers: ${response.code()}")
                return@withContext emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting manufacturers: ${e.message}", e)
            return@withContext emptyList()
        }
    }

    suspend fun getAllModels(): List<EquipmentModel> = withContext(Dispatchers.IO) {
        try {
            val response = api.getAllEquipmentModels()
            if (response.isSuccessful && response.body() != null) {
                return@withContext response.body()!!.map { dto ->
                    EquipmentModel(
                        id = dto.id,
                        name = dto.name,
                        moduleTypeId = dto.moduleTypeId,
                        manufacturerId = dto.manufacturerId,
                        equipmentGroupId = dto.equipmentGroupId,
                        description = dto.description,
                        websiteLink = dto.websiteLink,
                        image = null,
                        connectionScheme = null,
                        createdAt = dto.createdAt
                    )
                }
            }
            emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "Error getting all models: ${e.message}", e)
            emptyList()
        }
    }

    /**
     * Получение или создание equipment_model
     */
    suspend fun getOrCreateEquipmentModel(
        name: String,
        manufacturerId: Int?,
        moduleTypeId: Int?,
        equipmentGroupId: Int?,
        description: String,
        websiteLink: String
    ): Int? = withContext(Dispatchers.IO) {
        try {
            val existing = api.searchEquipmentModelByName(name)
            if (existing.isSuccessful && existing.body() != null) {
                return@withContext existing.body()!!.id
            }

            val request = EquipmentModelCreateRequest(
                name = name,
                manufacturerId = manufacturerId,
                moduleTypeId = moduleTypeId,
                equipmentGroupId = equipmentGroupId,
                description = description.ifEmpty { null },
                websiteLink = websiteLink.ifEmpty { null }
            )

            val response = api.createEquipmentModel(request)

            if (response.isSuccessful && response.body() != null) {
                return@withContext response.body()!!["id"] as? Int
            }
            null
        } catch (e: Exception) {
            Log.e(TAG, "Error creating equipment model: ${e.message}", e)
            null
        }
    }

    suspend fun isServerReachable(): Boolean = withContext(Dispatchers.IO) {
        try {
            val response = api.healthCheck()
            val isHealthy = response.isSuccessful && response.body()?.status == "OK"
            Log.d(TAG, "Server health check: ${if (isHealthy) "OK" else "Failed"}")
            return@withContext isHealthy
        } catch (e: Exception) {
            Log.e(TAG, "Server health check error: ${e.message}")
            return@withContext false
        }
    }

    /**
     * Создание экземпляра модуля
     */
    suspend fun createModule(
        modelId: Int,
        serialNumber: String,
        factoryNumber: String,
        identificationNumber: String,
        owner: String,
        manufacturingDate: String?,
        verificationDate: String?,
        locationId: Int?
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "=== CREATE MODULE ===")
            Log.d(TAG, "modelId: $modelId")
            Log.d(TAG, "serialNumber: $serialNumber")
            Log.d(TAG, "factoryNumber: $factoryNumber")
            Log.d(TAG, "identificationNumber: $identificationNumber")
            Log.d(TAG, "owner: $owner")
            Log.d(TAG, "manufacturingDate: $manufacturingDate")
            Log.d(TAG, "verificationDate: $verificationDate")
            Log.d(TAG, "locationId: $locationId")

            val request = ModuleCreateRequest(
                modelId = modelId,
                serialNumber = serialNumber,
                factoryNumber = factoryNumber.ifEmpty { null },
                identificationNumber = identificationNumber.ifEmpty { null },
                owner = owner.ifEmpty { null },
                manufacturingDate = manufacturingDate,
                verificationDate = verificationDate,
                currentLocationId = locationId
            )

            Log.d(TAG, "Request: $request")

            val response = api.createModule(request)

            Log.d(TAG, "Response code: ${response.code()}")

            if (!response.isSuccessful) {
                Log.e(TAG, "Error response: ${response.errorBody()?.string()}")
            }

            return@withContext response.isSuccessful
        } catch (e: Exception) {
            Log.e(TAG, "Error creating module: ${e.message}", e)
            return@withContext false
        }
    }

    /**
     * Удаление модуля
     */
    suspend fun deleteModule(moduleId: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            val response = api.deleteModule(moduleId)
            if (response.isSuccessful) {
                Log.d(TAG, "Module $moduleId deleted successfully")
                return@withContext true
            } else {
                Log.e(TAG, "Failed to delete module: ${response.code()}")
                return@withContext false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting module: ${e.message}", e)
            return@withContext false
        }
    }

    /**
     * Получение списка локаций
     */
    suspend fun getLocations(): List<Location> = withContext(Dispatchers.IO) {
        try {
            val response = api.getLocations()
            if (response.isSuccessful && response.body() != null) {
                return@withContext response.body()!!.map { dto ->
                    Location(
                        id = dto.id,
                        locationName = dto.name,
                        address = dto.address
                    )
                }
            }
            emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "Error getting locations: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun getModulesByManufacturerGrouped(manufacturer: String): List<ModuleTypeGroup> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Getting grouped modules for manufacturer: $manufacturer")
            val modules = getModulesByManufacturer(manufacturer)

            val groupedByType = modules.groupBy { module ->
                module.moduleType ?: "Другие"
            }

            val result = groupedByType.map { (typeName, modules) ->
                ModuleTypeGroup(
                    typeName = typeName,
                    modules = modules.sortedBy { it.name }
                )
            }.sortedBy { it.typeName }

            Log.d(TAG, "Grouped into ${result.size} types")
            result.forEach { group ->
                Log.d(TAG, "  - ${group.typeName}: ${group.modules.size} modules")
            }

            return@withContext result

        } catch (e: Exception) {
            Log.e(TAG, "Error getting grouped modules: ${e.message}", e)
            return@withContext emptyList()
        }
    }

    /**
     * Получение списка типов модулей из БД
     */
    suspend fun getModuleTypes(): List<ModuleType> = withContext(Dispatchers.IO) {
        try {
            val response = api.getModuleTypes()
            if (response.isSuccessful && response.body() != null) {
                return@withContext response.body()!!.map { dto ->
                    ModuleType(
                        id = dto.id,
                        name = dto.name
                    )
                }
            }
            emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "Error getting module types: ${e.message}", e)
            emptyList()
        }
    }

    /**
     * Получение списка групп оборудования из БД
     */
    suspend fun getEquipmentGroups(): List<EquipmentGroup> = withContext(Dispatchers.IO) {
        try {
            val response = api.getEquipmentGroups()
            if (response.isSuccessful && response.body() != null) {
                return@withContext response.body()!!.map { dto ->
                    EquipmentGroup(
                        id = dto.id,
                        name = dto.name
                    )
                }
            }
            emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "Error getting equipment groups: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun getUniqueModelsByType(moduleType: String): List<UniqueModel> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Getting unique models for type: $moduleType")

            val allModules = getModulesByType(moduleType)

            val groupedByName = allModules.groupBy { it.name }

            val uniqueModels = groupedByName.map { (name, modules) ->
                val firstModule = modules.first()
                Log.d(TAG, "Model: ${firstModule.name}, description: ${firstModule.description}")
                UniqueModel(
                    id = firstModule.id,
                    name = name,
                    moduleType = firstModule.moduleType ?: moduleType,
                    manufacturerName = firstModule.manufacturerName ?: "",
                    description = firstModule.description,
                    websiteLink = firstModule.websiteLink,
                    instanceCount = modules.size
                )
            }.sortedBy { it.name }

            return@withContext uniqueModels
        } catch (e: Exception) {
            Log.e(TAG, "Error getting unique models by type: ${e.message}", e)
            return@withContext emptyList()
        }
    }

    suspend fun getModulesByModelName(modelName: String): List<Module> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Getting instances for model: $modelName")

            val response = api.getModules(null)
            if (response.isSuccessful && response.body() != null) {
                val allModules = response.body()!!.map { dto ->
                    Module(
                        id = dto.id,
                        modelId = dto.id,  // ← добавить
                        name = dto.name,
                        serialNumber = dto.serialNumber ?: "",
                        factoryNumber = dto.factoryNumber ?: "",
                        identificationNumber = dto.identificationNumber,
                        moduleType = dto.moduleType,
                        manufacturerName = dto.manufacturerName,
                        equipmentGroup = dto.equipmentGroup,
                        owner = dto.owner,
                        manufacturingDate = dto.manufacturingDate,
                        verificationDate = dto.verificationDate,
                        description = dto.description,
                        websiteLink = dto.websiteLink,
                        currentLocation = dto.currentLocation ?: dto.location
                    )
                }
                val instances = allModules.filter { it.name == modelName }
                Log.d(TAG, "Found ${instances.size} instances of $modelName")
                instances.forEach { instance ->
                    Log.d(TAG, "   - ${instance.serialNumber} : ${instance.currentLocation}")
                }
                return@withContext instances
            }
            emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "Error getting modules by model name: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun getAllModules(): List<Module> = withContext(Dispatchers.IO) {
        try {
            val response = api.getModules(null)
            if (response.isSuccessful && response.body() != null) {
                return@withContext response.body()!!.map { dto ->
                    Module(
                        id = dto.id,
                        modelId = dto.id,  // ← добавить
                        name = dto.name,
                        serialNumber = dto.serialNumber ?: "",
                        factoryNumber = dto.factoryNumber ?: "",
                        identificationNumber = dto.identificationNumber,
                        moduleType = dto.moduleType,
                        manufacturerName = dto.manufacturerName,
                        equipmentGroup = dto.equipmentGroup,
                        owner = dto.owner,
                        manufacturingDate = dto.manufacturingDate,
                        verificationDate = dto.verificationDate,
                        description = dto.description,
                        websiteLink = dto.websiteLink,
                        currentLocation = if (!dto.currentLocation.isNullOrEmpty()) dto.currentLocation
                        else if (!dto.location.isNullOrEmpty()) dto.location
                        else null,
                        location = dto.location,
                        comments = dto.comments,
                        image = dto.image
                    )
                }
            }
            emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "Error getting all modules: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun getModulesByManufacturer(manufacturer: String): List<Module> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Getting modules for manufacturer: $manufacturer")
            val response = api.getModules(manufacturer)

            if (response.isSuccessful && response.body() != null) {
                val modules = response.body()!!.map { dto ->
                    Module(
                        id = dto.id,
                        modelId = dto.id,  // ← добавить
                        name = dto.name,
                        serialNumber = dto.serialNumber ?: "",
                        factoryNumber = dto.factoryNumber ?: "",
                        identificationNumber = dto.identificationNumber,
                        moduleType = dto.moduleType,
                        manufacturerName = dto.manufacturerName,
                        equipmentGroup = dto.equipmentGroup,
                        owner = dto.owner,
                        manufacturingDate = dto.manufacturingDate,
                        verificationDate = dto.verificationDate,
                        description = dto.description,
                        websiteLink = dto.websiteLink
                    )
                }
                Log.d(TAG, "Got ${modules.size} modules")
                return@withContext modules
            } else {
                Log.e(TAG, "Failed to get modules: ${response.code()}")
                return@withContext emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting modules: ${e.message}", e)
            return@withContext emptyList()
        }
    }

    suspend fun getModulesByType(moduleType: String): List<Module> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Getting modules by type: $moduleType")

            val response = api.getModules(manufacturer = null)

            if (response.isSuccessful && response.body() != null) {
                val allModules = response.body()!!.map { dto ->
                    Module(
                        id = dto.id,
                        modelId = dto.id,  // ← добавить
                        name = dto.name,
                        serialNumber = dto.serialNumber ?: "",
                        factoryNumber = dto.factoryNumber ?: "",
                        identificationNumber = dto.identificationNumber,
                        moduleType = dto.moduleType,
                        manufacturerName = dto.manufacturerName,
                        equipmentGroup = dto.equipmentGroup,
                        owner = dto.owner,
                        manufacturingDate = dto.manufacturingDate,
                        verificationDate = dto.verificationDate,
                        description = dto.description,
                        websiteLink = dto.websiteLink,
                        currentLocation = dto.currentLocation ?: dto.location,
                        location = dto.location
                    )
                }

                val filtered = allModules.filter { module ->
                    module.moduleType?.equals(moduleType, ignoreCase = true) == true
                }

                Log.d(TAG, "Found ${filtered.size} modules of type $moduleType")
                return@withContext filtered
            } else {
                Log.e(TAG, "Failed to get modules: ${response.code()}")
                return@withContext emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting modules by type: ${e.message}", e)
            return@withContext emptyList()
        }
    }

    suspend fun getModuleById(moduleId: Int): Module? = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Getting module details for ID: $moduleId")
            val response = api.getModuleById(moduleId)

            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!
                Log.d(TAG, "Module received:")
                Log.d(TAG, "Name: ${dto.name}")
                Log.d(TAG, "Factory number: ${dto.factoryNumber}")
                Log.d(TAG, "Identification number: ${dto.identificationNumber}")
                Log.d(TAG, "Owner: ${dto.owner}")

                return@withContext Module(
                    id = dto.id,
                    modelId = dto.id,  // ← добавить
                    name = dto.name,
                    serialNumber = dto.serialNumber ?: "",
                    factoryNumber = dto.factoryNumber ?: "",
                    identificationNumber = dto.identificationNumber,
                    owner = dto.owner ?: "",
                    moduleType = dto.moduleType,
                    manufacturerName = dto.manufacturerName,
                    equipmentGroup = dto.equipmentGroup,
                    manufacturingDate = dto.manufacturingDate,
                    verificationDate = dto.verificationDate,
                    description = dto.description,
                    websiteLink = dto.websiteLink,
                    currentLocation = dto.currentLocation
                )
            } else {
                Log.e(TAG, "Failed to get module: ${response.code()}")
                return@withContext null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting module details: ${e.message}", e)
            return@withContext null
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
            Log.d(TAG, "No image for module $moduleId, code: ${response.code()}")
            return@withContext null
        } catch (e: Exception) {
            Log.e(TAG, "Error getting image: ${e.message}", e)
            return@withContext null
        }
    }

    suspend fun getConnectionScheme(modelId: Int): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val response = api.getConnectionScheme(modelId)
            if (response.isSuccessful && response.body() != null) {
                BitmapFactory.decodeStream(response.body()?.byteStream())
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading connection scheme", e)
            null
        }
    }


    suspend fun getModuleImage(moduleId: Int): Bitmap? = withContext(Dispatchers.IO) {
        // Если нет интернета, не пытаемся загружать
        if (!NetworkUtils.isNetworkAvailable(EquipmentCatalogApp.instance)) {
            Log.d(TAG, "No internet, skipping server request")
            return@withContext null
        }

        try {
            val response = api.getModuleImage(moduleId)
            if (response.isSuccessful && response.body() != null) {
                BitmapFactory.decodeStream(response.body()?.byteStream())
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading module image", e)
            null
        }
    }

    suspend fun healthCheck(): Boolean = withContext(Dispatchers.IO) {
        try {
            val response = api.healthCheck()
            val isHealthy = response.isSuccessful && response.body()?.status == "OK"
            Log.d(TAG, "Health check: ${if (isHealthy) "OK" else "Failed"}")
            return@withContext isHealthy
        } catch (e: Exception) {
            Log.e(TAG, "Health check error: ${e.message}", e)
            return@withContext false
        }
    }
}