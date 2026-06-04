package com.example.equipmentcatalog.presentation.ui.modules

import android.app.Dialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Filter
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.equipmentcatalog.EquipmentCatalogApp
import com.example.equipmentcatalog.R
import com.example.equipmentcatalog.databinding.BottomSheetFiltersUniqueBinding
import com.example.equipmentcatalog.databinding.FragmentUniqueModelsBinding
import com.example.equipmentcatalog.domain.model.UniqueModel
import com.example.equipmentcatalog.presentation.MainActivity
import com.example.equipmentcatalog.presentation.ui.instances.ModuleInstancesFragment
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class UniqueModelsFragment : Fragment() {

    private var _binding: FragmentUniqueModelsBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: UniqueModelAdapter
    private var moduleType: String = ""
    private var manufacturerName: String = ""
    private var allModels: List<UniqueModel> = emptyList()
    private var filteredModels: List<UniqueModel> = emptyList()
    private var isFilterActive = false
    private var currentSearchQuery: String = ""

    private val viewModel: ModulesViewModel by viewModels {
        ModulesViewModelFactory(EquipmentCatalogApp.getModuleRepository())
    }

    private var savedModuleName: String = ""
    private var savedManufacturer: String = ""

    companion object {
        private const val ARG_MODULE_TYPE = "module_type"
        private const val ARG_MANUFACTURER_NAME = "manufacturer_name"
        private const val TAG = "UniqueModelsFragment"

        fun newInstance(moduleType: String, manufacturerName: String = ""): UniqueModelsFragment {
            return UniqueModelsFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_MODULE_TYPE, moduleType)
                    putString(ARG_MANUFACTURER_NAME, manufacturerName)
                }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentUniqueModelsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        moduleType = arguments?.getString(ARG_MODULE_TYPE) ?: ""
        manufacturerName = arguments?.getString(ARG_MANUFACTURER_NAME) ?: ""

        Log.d(TAG, "=== onViewCreated ===")
        Log.d(TAG, "moduleType: $moduleType")
        Log.d(TAG, "manufacturerName: $manufacturerName")

        setupRecyclerView()
        setupSwipeRefresh()
        setupFilterButton()
        setupObservers()

        viewModel.loadModulesByType(moduleType)

        (requireActivity() as MainActivity).updateToolbarTitle(moduleType)
        (requireActivity() as MainActivity).showBackButton(true)
    }

    private fun setupObservers() {
        lifecycleScope.launch {
            viewModel.modulesByType.collectLatest { modules ->
                if (!isAdded || _binding == null) return@collectLatest

                Log.d(TAG, "=== setupObservers ===")
                Log.d(TAG, "Received ${modules.size} modules for type: $moduleType")

                val filteredByManufacturer = if (manufacturerName.isNotEmpty()) {
                    modules.filter {
                        it.manufacturerName.equals(manufacturerName, ignoreCase = true)
                    }
                } else {
                    modules
                }

                Log.d(TAG, "After manufacturer filter ($manufacturerName): ${filteredByManufacturer.size} modules")

                if (filteredByManufacturer.isNotEmpty()) {
                    val uniqueModels = filteredByManufacturer.groupBy { it.name }
                        .map { (name, list) ->
                            UniqueModel(
                                id = list.first().id,
                                name = name,
                                moduleType = moduleType,
                                manufacturerName = if (manufacturerName.isNotEmpty()) manufacturerName else (list.first().manufacturerName ?: ""),
                                description = list.first().description,
                                websiteLink = list.first().websiteLink,
                                instanceCount = list.size
                            )
                        }.sortedBy { it.name }

                    allModels = uniqueModels
                    filteredModels = allModels
                    applySearchAndFilter()
                    binding.emptyStateText.visibility = View.GONE
                    binding.recyclerView.isVisible = true
                    Log.d(TAG, "Created ${uniqueModels.size} unique models")
                    uniqueModels.forEach { model ->
                        Log.d(TAG, "  - ${model.name} (${model.instanceCount} instances)")
                    }
                } else {
                    allModels = emptyList()
                    filteredModels = emptyList()
                    adapter.submitList(emptyList())
                    updateFoundCount(0)
                    binding.emptyStateText.text = if (manufacturerName.isNotEmpty()) {
                        "Нет модулей $manufacturerName в категории $moduleType"
                    } else {
                        "Нет модулей в категории $moduleType"
                    }
                    binding.emptyStateText.visibility = View.VISIBLE
                    binding.recyclerView.visibility = View.GONE
                    Log.d(TAG, "No modules found")
                }
                binding.progressBar.isVisible = false
            }
        }

        lifecycleScope.launch {
            viewModel.isLoading.collect { isLoading ->
                if (!isAdded || _binding == null) return@collect
                binding.progressBar.isVisible = isLoading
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
        val sheetBinding = BottomSheetFiltersUniqueBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        val window = dialog.window
        window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
        window?.setGravity(android.view.Gravity.TOP)
        window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        window?.attributes?.windowAnimations = android.R.style.Animation_Dialog

        val uniqueNames = allModels.map { it.name }.distinct().sorted()
        val uniqueManufacturers = allModels.map { it.manufacturerName }.distinct().sorted()

        setupAutoComplete(sheetBinding.actvModuleName, uniqueNames, savedModuleName)
        setupAutoComplete(sheetBinding.actvManufacturer, uniqueManufacturers, savedManufacturer)

        sheetBinding.btnApply.setOnClickListener {
            val moduleName = sheetBinding.actvModuleName.text.toString()
            val manufacturer = sheetBinding.actvManufacturer.text.toString()

            savedModuleName = moduleName
            savedManufacturer = manufacturer

            applyFilters(savedModuleName, savedManufacturer)
            dialog.dismiss()
        }

        sheetBinding.btnClear.setOnClickListener {
            clearFilters()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun setupAutoComplete(
        autoComplete: AutoCompleteTextView,
        items: List<String>,
        selectedValue: String
    ) {
        val originalItems = items.toMutableList()

        val adapter = object : ArrayAdapter<String>(requireContext(), android.R.layout.simple_dropdown_item_1line, originalItems) {
            override fun getFilter(): Filter {
                return object : Filter() {
                    override fun performFiltering(constraint: CharSequence?): FilterResults {
                        val results = FilterResults()
                        val query = constraint?.toString()?.lowercase() ?: ""

                        val filteredList = if (query.isEmpty()) {
                            originalItems
                        } else {
                            originalItems.filter { item ->
                                item.lowercase().contains(query)
                            }
                        }

                        results.values = filteredList
                        results.count = filteredList.size
                        return results
                    }

                    @Suppress("UNCHECKED_CAST")
                    override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                        clear()
                        if (results != null && results.values != null) {
                            val filteredValues = results.values as List<String>
                            addAll(filteredValues)
                        }
                        notifyDataSetChanged()
                    }
                }
            }
        }

        autoComplete.setAdapter(adapter)
        autoComplete.threshold = 1
        autoComplete.dropDownHeight = 200.dpToPx()

        autoComplete.setOnClickListener {
            autoComplete.showDropDown()
        }

        autoComplete.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                autoComplete.showDropDown()
            }
        }

        if (selectedValue.isNotBlank()) {
            autoComplete.setText(selectedValue)
        }

        autoComplete.setOnItemClickListener { _, _, position, _ ->
            val selected = adapter.getItem(position) ?: ""
            autoComplete.setText(selected)
            val imm = requireContext().getSystemService(android.app.Activity.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
            imm.hideSoftInputFromWindow(autoComplete.windowToken, 0)
        }
    }

    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()

    private fun applyFilters(moduleName: String, manufacturer: String) {
        var filtered = allModels

        if (moduleName.isNotEmpty()) {
            filtered = filtered.filter { it.name.contains(moduleName, ignoreCase = true) }
        }
        if (manufacturer.isNotEmpty()) {
            filtered = filtered.filter { it.manufacturerName.contains(manufacturer, ignoreCase = true) }
        }

        filteredModels = filtered
        isFilterActive = moduleName.isNotEmpty() || manufacturer.isNotEmpty()
        applySearchAndFilter()
        updateFilterIndicator()
    }

    private fun clearFilters() {
        filteredModels = allModels
        isFilterActive = false
        savedModuleName = ""
        savedManufacturer = ""
        applySearchAndFilter()
        updateFilterIndicator()
    }

    private fun updateFilterIndicator() {
        if (isFilterActive) {
            binding.ivFilter.setImageResource(R.drawable.ic_filter_active)
        } else {
            binding.ivFilter.setImageResource(R.drawable.ic_filter)
        }
    }

    private fun setupRecyclerView() {
        adapter = UniqueModelAdapter { model ->
            openModuleInstances(model)
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefreshLayout.setColorSchemeColors(android.graphics.Color.BLACK)
        binding.swipeRefreshLayout.setOnRefreshListener {
            refreshData()
        }
    }

    private fun refreshData() {
        if (!isAdded || _binding == null) return

        adapter.submitList(emptyList())
        allModels = emptyList()
        filteredModels = emptyList()

        viewModel.refreshModulesByType(moduleType)

        binding.swipeRefreshLayout.postDelayed({
            if (isAdded && _binding != null) {
                binding.swipeRefreshLayout.isRefreshing = false
            }
        }, 1000)
    }

    private fun applySearchAndFilter() {
        if (!isAdded || _binding == null) return

        var displayList = filteredModels

        if (currentSearchQuery.isNotEmpty()) {
            displayList = displayList.filter { model ->
                model.name.contains(currentSearchQuery, ignoreCase = true) ||
                        model.description?.contains(currentSearchQuery, ignoreCase = true) == true ||
                        model.manufacturerName.contains(currentSearchQuery, ignoreCase = true)
            }
        }

        adapter.submitList(displayList)
        updateFoundCount(displayList.size)
        updateEmptyState(displayList.isNotEmpty())
    }

    private fun updateFoundCount(count: Int) {
        if (!isAdded || _binding == null) return

        binding.tvFoundCount.visibility = View.VISIBLE

        val word = when {
            count % 10 == 1 && count % 100 != 11 -> "модуль"
            count % 10 in 2..4 && (count % 100 < 10 || count % 100 > 20) -> "модуля"
            else -> "модулей"
        }
        binding.tvFoundCount.text = "Найдено: $count $word"
    }

    private fun updateEmptyState(hasData: Boolean) {
        if (!isAdded || _binding == null) return
        if (hasData) {
            binding.emptyStateText.visibility = View.GONE
            binding.recyclerView.visibility = View.VISIBLE
        } else {
            binding.emptyStateText.visibility = View.VISIBLE
            binding.recyclerView.visibility = View.GONE
            binding.emptyStateText.text = if (manufacturerName.isNotEmpty()) {
                "Нет модулей $manufacturerName в категории $moduleType"
            } else {
                "Нет модулей в категории $moduleType"
            }
        }
    }

    private var isNavigating = false

    private fun openModuleInstances(model: UniqueModel) {
        if (isNavigating) return
        isNavigating = true

        Log.d(TAG, "=== OPENING INSTANCES ===")
        Log.d(TAG, "Model name: ${model.name}")
        Log.d(TAG, "Manufacturer: ${model.manufacturerName}")

        val allModules = viewModel.modulesByType.value

        val instances = allModules.filter {
            it.name == model.name &&
                    (manufacturerName.isEmpty() || it.manufacturerName.equals(manufacturerName, ignoreCase = true))
        }

        Log.d(TAG, "Found ${instances.size} instances for model ${model.name}")

        if (instances.isNotEmpty()) {
            val firstInstanceId = instances.first().id

            Log.d(TAG, "First instance ID: $firstInstanceId")

            val fragment = ModuleInstancesFragment.newInstance(
                moduleName = model.name,
                moduleType = model.moduleType,
                manufacturer = model.manufacturerName,
                moduleDescription = model.description ?: "",
                instanceId = firstInstanceId,
                instances = ArrayList(instances)
            )
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack("module_instances_${model.name}")
                .commit()
        } else {
            Log.e(TAG, "No instances found for model: ${model.name}")
            Toast.makeText(requireContext(), "Нет экземпляров для ${model.name}", Toast.LENGTH_SHORT).show()
        }

        lifecycleScope.launch {
            delay(500)
            isNavigating = false
        }
    }

    fun onSearchQuery(query: String) {
        currentSearchQuery = query
        applySearchAndFilter()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}