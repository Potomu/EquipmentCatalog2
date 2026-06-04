package com.example.equipmentcatalog.presentation.ui.modules

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.equipmentcatalog.EquipmentCatalogApp
import com.example.equipmentcatalog.R
import com.example.equipmentcatalog.databinding.FragmentModulesListBinding
import com.example.equipmentcatalog.domain.model.Module
import com.example.equipmentcatalog.domain.model.ModuleTableItem
import com.example.equipmentcatalog.presentation.ui.details.ModuleDetailFragment
import com.example.equipmentcatalog.presentation.MainActivity
import kotlinx.coroutines.launch

class ModulesListFragment : Fragment() {

    private var _binding: FragmentModulesListBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: ModulesViewModel
    private lateinit var adapter: ModulesTableAdapter
    private var currentFilterValue: String = ""
    private var currentFilterType: String = ""

    companion object {
        private const val ARG_FILTER_VALUE = "filter_value"
        private const val ARG_FILTER_TYPE = "filter_type"
        private const val TAG = "ModulesListFragment"

        fun newInstance(filterValue: String, filterType: String = "manufacturer"): ModulesListFragment {
            return ModulesListFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_FILTER_VALUE, filterValue)
                    putString(ARG_FILTER_TYPE, filterType)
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

        currentFilterValue = arguments?.getString(ARG_FILTER_VALUE) ?: ""
        currentFilterType = arguments?.getString(ARG_FILTER_TYPE) ?: "manufacturer"

        Log.d(TAG, "Filter: $currentFilterType = $currentFilterValue")

        val app = requireActivity().application as EquipmentCatalogApp
        viewModel = ViewModelProvider(this, app.viewModelFactory)[ModulesViewModel::class.java]

        setupRecyclerView()
        setupSwipeRefresh()
        observeViewModel()

        when (currentFilterType) {
            "type" -> {
                viewModel.loadModulesByType(currentFilterValue)
                updateActivityToolbar(currentFilterValue)
            }
            else -> {
                viewModel.loadModulesByManufacturer(currentFilterValue)
                updateActivityToolbar("Список оборудования: $currentFilterValue")
            }
        }

        (requireActivity() as? MainActivity)?.showBackButton(true)
    }

    fun onSearchQuery(query: String) {
        viewModel.setSearchQuery(query)
    }

    private fun setupRecyclerView() {
        adapter = ModulesTableAdapter { tableItem ->
            Log.d(TAG, "Table item clicked: ${tableItem.name}")
            if (tableItem.originalModules.isNotEmpty()) {
                openModuleDetails(tableItem.originalModules.first())
            }
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefreshLayout.setColorSchemeColors(android.graphics.Color.BLACK)

        binding.swipeRefreshLayout.setOnRefreshListener {
            Log.d(TAG, "Pull to refresh triggered")

            when (currentFilterType) {
                "type" -> viewModel.refreshModulesByType(currentFilterValue)
                else -> viewModel.refreshModulesByManufacturer(currentFilterValue)
            }
        }
    }

    private fun updateDisplay(tableItems: List<ModuleTableItem>, isLoading: Boolean, isRefreshing: Boolean) {
        if (!isAdded || _binding == null) return

        if (binding.swipeRefreshLayout.isRefreshing != isRefreshing) {
            binding.swipeRefreshLayout.isRefreshing = isRefreshing
        }

        if (isLoading && tableItems.isEmpty()) {
            binding.progressBar.isVisible = true
            binding.recyclerView.isVisible = false
            binding.emptyStateText.isVisible = false
            binding.tvFoundCount.isVisible = false
            return
        } else {
            binding.progressBar.isVisible = false
        }

        if (tableItems.isEmpty()) {
            binding.emptyStateText.isVisible = true
            binding.recyclerView.isVisible = false
            binding.tvFoundCount.isVisible = false
            binding.emptyStateText.text = "Нет экземпляров модуля $currentFilterValue"
            return
        }

        binding.emptyStateText.isVisible = false
        binding.recyclerView.isVisible = true
        binding.tvFoundCount.isVisible = true

        val count = tableItems.sumOf { it.count }
        val word = when {
            count % 10 == 1 && count % 100 != 11 -> "модуль"
            count % 10 in 2..4 && (count % 100 < 10 || count % 100 > 20) -> "модуля"
            else -> "модулей"
        }
        binding.tvFoundCount.text = "Найдено: $count $word"
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            viewModel.tableItems.collect { tableItems ->
                if (!isAdded || _binding == null) return@collect
                Log.d(TAG, "tableItems received: ${tableItems.size} items")
                adapter.submitList(tableItems)
                updateDisplay(tableItems, viewModel.isLoading.value, viewModel.isRefreshing.value)
            }
        }

        lifecycleScope.launch {
            viewModel.isLoading.collect { isLoading ->
                if (!isAdded || _binding == null) return@collect
                val currentItems = viewModel.tableItems.value
                if (isLoading && currentItems.isEmpty()) {
                    binding.progressBar.isVisible = true
                    binding.recyclerView.isVisible = false
                } else {
                    binding.progressBar.isVisible = false
                }
            }
        }

        lifecycleScope.launch {
            viewModel.isRefreshing.collect { isRefreshing ->
                if (!isAdded || _binding == null) return@collect
                binding.swipeRefreshLayout.isRefreshing = isRefreshing
                if (!isRefreshing) {
                    Toast.makeText(requireContext(), "Данные обновлены", Toast.LENGTH_SHORT).show()
                }
            }
        }

        lifecycleScope.launch {
            viewModel.errorMessage.collect { error ->
                if (!isAdded || _binding == null) return@collect
                if (error != null && error.isNotEmpty()) {
                    Toast.makeText(requireContext(), error, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun openModuleDetails(module: Module) {
        try {
            val fragment = ModuleDetailFragment.newInstance(module.id)
            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack("module_detail")
                .setReorderingAllowed(true)
                .commit()
        } catch (e: Exception) {
            Log.e(TAG, "Error opening module details", e)
            Toast.makeText(requireContext(), "Ошибка открытия: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onResume() {
        super.onResume()
        if (isAdded) {
            (requireActivity() as? MainActivity)?.showBackButton(true)
        }
    }

    private fun updateActivityToolbar(title: String) {
        if (isAdded) {
            (requireActivity() as? MainActivity)?.updateToolbarTitle(title)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}