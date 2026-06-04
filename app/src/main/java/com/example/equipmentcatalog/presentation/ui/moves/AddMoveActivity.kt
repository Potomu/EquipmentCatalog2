package com.example.equipmentcatalog.presentation.ui.moves

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.equipmentcatalog.R
import com.example.equipmentcatalog.data.dto.AddMoveRequest
import com.example.equipmentcatalog.data.remote.api.ProxyRetrofitClient
import com.example.equipmentcatalog.databinding.ActivityAddMoveBinding
import com.example.equipmentcatalog.domain.model.Location
import com.example.equipmentcatalog.utils.TokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException

class AddMoveActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddMoveBinding
    private var moduleId: Int = -1
    private var moduleName: String = ""
    private var currentLocationId: Int? = null
    private var currentLocationName: String? = null
    private lateinit var locationsList: List<Location>

    companion object {
        private const val EXTRA_MODULE_ID = "module_id"
        private const val EXTRA_MODULE_NAME = "module_name"
        private const val EXTRA_CURRENT_LOCATION_ID = "current_location_id"
        private const val EXTRA_CURRENT_LOCATION_NAME = "current_location_name"

        fun newIntent(
            context: android.content.Context,
            moduleId: Int,
            moduleName: String,
            currentLocationId: Int?,
            currentLocationName: String?
        ): Intent {
            return Intent(context, AddMoveActivity::class.java).apply {
                putExtra(EXTRA_MODULE_ID, moduleId)
                putExtra(EXTRA_MODULE_NAME, moduleName)
                putExtra(EXTRA_CURRENT_LOCATION_ID, currentLocationId)
                putExtra(EXTRA_CURRENT_LOCATION_NAME, currentLocationName)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddMoveBinding.inflate(layoutInflater)
        setContentView(binding.root)

        moduleId = intent.getIntExtra(EXTRA_MODULE_ID, -1)
        moduleName = intent.getStringExtra(EXTRA_MODULE_NAME) ?: ""
        currentLocationId = intent.getIntExtra(EXTRA_CURRENT_LOCATION_ID, -1).takeIf { it != -1 }
        currentLocationName = intent.getStringExtra(EXTRA_CURRENT_LOCATION_NAME)

        if (moduleId == -1) {
            Toast.makeText(this, "Ошибка: ID модуля не найден", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupToolbar()
        displayCurrentUser()
        loadLocations()
        setupClickListeners()
        prefillCurrentLocation()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }
        supportActionBar?.title = "Перемещение модуля: $moduleName"
    }

    private fun displayCurrentUser() {
        val tokenManager = TokenManager(this)
        val username = tokenManager.getUsername()
        if (!username.isNullOrEmpty()) {
            binding.tvCurrentUser.text = username
            binding.tvCurrentUser.setTextColor(android.graphics.Color.parseColor("#333333"))
            binding.tvCurrentUser.setBackgroundResource(R.drawable.edit_text_background)
        } else {
            binding.tvCurrentUser.text = "Неизвестный пользователь"
        }
    }

    private fun loadLocations() {
        lifecycleScope.launch {
            try {
                val api = ProxyRetrofitClient.proxyApi
                val response = withContext(Dispatchers.IO) {
                    api.getLocations()
                }

                if (response.isSuccessful && response.body() != null) {
                    locationsList = response.body()!!.map { dto ->
                        Location(
                            id = dto.id,
                            locationName = dto.name,
                            address = dto.address
                        )
                    }

                    setupFromLocationSpinner()
                    setupToLocationSpinner()
                } else {
                    Toast.makeText(this@AddMoveActivity, "Ошибка загрузки локаций", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@AddMoveActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupFromLocationSpinner() {
        val locationNames = locationsList.map { it.locationName }.sorted()
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, locationNames)
        binding.actvFromLocation.setAdapter(adapter)
        binding.actvFromLocation.threshold = 1

        binding.actvFromLocation.isEnabled = true
        binding.actvFromLocation.isFocusable = true
        binding.actvFromLocation.isClickable = true

        // Устанавливаем текущую локацию
        currentLocationName?.let {
            binding.actvFromLocation.setText(it)
        } ?: run {
            binding.actvFromLocation.setText("Не указано")
        }

        binding.actvFromLocation.setOnClickListener {
            binding.actvFromLocation.showDropDown()
        }
    }

    private fun setupToLocationSpinner() {
        val locationNames = locationsList.map { it.locationName }.sorted()
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, locationNames)
        binding.actvToLocation.setAdapter(adapter)
        binding.actvToLocation.threshold = 1

        binding.actvToLocation.isEnabled = true
        binding.actvToLocation.isFocusable = true
        binding.actvToLocation.isClickable = true

        binding.actvToLocation.setOnClickListener {
            binding.actvToLocation.showDropDown()
        }

        binding.actvToLocation.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                binding.actvToLocation.showDropDown()
            }
        }
    }

    private fun prefillCurrentLocation() {
    }

    private fun setupClickListeners() {
        binding.btnSave.setOnClickListener {
            saveMove()
        }

        binding.btnCancel.setOnClickListener {
            finish()
        }
    }

    private fun saveMove() {
        val toLocationName = binding.actvToLocation.text.toString().trim()

        if (toLocationName.isEmpty()) {
            binding.actvToLocation.error = "Выберите новую локацию"
            return
        }

        val toLocation = locationsList.find { it.locationName == toLocationName }
        if (toLocation == null) {
            binding.actvToLocation.error = "Выберите локацию из списка"
            return
        }

        binding.progressBar.visibility = android.view.View.VISIBLE
        binding.btnSave.isEnabled = false

        lifecycleScope.launch {
            try {
                val api = ProxyRetrofitClient.proxyApi

                val request = AddMoveRequest(
                    moduleId = moduleId,
                    fromLocationId = currentLocationId,
                    toLocationId = toLocation.id,
                    comment = binding.etComment.text.toString().trim().ifEmpty { null }
                )

                val response = withContext(Dispatchers.IO) {
                    api.addMove(moduleId, request)
                }

                if (response.isSuccessful) {
                    Toast.makeText(this@AddMoveActivity, "Перемещение добавлено", Toast.LENGTH_SHORT).show()
                    setResult(Activity.RESULT_OK)
                    finish()
                } else {
                    val errorMsg = response.errorBody()?.string() ?: "Ошибка: ${response.code()}"
                    Toast.makeText(this@AddMoveActivity, errorMsg, Toast.LENGTH_LONG).show()
                }
            } catch (e: HttpException) {
                Toast.makeText(this@AddMoveActivity, "Ошибка сервера: ${e.code()}", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(this@AddMoveActivity, "Ошибка: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                binding.progressBar.visibility = android.view.View.GONE
                binding.btnSave.isEnabled = true
            }
        }
    }
}