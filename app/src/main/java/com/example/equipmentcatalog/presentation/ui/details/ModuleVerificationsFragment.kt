package com.example.equipmentcatalog.presentation.ui.details

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.equipmentcatalog.EquipmentCatalogApp
import com.example.equipmentcatalog.databinding.FragmentModuleVerificationsBinding
import kotlinx.coroutines.launch

class ModuleVerificationsFragment : Fragment() {

    private var _binding: FragmentModuleVerificationsBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: ModuleDetailViewModel
    private lateinit var adapter: VerificationAdapter
    private var moduleId: Int = -1

    companion object {
        private const val ARG_MODULE_ID = "module_id"

        fun newInstance(moduleId: Int): ModuleVerificationsFragment {
            return ModuleVerificationsFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_MODULE_ID, moduleId)
                }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentModuleVerificationsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        moduleId = arguments?.getInt(ARG_MODULE_ID) ?: -1

        // ✅ Получаем ViewModel через ViewModelProvider
        val factory = ModuleDetailViewModelFactory(
            moduleId,
            EquipmentCatalogApp.getModuleRepository(),
            EquipmentCatalogApp.getVerificationRepository()
        )
        viewModel = ViewModelProvider(requireActivity(), factory)[ModuleDetailViewModel::class.java]

        setupRecyclerView()
        observeVerifications()
    }

    private fun setupRecyclerView() {
        adapter = VerificationAdapter()
        binding.rvVerifications.layoutManager = LinearLayoutManager(requireContext())
        binding.rvVerifications.adapter = adapter
    }

    private fun observeVerifications() {
        lifecycleScope.launch {
            viewModel.verifications.collect { verifications ->
                if (verifications.isNotEmpty()) {
                    adapter.submitList(verifications)
                    binding.rvVerifications.visibility = View.VISIBLE
                    binding.tvEmptyVerifications.visibility = View.GONE
                } else {
                    binding.rvVerifications.visibility = View.GONE
                    binding.tvEmptyVerifications.visibility = View.VISIBLE
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}