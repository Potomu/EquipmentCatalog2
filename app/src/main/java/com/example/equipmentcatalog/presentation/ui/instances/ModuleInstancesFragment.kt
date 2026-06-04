package com.example.equipmentcatalog.presentation.ui.instances

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.app.Dialog
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Toast
import kotlinx.coroutines.withContext
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.equipmentcatalog.EquipmentCatalogApp
import com.example.equipmentcatalog.R
import com.example.equipmentcatalog.databinding.BottomSheetFiltersBinding
import com.example.equipmentcatalog.databinding.FragmentModulesListBinding
import com.example.equipmentcatalog.data.repository.ProxyModuleRepository
import com.example.equipmentcatalog.domain.model.Module
import com.example.equipmentcatalog.domain.model.ModuleFilters
import com.example.equipmentcatalog.domain.model.FilterOptions
import com.example.equipmentcatalog.presentation.MainActivity
import com.example.equipmentcatalog.presentation.ui.details.ModuleDetailFragment
import com.example.equipmentcatalog.presentation.ui.modules.ModuleInstanceAdapter
import com.example.equipmentcatalog.utils.NetworkUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

class ModuleInstancesFragment : Fragment() {

    private var _binding: FragmentModulesListBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: ModuleInstanceAdapter
    private lateinit var proxyRepository: ProxyModuleRepository
    private var moduleName: String = ""
    private var moduleType: String = ""
    private var manufacturer: String = ""
    private var moduleDescription: String = ""
    private var instanceId: Int = -1
    private var instances: List<Module> = emptyList()
    private var allInstances: List<Module> = emptyList()
    private var currentFilters: ModuleFilters = ModuleFilters()
    private var isFilterActive = false

    companion object {
        private const val ARG_MODULE_NAME = "module_name"
        private const val ARG_MODULE_TYPE = "module_type"
        private const val ARG_MANUFACTURER = "manufacturer"
        private const val ARG_MODULE_DESCRIPTION = "module_description"
        private const val ARG_INSTANCE_ID = "instance_id"
        private const val ARG_INSTANCES = "instances"
        private const val TAG = "ModuleInstancesFragment"

        fun newInstance(
            moduleName: String,
            moduleType: String,
            manufacturer: String,
            moduleDescription: String,
            instanceId: Int,
            instances: ArrayList<Module>
        ): ModuleInstancesFragment {
            return ModuleInstancesFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_MODULE_NAME, moduleName)
                    putString(ARG_MODULE_TYPE, moduleType)
                    putString(ARG_MANUFACTURER, manufacturer)
                    putString(ARG_MODULE_DESCRIPTION, moduleDescription)
                    putInt(ARG_INSTANCE_ID, instanceId)
                    putParcelableArrayList(ARG_INSTANCES, instances)
                }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentModulesListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        moduleName = arguments?.getString(ARG_MODULE_NAME) ?: ""
        moduleType = arguments?.getString(ARG_MODULE_TYPE) ?: ""
        manufacturer = arguments?.getString(ARG_MANUFACTURER) ?: ""
        moduleDescription = arguments?.getString(ARG_MODULE_DESCRIPTION) ?: ""
        instanceId = arguments?.getInt(ARG_INSTANCE_ID) ?: -1
        instances = arguments?.getParcelableArrayList<Module>(ARG_INSTANCES) ?: emptyList()
        allInstances = instances.toList()

        Log.d(TAG, "=== FRAGMENT CREATED ===")
        Log.d(TAG, "Module name: $moduleName")
        Log.d(TAG, "Instance ID (for image): $instanceId")
        Log.d(TAG, "Instances count: ${instances.size}")

        instances.take(5).forEachIndexed { index, module ->
            Log.d(TAG, "Instance $index: ID=${module.id}, Name=${module.name}, Serial=${module.serialNumber}")
        }

        proxyRepository = ProxyModuleRepository()

        (requireActivity() as MainActivity).updateToolbarTitle(moduleName)
        (requireActivity() as MainActivity).showBackButton(true)

        setupModuleInfoCard()
        setupRecyclerView()
        setupFilterButton()
        setupSwipeRefresh()
        displayInstances()
        loadModuleImage()
    }

    private fun loadModuleImage() {
        if (instanceId == -1) {
            Log.d(TAG, "No instanceId provided, skipping image load")
            return
        }

        if (!isAdded || _binding == null) return

        binding.progressBarImageSmall.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                // 1. Сначала пробуем загрузить из кэша
                var bitmap = loadImageFromCache(instanceId)

                // 2. Если нет в кэше и есть интернет - загружаем с сервера
                if (bitmap == null && NetworkUtils.isNetworkAvailable(requireContext())) {
                    Log.d(TAG, "Loading image from server for instanceId: $instanceId")
                    bitmap = proxyRepository.getModuleImage(instanceId)
                    if (bitmap != null) {
                        saveImageToCache(instanceId, bitmap)
                    }
                }

                if (isAdded && _binding != null && bitmap != null) {
                    binding.ivModuleImageSmall.setImageBitmap(bitmap)
                    binding.progressBarImageSmall.visibility = View.GONE
                    Log.d(TAG, "Image loaded successfully for instanceId: $instanceId")
                } else if (isAdded && _binding != null) {
                    binding.ivModuleImageSmall.setImageResource(R.drawable.ic_no_image)
                    binding.progressBarImageSmall.visibility = View.GONE
                    Log.d(TAG, "No image available for instanceId: $instanceId")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading image: ${e.message}")
                if (isAdded && _binding != null) {
                    binding.ivModuleImageSmall.setImageResource(R.drawable.ic_no_image)
                    binding.progressBarImageSmall.visibility = View.GONE
                }
            }
        }
    }

    private suspend fun saveImageToCache(moduleId: Int, bitmap: Bitmap) {
        withContext(Dispatchers.IO) {
            try {
                val cacheDir = File(requireContext().cacheDir, "module_images")
                if (!cacheDir.exists()) {
                    cacheDir.mkdirs()
                }
                val file = File(cacheDir, "module_$moduleId.jpg")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
                }
                Log.d(TAG, "Image saved to cache: ${file.absolutePath}")
            } catch (e: Exception) {
                Log.e(TAG, "Error saving image to cache", e)
            }
        }
    }

    private suspend fun loadImageFromCache(moduleId: Int): Bitmap? {
        return withContext(Dispatchers.IO) {
            try {
                val file = File(requireContext().cacheDir, "module_images/module_$moduleId.jpg")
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

    private fun setupFilterButton() {
        binding.ivFilter.setOnClickListener {
            openFiltersScreen()
        }
        updateFilterIndicator()
    }

    private fun openFiltersScreen() {
        val dialog = Dialog(requireContext())
        val sheetBinding = BottomSheetFiltersBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        val window = dialog.window
        window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
        window?.setGravity(android.view.Gravity.TOP)
        window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        window?.attributes?.windowAnimations = android.R.style.Animation_Dialog

        lifecycleScope.launch {
            val filterOptions = getFilterOptions()

            setupAutoComplete(sheetBinding.actvFactoryNumber, filterOptions.factoryNumbers, currentFilters.factoryNumber)
            setupAutoComplete(sheetBinding.actvSerialNumber, filterOptions.serialNumbers, currentFilters.serialNumber)
            setupAutoComplete(sheetBinding.actvIdentificationNumber, filterOptions.identificationNumbers, currentFilters.identificationNumber)
            setupAutoComplete(sheetBinding.actvManufacturer, filterOptions.manufacturers, currentFilters.manufacturer)
            setupAutoComplete(sheetBinding.actvLocation, filterOptions.locations, currentFilters.location)
        }

        sheetBinding.btnApply.setOnClickListener {
            val newFilters = ModuleFilters(
                factoryNumber = sheetBinding.actvFactoryNumber.text.toString(),
                serialNumber = sheetBinding.actvSerialNumber.text.toString(),
                identificationNumber = sheetBinding.actvIdentificationNumber.text.toString(),
                moduleName = "",
                moduleType = "",
                manufacturer = sheetBinding.actvManufacturer.text.toString(),
                owner = "",
                location = sheetBinding.actvLocation.text.toString()
            )

            currentFilters = newFilters
            applyFilters()
            dialog.dismiss()
        }

        sheetBinding.btnClear.setOnClickListener {
            currentFilters = ModuleFilters()
            applyFilters()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun setupAutoComplete(
        autoComplete: AutoCompleteTextView,
        items: List<String>,
        selectedValue: String
    ) {
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, items)
        autoComplete.setAdapter(adapter)
        autoComplete.threshold = 1

        val itemHeight = 56.dpToPx()
        val visibleItems = minOf(items.size, 4)
        val dropDownHeight = visibleItems * itemHeight
        autoComplete.dropDownHeight = dropDownHeight

        autoComplete.setOnClickListener {
            val newVisibleItems = minOf(items.size, 4)
            autoComplete.dropDownHeight = newVisibleItems * 56.dpToPx()
            autoComplete.showDropDown()
        }

        autoComplete.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                val newVisibleItems = minOf(items.size, 4)
                autoComplete.dropDownHeight = newVisibleItems * 56.dpToPx()
                autoComplete.showDropDown()
            }
        }

        if (selectedValue.isNotBlank()) {
            autoComplete.setText(selectedValue)
        } else {
            autoComplete.setText("")
        }

        autoComplete.setOnItemClickListener { _, _, position, _ ->
            val selected = adapter.getItem(position) ?: ""
            autoComplete.setText(selected)
            val imm = requireContext().getSystemService(android.app.Activity.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
            imm.hideSoftInputFromWindow(autoComplete.windowToken, 0)
        }
    }

    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()

    private fun applyFilters() {
        val hasActiveFilters = currentFilters.factoryNumber.isNotBlank() ||
                currentFilters.serialNumber.isNotBlank() ||
                currentFilters.identificationNumber.isNotBlank() ||
                currentFilters.manufacturer.isNotBlank() ||
                currentFilters.location.isNotBlank()

        if (!hasActiveFilters) {
            isFilterActive = false
            adapter.submitList(allInstances)
            updateFoundCount(allInstances.size)
            updateEmptyState(allInstances.isNotEmpty())
            updateFilterIndicator()
            return
        }

        isFilterActive = true
        var filtered = allInstances

        if (currentFilters.factoryNumber.isNotBlank()) {
            filtered = filtered.filter { it.factoryNumber.contains(currentFilters.factoryNumber, ignoreCase = true) }
        }
        if (currentFilters.serialNumber.isNotBlank()) {
            filtered = filtered.filter { it.serialNumber.contains(currentFilters.serialNumber, ignoreCase = true) }
        }
        if (currentFilters.identificationNumber.isNotBlank()) {
            filtered = filtered.filter { it.identificationNumber?.contains(currentFilters.identificationNumber, ignoreCase = true) == true }
        }
        if (currentFilters.manufacturer.isNotBlank()) {
            filtered = filtered.filter { it.manufacturerName?.contains(currentFilters.manufacturer, ignoreCase = true) == true }
        }
        if (currentFilters.location.isNotBlank()) {
            filtered = filtered.filter { it.currentLocation?.contains(currentFilters.location, ignoreCase = true) == true }
        }

        adapter.submitList(filtered)
        updateFoundCount(filtered.size)
        updateEmptyState(filtered.isNotEmpty())
        updateFilterIndicator()
    }

    private fun updateFilterIndicator() {
        if (isFilterActive) {
            binding.ivFilter.setImageResource(R.drawable.ic_filter_active)
        } else {
            binding.ivFilter.setImageResource(R.drawable.ic_filter)
        }
    }

    private fun setupModuleInfoCard() {
        binding.cardModuleInfo.visibility = View.VISIBLE

        binding.tvModuleType.text = "Тип: ${moduleType.ifEmpty { "Не указан" }}"
        binding.tvManufacturer.text = "Производитель: ${manufacturer.ifEmpty { "Не указан" }}"
        binding.tvDescription.text = if (moduleDescription.isNotEmpty()) {
            "Описание: ${moduleDescription.take(100)}"
        } else {
            "Описание: Не указано"
        }
    }

    private fun setupRecyclerView() {
        adapter = ModuleInstanceAdapter { module ->
            openModuleDetails(module)
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefreshLayout.setColorSchemeColors(android.graphics.Color.BLACK)

        binding.swipeRefreshLayout.setOnRefreshListener {
            Log.d(TAG, "Pull to refresh triggered")
            refreshInstances()
        }
    }

    private fun refreshInstances() {
        lifecycleScope.launch {
            try {
                Log.d(TAG, "Refreshing instances for model: $moduleName")

                val refreshedInstances = proxyRepository.getModulesByModelName(moduleName)

                if (isAdded && _binding != null) {
                    if (refreshedInstances.isNotEmpty()) {
                        allInstances = refreshedInstances
                        instances = refreshedInstances

                        Log.d(TAG, "Refreshed instances count: ${refreshedInstances.size}")
                        refreshedInstances.take(5).forEachIndexed { index, module ->
                            Log.d(TAG, "Refreshed $index: ID=${module.id}, Name=${module.name}")
                        }

                        if (isFilterActive) {
                            applyFilters()
                        } else {
                            adapter.submitList(refreshedInstances)
                        }

                        updateFoundCount(refreshedInstances.size)
                        updateEmptyState(true)
                        Toast.makeText(requireContext(), "Данные обновлены", Toast.LENGTH_SHORT).show()
                        loadModuleImage()
                    } else {
                        allInstances = emptyList()
                        instances = emptyList()
                        adapter.submitList(emptyList())
                        updateFoundCount(0)
                        updateEmptyState(false)
                        if (_binding != null) {
                            binding.emptyStateText.text = "Нет экземпляров модуля $moduleName"
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Refresh error: ${e.message}", e)
                if (isAdded && _binding != null) {
                    Toast.makeText(requireContext(), "Ошибка обновления: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            } finally {
                if (isAdded && _binding != null) {
                    binding.swipeRefreshLayout.isRefreshing = false
                }
            }
        }
    }

    private fun updateFoundCount(count: Int) {
        if (_binding == null) return
        binding.tvFoundCount.visibility = View.VISIBLE

        val word = when {
            count % 10 == 1 && count % 100 != 11 -> "экземпляр"
            count % 10 in 2..4 && (count % 100 < 10 || count % 100 > 20) -> "экземпляра"
            else -> "экземпляров"
        }
        binding.tvFoundCount.text = "Найдено: $count $word"
    }

    private fun displayInstances() {
        if (instances.isNotEmpty()) {
            adapter.submitList(instances)
            updateFoundCount(instances.size)
            updateEmptyState(true)
        } else {
            updateFoundCount(0)
            updateEmptyState(false)
        }
    }

    private fun updateEmptyState(hasData: Boolean) {
        if (_binding == null) return

        if (hasData) {
            binding.emptyStateText.visibility = View.GONE
            binding.recyclerView.visibility = View.VISIBLE
        } else {
            binding.emptyStateText.visibility = View.VISIBLE
            binding.recyclerView.visibility = View.GONE
            binding.emptyStateText.text = "Не удалось найти модули $moduleName"
        }

        binding.tvFoundCount.visibility = View.VISIBLE
        binding.ivFilter.visibility = View.VISIBLE
    }

    private fun openModuleDetails(module: Module) {
        try {
            if (module.id <= 0) {
                Log.e(TAG, "INVALID MODULE ID: ${module.id}")
                Toast.makeText(requireContext(), "Ошибка: некорректный ID модуля", Toast.LENGTH_SHORT).show()
                return
            }

            Log.d(TAG, "=== OPENING MODULE DETAIL ===")
            Log.d(TAG, "Module ID: ${module.id}")
            Log.d(TAG, "Module name: ${module.name}")
            Log.d(TAG, "Module serial: ${module.serialNumber}")

            if (module.name != moduleName) {
                Log.w(TAG, "Module name mismatch: expected $moduleName, got ${module.name}")
            }

            val fragment = ModuleDetailFragment.newInstance(module.id)

            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack("module_detail_${module.id}")
                .commit()

            Log.d(TAG, "Navigation committed successfully")

        } catch (e: Exception) {
            Log.e(TAG, "Error opening module details", e)
            Toast.makeText(requireContext(), "Ошибка открытия: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private suspend fun getFilterOptions(): FilterOptions {
        return withContext(Dispatchers.IO) {
            val currentModules = allInstances

            FilterOptions(
                factoryNumbers = currentModules.mapNotNull { it.factoryNumber.takeIf { num -> num.isNotBlank() } }.distinct().sorted(),
                serialNumbers = currentModules.mapNotNull { it.serialNumber.takeIf { num -> num.isNotBlank() } }.distinct().sorted(),
                identificationNumbers = currentModules.mapNotNull { it.identificationNumber?.takeIf { num -> num.isNotBlank() } }.distinct().sorted(),
                moduleNames = currentModules.mapNotNull { it.name.takeIf { name -> name.isNotBlank() } }.distinct().sorted(),
                moduleTypes = currentModules.mapNotNull { it.moduleType?.takeIf { type -> type.isNotBlank() } }.distinct().sorted(),
                manufacturers = currentModules.mapNotNull { it.manufacturerName?.takeIf { man -> man.isNotBlank() } }.distinct().sorted(),
                owners = currentModules.mapNotNull { it.owner?.takeIf { owner -> owner.isNotBlank() } }.distinct().sorted(),
                locations = currentModules.mapNotNull { it.currentLocation?.takeIf { loc -> loc.isNotBlank() } }.distinct().sorted()
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun filterInstances(query: String) {
        if (query.isEmpty()) {
            adapter.submitList(allInstances)
            updateFoundCount(allInstances.size)
            updateEmptyState(allInstances.isNotEmpty())
            return
        }

        val filtered = allInstances.filter { module ->
            module.serialNumber.contains(query, ignoreCase = true) ||
                    (module.currentLocation?.contains(query, ignoreCase = true) ?: false) ||
                    module.name.contains(query, ignoreCase = true) ||
                    module.factoryNumber.contains(query, ignoreCase = true) ||
                    (module.identificationNumber?.contains(query, ignoreCase = true) == true)
        }
        adapter.submitList(filtered)
        updateFoundCount(filtered.size)
        updateEmptyState(filtered.isNotEmpty())
    }

    fun onSearchQuery(query: String) {
        filterInstances(query)
    }
}