package com.example.equipmentcatalog.presentation

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.equipmentcatalog.domain.model.Module
import com.example.equipmentcatalog.data.local.entities.PendingModuleEntity
import com.example.equipmentcatalog.EquipmentCatalogApp
import com.example.equipmentcatalog.R
import com.example.equipmentcatalog.databinding.ActivityAddModuleBinding
import com.example.equipmentcatalog.data.repository.ProxyModuleRepository
import android.util.Log
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.equipmentcatalog.domain.model.Location
import com.example.equipmentcatalog.domain.model.Manufacturer
import com.example.equipmentcatalog.domain.model.ModuleType
import com.example.equipmentcatalog.domain.model.EquipmentGroup
import kotlinx.coroutines.flow.first
import com.example.equipmentcatalog.utils.TokenManager

class AddModuleActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddModuleBinding
    private lateinit var proxyRepository: ProxyModuleRepository
    private var barcodeValue: String = ""
    private var barcodeType: String = ""

    private lateinit var modelNameAdapter: ArrayAdapter<String>
    private lateinit var manufacturerAdapter: ArrayAdapter<String>
    private lateinit var locationAdapter: ArrayAdapter<String>

    private var locationsList: List<Location> = emptyList()
    private var manufacturersList: List<Manufacturer> = emptyList()
    private var moduleTypesList: List<ModuleType> = emptyList()
    private var equipmentGroupsList: List<EquipmentGroup> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val tokenManager = TokenManager(this)
        val userRole = tokenManager.getUserRole()
        if (userRole != "admin") {
            Toast.makeText(this, "Доступ запрещён. Только для администраторов.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding = ActivityAddModuleBinding.inflate(layoutInflater)
        setContentView(binding.root)

        barcodeValue = intent.getStringExtra("barcode") ?: ""
        barcodeType = intent.getStringExtra("barcode_type") ?: "Неизвестный"

        proxyRepository = ProxyModuleRepository()

        setupToolbar()
        setupAutoCompleteAdapters()

        loadAllReferences()
        loadSuggestions()

        setupDateMasks()
        setupClickListeners()
        autoFillSerialNumber()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Добавление модуля"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    private fun setupAutoCompleteAdapters() {
        modelNameAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, mutableListOf())
        manufacturerAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, mutableListOf())
        locationAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, mutableListOf())

        binding.autoModelName.setAdapter(modelNameAdapter)
        binding.autoManufacturer.setAdapter(manufacturerAdapter)
        binding.autoLocation.setAdapter(locationAdapter)

        binding.autoModuleType.threshold = 1
        binding.autoEquipmentGroup.threshold = 1
        binding.autoLocation.threshold = 1
    }

    private fun autoFillSerialNumber() {
        if (barcodeValue.isNotEmpty()) {
            binding.editSerialNumber.setText(barcodeValue)
        }
    }

    private fun loadAllReferences() {
        lifecycleScope.launch {
            try {
                Log.d("AddModuleActivity", "Loading all references...")

                locationsList = proxyRepository.getLocations()
                val locationNames = locationsList.map { it.locationName }.sorted()
                locationAdapter.clear()
                locationAdapter.addAll(locationNames)

                manufacturersList = proxyRepository.getManufacturers()
                val manufacturerNames = manufacturersList.map { it.name }.sorted()
                manufacturerAdapter.clear()
                manufacturerAdapter.addAll(manufacturerNames)

                moduleTypesList = proxyRepository.getModuleTypes()
                val moduleTypeNames = moduleTypesList.map { it.name }.sorted()
                binding.autoModuleType.setAdapter(ArrayAdapter(this@AddModuleActivity, android.R.layout.simple_dropdown_item_1line, moduleTypeNames))

                equipmentGroupsList = proxyRepository.getEquipmentGroups()
                val equipmentGroupNames = equipmentGroupsList.map { it.name }.sorted()
                binding.autoEquipmentGroup.setAdapter(ArrayAdapter(this@AddModuleActivity, android.R.layout.simple_dropdown_item_1line, equipmentGroupNames))

            } catch (e: Exception) {
                Log.e("AddModuleActivity", "Error loading references", e)
            }
        }
    }

    private fun loadSuggestions() {
        lifecycleScope.launch {
            try {
                val moduleRepository = EquipmentCatalogApp.getModuleRepository()
                val allModules = moduleRepository.getAllModules().first()
                val modelNames = allModules.map { module -> module.name }.distinct().sorted()
                modelNameAdapter.clear()
                modelNameAdapter.addAll(modelNames)
            } catch (e: Exception) {
                Log.e("AddModuleActivity", "Error loading suggestions", e)
            }
        }
    }

    private fun setupDateMasks() {
        setupDateMask(binding.editManufacturingDate)
        setupDateMask(binding.editVerificationDate)
    }

    private fun setupDateMask(editText: com.google.android.material.textfield.TextInputEditText) {
        editText.addTextChangedListener(object : android.text.TextWatcher {
            private var isFormatting = false

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (isFormatting) return
                isFormatting = true

                val clean = s?.toString()?.replace(Regex("[^\\d]"), "") ?: ""

                val formatted = when {
                    clean.length <= 2 -> clean
                    clean.length <= 4 -> "${clean.substring(0, 2)}.${clean.substring(2)}"
                    else -> {
                        val day = clean.substring(0, 2)
                        val month = clean.substring(2, 4)
                        val year = if (clean.length >= 8) clean.substring(4, 8) else clean.substring(4)
                        "$day.$month.$year"
                    }
                }

                if (formatted != s.toString()) {
                    editText.setText(formatted)
                    editText.setSelection(formatted.length)
                }

                isFormatting = false
            }

            override fun afterTextChanged(s: android.text.Editable?) {}
        })
    }

    private fun convertToServerDateFormat(dateString: String): String? {
        if (dateString.isBlank()) return null
        val parts = dateString.split(".")
        if (parts.size == 3) {
            val day = parts[0].padStart(2, '0')
            val month = parts[1].padStart(2, '0')
            val year = parts[2]
            return "$year-$month-$day"
        }
        return null
    }

    private fun setupClickListeners() {
        binding.buttonSave.setOnClickListener {
            saveModule()
        }

        binding.buttonCancel.setOnClickListener {
            setResult(Activity.RESULT_CANCELED)
            finish()
        }
    }

    private fun saveModule() {
        Log.d("AddModuleActivity", "=== SAVE MODULE STARTED ===")

        val modelName = binding.autoModelName.text.toString().trim()
        if (modelName.isEmpty()) {
            binding.autoModelName.error = "Введите название модели"
            return
        }

        val serialNumber = binding.editSerialNumber.text.toString().trim()
        if (serialNumber.isEmpty()) {
            binding.editSerialNumber.error = "Введите серийный номер"
            return
        }

        val manufacturingDate = convertToServerDateFormat(binding.editManufacturingDate.text.toString().trim())
        val verificationDate = convertToServerDateFormat(binding.editVerificationDate.text.toString().trim())

        lifecycleScope.launch {
            try {
                binding.progressBar.visibility = View.VISIBLE
                binding.buttonSave.isEnabled = false

                val tempId = -(System.currentTimeMillis() % 10000000).toInt()
                Log.d("AddModuleActivity", "Generated temp ID: $tempId")

                val manufacturerName = binding.autoManufacturer.text.toString().trim().ifEmpty { null }
                val moduleTypeName = binding.autoModuleType.text.toString().trim().ifEmpty { null }
                val equipmentGroupName = binding.autoEquipmentGroup.text.toString().trim().ifEmpty { null }
                val locationName = binding.autoLocation.text.toString().trim().ifEmpty { null }

                val manufacturerId = if (!manufacturerName.isNullOrEmpty()) {
                    manufacturersList.find { it.name == manufacturerName }?.id
                } else null

                val moduleTypeId = if (!moduleTypeName.isNullOrEmpty()) {
                    moduleTypesList.find { it.name == moduleTypeName }?.id
                } else null

                val equipmentGroupId = if (!equipmentGroupName.isNullOrEmpty()) {
                    equipmentGroupsList.find { it.name == equipmentGroupName }?.id
                } else null

                val locationId = if (!locationName.isNullOrEmpty()) {
                    locationsList.find { it.locationName == locationName }?.id
                } else null

                val tempModule = Module(
                    id = tempId,
                    modelId = null,  // ← добавить (временно null)
                    moduleType = moduleTypeName,
                    name = modelName,
                    serialNumber = serialNumber,
                    factoryNumber = binding.editFactoryNumber.text.toString().trim(),
                    identificationNumber = binding.editIdentificationNumber.text.toString().trim(),
                    owner = binding.editOwner.text.toString().trim(),
                    manufacturerName = manufacturerName,
                    equipmentGroup = equipmentGroupName,
                    manufacturingDate = manufacturingDate,
                    verificationDate = verificationDate,
                    description = binding.editDescription.text.toString().trim(),
                    comments = null,
                    websiteLink = binding.editWebsiteLink.text.toString().trim(),
                    location = locationName,
                    currentLocation = locationName
                )

                val moduleRepository = EquipmentCatalogApp.getModuleRepository()

                // 1. Сохраняем в локальную БД
                moduleRepository.insertModule(tempModule)

                // 2. Сохраняем в pending_modules
                val pendingModule = PendingModuleEntity(
                    modelName = modelName,
                    serialNumber = serialNumber,
                    manufacturerName = manufacturerName,
                    moduleTypeName = moduleTypeName,
                    equipmentGroupName = equipmentGroupName,
                    locationName = locationName,
                    locationId = locationId,
                    factoryNumber = binding.editFactoryNumber.text.toString().trim(),
                    identificationNumber = binding.editIdentificationNumber.text.toString().trim(),
                    owner = binding.editOwner.text.toString().trim(),
                    manufacturingDate = manufacturingDate,
                    verificationDate = verificationDate,
                    description = binding.editDescription.text.toString().trim(),
                    websiteLink = binding.editWebsiteLink.text.toString().trim(),
                    createdAt = System.currentTimeMillis(),
                    manufacturerId = manufacturerId,
                    moduleTypeId = moduleTypeId,
                    equipmentGroupId = equipmentGroupId,
                    modelId = null  // ← добавить
                )

                moduleRepository.saveModuleOffline(pendingModule)

                Toast.makeText(
                    this@AddModuleActivity,
                    "Модуль будет добавлен после синхронизации с сервером",
                    Toast.LENGTH_LONG
                ).show()

                setResult(Activity.RESULT_OK)
                finish()

                // 3. Фоновая синхронизация
                GlobalScope.launch(Dispatchers.IO) {
                    try {
                        Log.d("AddModuleActivity", "Background sync started...")

                        val modelId = proxyRepository.getOrCreateEquipmentModel(
                            name = modelName,
                            manufacturerId = manufacturerId,
                            moduleTypeId = moduleTypeId,
                            equipmentGroupId = equipmentGroupId,
                            description = binding.editDescription.text.toString().trim(),
                            websiteLink = binding.editWebsiteLink.text.toString().trim()
                        )

                        if (modelId != null) {
                            val success = proxyRepository.createModule(
                                modelId = modelId,
                                serialNumber = serialNumber,
                                factoryNumber = binding.editFactoryNumber.text.toString().trim(),
                                identificationNumber = binding.editIdentificationNumber.text.toString().trim(),
                                owner = binding.editOwner.text.toString().trim(),
                                manufacturingDate = manufacturingDate,
                                verificationDate = verificationDate,
                                locationId = locationId
                            )

                            if (success) {
                                Log.d("AddModuleActivity", "✅ Module synced to server! New ID: $modelId")

                                val updatedModule = Module(
                                    id = modelId,
                                    modelId = modelId,  // ← добавить
                                    moduleType = moduleTypeName,
                                    name = modelName,
                                    serialNumber = serialNumber,
                                    factoryNumber = binding.editFactoryNumber.text.toString().trim(),
                                    identificationNumber = binding.editIdentificationNumber.text.toString().trim(),
                                    owner = binding.editOwner.text.toString().trim(),
                                    manufacturerName = manufacturerName,
                                    equipmentGroup = equipmentGroupName,
                                    manufacturingDate = manufacturingDate,
                                    verificationDate = verificationDate,
                                    description = binding.editDescription.text.toString().trim(),
                                    comments = null,
                                    websiteLink = binding.editWebsiteLink.text.toString().trim(),
                                    location = locationName,
                                    currentLocation = locationName
                                )
                                moduleRepository.updateModule(updatedModule)
                                moduleRepository.deletePendingModuleById(pendingModule.id)
                            }
                        }
                    } catch (e: Exception) {
                        Log.e("AddModuleActivity", "Background sync failed", e)
                    }
                }

            } catch (e: Exception) {
                Log.e("AddModuleActivity", "Error saving module", e)
                Toast.makeText(this@AddModuleActivity, "Ошибка сохранения", Toast.LENGTH_SHORT).show()
            } finally {
                binding.progressBar.visibility = View.GONE
                binding.buttonSave.isEnabled = true
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}