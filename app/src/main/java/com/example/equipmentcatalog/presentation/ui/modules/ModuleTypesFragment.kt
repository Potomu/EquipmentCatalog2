package com.example.equipmentcatalog.presentation.ui.modules

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.equipmentcatalog.EquipmentCatalogApp
import com.example.equipmentcatalog.R
import com.example.equipmentcatalog.databinding.FragmentModuleTypesBinding
import com.example.equipmentcatalog.domain.model.ModuleTypeGroup
import com.example.equipmentcatalog.presentation.MainActivity
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class ModuleTypesFragment : Fragment() {

    private var _binding: FragmentModuleTypesBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: ModuleTypeTableAdapter
    private var manufacturer: String = ""
    private var groupName: String = ""

    private val viewModel: ModulesViewModel by viewModels {
        ModulesViewModelFactory(EquipmentCatalogApp.getModuleRepository())
    }

    private var allTypeGroups: List<ModuleTypeGroup> = emptyList()
    private var currentSearchQuery: String = ""

    companion object {
        private const val ARG_MANUFACTURER = "manufacturer"
        private const val ARG_GROUP_NAME = "group_name"
        private const val TAG = "ModuleTypesFragment"

        fun newInstance(manufacturer: String, groupName: String = ""): ModuleTypesFragment {
            return ModuleTypesFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_MANUFACTURER, manufacturer)
                    putString(ARG_GROUP_NAME, groupName)
                }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentModuleTypesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        manufacturer = arguments?.getString(ARG_MANUFACTURER) ?: ""
        groupName = arguments?.getString(ARG_GROUP_NAME) ?: ""

        Log.d(TAG, "=== onViewCreated ===")
        Log.d(TAG, "manufacturer: '$manufacturer'")
        Log.d(TAG, "groupName: '$groupName'")

        setupRecyclerView()
        setupSwipeRefresh()
        setupObservers()

        // Загружаем модули для этого производителя
        viewModel.loadModulesByManufacturerIgnoreCase(manufacturer)

        (requireActivity() as MainActivity).updateToolbarTitle(manufacturer)
        (requireActivity() as MainActivity).showBackButton(true)
    }

    private fun setupRecyclerView() {
        adapter = ModuleTypeTableAdapter { typeGroup ->
            openModulesByType(typeGroup.typeName)
        }
        binding.recyclerViewTypes.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerViewTypes.adapter = adapter
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefreshLayout.setColorSchemeColors(android.graphics.Color.BLACK)

        binding.swipeRefreshLayout.setOnRefreshListener {
            Log.d(TAG, "Pull to refresh triggered")
            refreshData()
        }
    }

    private fun setupObservers() {
        // Наблюдатель за модулями производителя
        lifecycleScope.launch {
            viewModel.modulesByManufacturer.collectLatest { modules ->
                if (!isAdded || _binding == null) return@collectLatest

                Log.d(TAG, "Received ${modules.size} modules for manufacturer: $manufacturer")

                if (modules.isNotEmpty()) {
                    // Группируем по типам модулей
                    val groupedByType = modules.groupBy { it.moduleType ?: "Другие" }
                    allTypeGroups = groupedByType.map { (typeName, modulesList) ->
                        ModuleTypeGroup(
                            typeName = typeName,
                            modules = modulesList.sortedBy { it.name }
                        )
                    }.sortedBy { it.typeName }

                    filterTypes(currentSearchQuery)
                    binding.emptyStateText.visibility = View.GONE
                    binding.recyclerViewTypes.visibility = View.VISIBLE
                    Log.d(TAG, "Found ${allTypeGroups.size} module types for $manufacturer")
                    allTypeGroups.forEach {
                        Log.d(TAG, "  - ${it.typeName}: ${it.modules.size} modules")
                    }
                } else {
                    allTypeGroups = emptyList()
                    adapter.submitList(emptyList())
                    binding.emptyStateText.visibility = View.VISIBLE
                    binding.emptyStateText.text = "Нет модулей для производителя $manufacturer"
                    binding.recyclerViewTypes.visibility = View.GONE
                    Log.d(TAG, "No modules found for manufacturer: $manufacturer")
                }
                binding.progressBar.isVisible = false

                binding.swipeRefreshLayout.isRefreshing = false
            }
        }

        // Наблюдатель за загрузкой
        lifecycleScope.launch {
            viewModel.isLoading.collect { isLoading ->
                if (isAdded && _binding != null) {
                    binding.progressBar.isVisible = isLoading
                    // Если загрузка закончилась, останавливаем анимацию
                    if (!isLoading) {
                        binding.swipeRefreshLayout.isRefreshing = false
                    }
                }
            }
        }

        // Наблюдатель за ошибками
        lifecycleScope.launch {
            viewModel.errorMessage.collect { error ->
                if (error != null && isAdded && _binding != null) {
                    Toast.makeText(requireContext(), error, Toast.LENGTH_SHORT).show()
                    binding.swipeRefreshLayout.isRefreshing = false
                }
            }
        }

        // Наблюдатель за состоянием обновления
        lifecycleScope.launch {
            viewModel.isRefreshing.collect { isRefreshing ->
                if (isAdded && _binding != null) {
                    binding.swipeRefreshLayout.isRefreshing = isRefreshing
                }
            }
        }
    }

    private fun refreshData() {
        if (!isAdded || _binding == null) return

        Log.d(TAG, "Refreshing data for manufacturer: $manufacturer")

        // Показываем прогресс
        binding.swipeRefreshLayout.isRefreshing = true

        // Вызываем обновление
        viewModel.refreshModulesByManufacturerIgnoreCase(manufacturer)
    }

    private fun openModulesByType(moduleType: String) {
        try {
            Log.d(TAG, "Opening unique models for type: $moduleType, manufacturer: $manufacturer")

            val fragment = UniqueModelsFragment.newInstance(moduleType, manufacturer)

            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack("unique_models_${moduleType}")
                .commit()
        } catch (e: Exception) {
            Log.e(TAG, "Error navigating", e)
            if (isAdded) {
                Toast.makeText(requireContext(), "Ошибка навигации: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun onSearchQuery(query: String) {
        currentSearchQuery = query
        filterTypes(query)
    }

    private fun filterTypes(query: String) {
        if (query.isEmpty()) {
            adapter.submitList(allTypeGroups)
            return
        }

        val filtered = allTypeGroups.filter { typeGroup ->
            typeGroup.typeName.contains(query, ignoreCase = true)
        }
        adapter.submitList(filtered)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}