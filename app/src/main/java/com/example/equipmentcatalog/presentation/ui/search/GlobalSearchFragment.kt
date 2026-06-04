package com.example.equipmentcatalog.presentation.ui.search

import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.equipmentcatalog.EquipmentCatalogApp
import com.example.equipmentcatalog.R
import com.example.equipmentcatalog.databinding.FragmentGlobalSearchBinding
import com.example.equipmentcatalog.domain.model.Module
import com.example.equipmentcatalog.presentation.MainActivity
import com.example.equipmentcatalog.presentation.ui.details.ModuleDetailFragment
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class GlobalSearchFragment : Fragment() {

    private var _binding: FragmentGlobalSearchBinding? = null
    private val binding get() = _binding!!
    private val TAG = "GlobalSearchFragment"

    private lateinit var viewModel: GlobalSearchViewModel
    private lateinit var adapter: SearchModuleAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGlobalSearchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        Log.d(TAG, "onViewCreated")

        viewModel = ViewModelProvider(
            this,
            GlobalSearchViewModel.Factory(EquipmentCatalogApp.getModuleRepository())
        )[GlobalSearchViewModel::class.java]

        setupRecyclerView()
        setupSearch()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                viewModel.searchResults.collectLatest { modules ->
                    Log.d(TAG, "Search results updated: ${modules.size} items")
                    adapter.submitList(modules)
                    updateEmptyState(modules)
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                viewModel.isLoading.collectLatest { isLoading ->
                    binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
                }
            }
        }

        binding.searchEditText.requestFocus()
        showKeyboardWithDelay()
    }

    private fun setupRecyclerView() {
        adapter = SearchModuleAdapter { module ->
            Log.d(TAG, "Module clicked: ${module.name}, ID: ${module.id}")
            openModuleDetails(module)
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter
    }

    private fun setupSearch() {
        binding.searchEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString()?.trim() ?: ""
                Log.d(TAG, "Search text changed: '$query'")
                // Поиск происходит в локальной БД (оффлайн)
                viewModel.searchModules(query)
                binding.buttonClear.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        binding.searchEditText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard()
                true
            } else {
                false
            }
        }

        binding.buttonClear.setOnClickListener {
            binding.searchEditText.text?.clear()
            viewModel.clearSearch()
        }
    }

    private fun showKeyboardWithDelay() {
        showKeyboard()
        binding.searchEditText.postDelayed({
            if (isAdded && _binding != null) showKeyboard()
        }, 200)
        binding.searchEditText.postDelayed({
            if (isAdded && _binding != null) showKeyboard()
        }, 500)
    }

    private fun updateEmptyState(modules: List<Module>) {
        if (!isAdded || _binding == null) return

        if (modules.isEmpty()) {
            val query = binding.searchEditText.text.toString().trim()
            if (query.isEmpty()) {
                binding.emptyStateText.visibility = View.VISIBLE
                binding.recyclerView.visibility = View.GONE
                binding.emptyStateText.text = "Введите поисковый запрос"
            } else {
                binding.emptyStateText.visibility = View.VISIBLE
                binding.recyclerView.visibility = View.GONE
                binding.emptyStateText.text = "Ничего не найдено"
            }
        } else {
            binding.emptyStateText.visibility = View.GONE
            binding.recyclerView.visibility = View.VISIBLE
        }
    }

    private fun openModuleDetails(module: Module) {
        try {
            val fragment = ModuleDetailFragment.newInstance(module.id)
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack("search")
                .commit()
        } catch (e: Exception) {
            Log.e(TAG, "Error opening module details", e)
        }
    }

    private fun showKeyboard() {
        try {
            val imm = requireActivity().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showSoftInput(binding.searchEditText, InputMethodManager.SHOW_IMPLICIT)
        } catch (e: Exception) {
            Log.e(TAG, "Error showing keyboard", e)
        }
    }

    private fun hideKeyboard() {
        val imm = requireActivity().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.searchEditText.windowToken, 0)
    }

    override fun onResume() {
        super.onResume()
        if (isAdded && _binding != null) {
            (requireActivity() as MainActivity).showBackButton(true)
            binding.searchEditText.requestFocus()
            showKeyboardWithDelay()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}