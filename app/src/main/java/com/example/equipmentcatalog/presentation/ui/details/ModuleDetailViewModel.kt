package com.example.equipmentcatalog.presentation.ui.details

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.equipmentcatalog.EquipmentCatalogApp
import com.example.equipmentcatalog.data.repository.ModuleRepository
import com.example.equipmentcatalog.data.repository.VerificationRepository
import com.example.equipmentcatalog.domain.model.Module
import com.example.equipmentcatalog.domain.model.UserMove
import com.example.equipmentcatalog.domain.model.Verification
import com.example.equipmentcatalog.utils.NetworkUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class ModuleDetailViewModel(
    private val moduleId: Int,
    private val moduleRepository: ModuleRepository,
    private val verificationRepository: VerificationRepository
) : ViewModel() {

    private val TAG = "ModuleDetailViewModel"

    private val _module = MutableStateFlow<Module?>(null)
    val module: StateFlow<Module?> = _module.asStateFlow()

    private val _moves = MutableStateFlow<List<UserMove>>(emptyList())
    val moves: StateFlow<List<UserMove>> = _moves.asStateFlow()

    private val _verifications = MutableStateFlow<List<Verification>>(emptyList())
    val verifications: StateFlow<List<Verification>> = _verifications.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _moduleImage = MutableStateFlow<Bitmap?>(null)
    val moduleImage: StateFlow<Bitmap?> = _moduleImage.asStateFlow()

    private val _connectionScheme = MutableStateFlow<Bitmap?>(null)
    val connectionScheme: StateFlow<Bitmap?> = _connectionScheme.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var equipmentModelId: Int = 0

    init {
        Log.d(TAG, "ViewModel created with moduleId: $moduleId")
        loadModuleFromCache()
        loadMovesFromCache()
        loadVerificationsFromCache()
        loadImageFromCache()
        loadConnectionSchemeFromCache()

        if (NetworkUtils.isNetworkAvailable(EquipmentCatalogApp.instance)) {
            viewModelScope.launch {
                refreshData()
            }
        } else {
            _errorMessage.value = "Нет подключения к интернету"
        }
    }

    private fun loadModuleFromCache() {
        viewModelScope.launch {
            try {
                val cachedModule = moduleRepository.getModuleById(moduleId).firstOrNull()

                if (cachedModule != null) {
                    Log.d(TAG, "Loaded module from cache: ${cachedModule.name}, ID: ${cachedModule.id}")
                    _module.value = cachedModule
                    equipmentModelId = cachedModule.modelId ?: cachedModule.id
                    Log.d(TAG, "Equipment model ID from cache: $equipmentModelId")
                } else {
                    Log.w(TAG, "No cached module found for ID: $moduleId")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading module from cache", e)
            }
        }
    }

    suspend fun getConnectionScheme(): Bitmap? = loadConnectionSchemeWithCache()

    private suspend fun loadConnectionSchemeWithCache(): Bitmap? = withContext(Dispatchers.IO) {
        val id = if (equipmentModelId > 0) equipmentModelId else moduleId

        val cachedScheme = loadSchemeFromCache(id)
        if (cachedScheme != null) {
            withContext(Dispatchers.Main) {
                _connectionScheme.value = cachedScheme
            }
            return@withContext cachedScheme
        }

        if (NetworkUtils.isNetworkAvailable(EquipmentCatalogApp.instance)) {
            try {
                val scheme = moduleRepository.getConnectionScheme(id)
                if (scheme != null) {
                    saveSchemeToCache(id, scheme)
                    withContext(Dispatchers.Main) {
                        _connectionScheme.value = scheme
                    }
                    return@withContext scheme
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading connection scheme from server", e)
            }
        }

        return@withContext null
    }

    private fun loadMovesFromCache() {
        viewModelScope.launch {
            try {
                val cachedMoves = moduleRepository.getMovesByModuleId(moduleId)
                if (cachedMoves.isNotEmpty()) {
                    _moves.value = cachedMoves
                    Log.d(TAG, "Loaded ${cachedMoves.size} moves from cache")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading moves from cache", e)
            }
        }
    }

    private fun loadVerificationsFromCache() {
        viewModelScope.launch {
            try {
                val cachedVerifications = verificationRepository.getVerificationsByModuleId(moduleId)
                if (cachedVerifications.isNotEmpty()) {
                    _verifications.value = cachedVerifications
                    Log.d(TAG, "Loaded ${cachedVerifications.size} verifications from cache")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading verifications from cache", e)
            }
        }
    }

    private fun loadImageFromCache() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val id = if (equipmentModelId > 0) equipmentModelId else moduleId
                val bitmap = loadImageFromCache(id)
                withContext(Dispatchers.Main) {
                    if (bitmap != null) {
                        _moduleImage.value = bitmap
                        Log.d(TAG, "Image loaded from cache for modelId: $id")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading image from cache", e)
            }
        }
    }

    private fun loadConnectionSchemeFromCache() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val id = if (equipmentModelId > 0) equipmentModelId else moduleId
                val scheme = loadSchemeFromCache(id)
                withContext(Dispatchers.Main) {
                    if (scheme != null) {
                        _connectionScheme.value = scheme
                        Log.d(TAG, "Connection scheme loaded from cache for modelId: $id")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading connection scheme from cache", e)
            }
        }
    }

    fun refreshMoves() {
        viewModelScope.launch {
            loadMoves()
            refreshModuleData()
        }
    }

    private suspend fun loadMoves() {
        if (!NetworkUtils.isNetworkAvailable(EquipmentCatalogApp.instance)) return

        try {
            val movesList = moduleRepository.getMovesByModuleId(moduleId)
            if (movesList.isNotEmpty()) {
                _moves.value = movesList
                Log.d(TAG, "Loaded ${movesList.size} moves from server")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading moves", e)
        }
    }

    private suspend fun saveImageToCache(modelId: Int, bitmap: Bitmap) {
        withContext(Dispatchers.IO) {
            try {
                val context = EquipmentCatalogApp.instance
                val cacheDir = File(context.cacheDir, "module_images")
                if (!cacheDir.exists()) {
                    cacheDir.mkdirs()
                }

                val file = File(cacheDir, "module_$modelId.jpg")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
                }
                Log.d(TAG, "Image saved to cache: ${file.absolutePath}")
            } catch (e: Exception) {
                Log.e(TAG, "Error saving image to cache", e)
            }
        }
    }

    private suspend fun loadImageFromCache(modelId: Int): Bitmap? {
        return withContext(Dispatchers.IO) {
            try {
                val file = File(EquipmentCatalogApp.instance.cacheDir, "module_images/module_$modelId.jpg")
                if (file.exists()) {
                    BitmapFactory.decodeFile(file.absolutePath)
                } else {
                    null
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading image from cache", e)
                null
            }
        }
    }

    private suspend fun saveSchemeToCache(modelId: Int, bitmap: Bitmap) {
        withContext(Dispatchers.IO) {
            try {
                val context = EquipmentCatalogApp.instance
                val cacheDir = File(context.cacheDir, "connection_schemes")
                if (!cacheDir.exists()) {
                    cacheDir.mkdirs()
                }
                val file = File(cacheDir, "scheme_$modelId.jpg")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
                }
                Log.d(TAG, "Scheme saved to cache: ${file.absolutePath}")
            } catch (e: Exception) {
                Log.e(TAG, "Error saving scheme to cache", e)
            }
        }
    }

    private suspend fun loadSchemeFromCache(modelId: Int): Bitmap? {
        return withContext(Dispatchers.IO) {
            try {
                val file = File(EquipmentCatalogApp.instance.cacheDir, "connection_schemes/scheme_$modelId.jpg")
                if (file.exists()) {
                    BitmapFactory.decodeFile(file.absolutePath)
                } else {
                    null
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading scheme from cache", e)
                null
            }
        }
    }

    suspend fun deleteModule(): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val result = moduleRepository.deleteModule(moduleId)
                Log.d(TAG, "Delete module result: $result")
                result
            } catch (e: Exception) {
                Log.e(TAG, "Delete module error", e)
                false
            }
        }
    }

    suspend fun refreshModuleData() {
        if (!NetworkUtils.isNetworkAvailable(EquipmentCatalogApp.instance)) {
            Log.d(TAG, "No internet, using cached data only")
            _errorMessage.value = "Нет подключения к интернету"
            return
        }

        _isLoading.value = true
        _errorMessage.value = null

        try {
            Log.d(TAG, "Refreshing module data for ID: $moduleId")

            val serverModule = moduleRepository.loadModuleFromServer(moduleId)
            if (serverModule != null && serverModule.id == moduleId) {
                _module.value = serverModule
                moduleRepository.updateModule(serverModule)
                equipmentModelId = serverModule.modelId ?: serverModule.id
                Log.d(TAG, "Module loaded: ${serverModule.name}, ID: ${serverModule.id}")
            }

            val idToUse = if (equipmentModelId > 0) equipmentModelId else moduleId
            Log.d(TAG, "Loading image for equipmentModelId: $idToUse")

            val image = moduleRepository.getModelImage(idToUse)
            if (image != null) {
                _moduleImage.value = image
                saveImageToCache(idToUse, image)
                Log.d(TAG, "Image loaded for equipmentModelId: $idToUse")
            }

            val scheme = moduleRepository.getConnectionScheme(idToUse)
            if (scheme != null) {
                _connectionScheme.value = scheme
                saveSchemeToCache(idToUse, scheme)
                Log.d(TAG, "Connection scheme loaded for equipmentModelId: $idToUse")
            }

            val serverVerifications = verificationRepository.loadVerificationsFromServer(moduleId)
            if (serverVerifications.isNotEmpty()) {
                _verifications.value = serverVerifications
                Log.d(TAG, "Loaded ${serverVerifications.size} verifications")
            }

            val serverMoves = moduleRepository.getMovesByModuleId(moduleId)
            if (serverMoves.isNotEmpty()) {
                _moves.value = serverMoves
                Log.d(TAG, "Loaded ${serverMoves.size} moves")
            }

            Log.d(TAG, "Module data refreshed successfully for ID: $moduleId")
            _errorMessage.value = null
        } catch (e: Exception) {
            Log.e(TAG, "Error refreshing module data: ${e.message}", e)
            _errorMessage.value = "Ошибка обновления"
        } finally {
            _isLoading.value = false
        }
    }

    fun refreshData() {
        viewModelScope.launch {
            refreshModuleData()
        }
    }

    fun loadModuleById(forcedId: Int) {
        if (forcedId == moduleId) {
            refreshData()
        }
    }
}