package com.example.equipmentcatalog.presentation.ui.details

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.equipmentcatalog.EquipmentCatalogApp
import com.example.equipmentcatalog.R
import com.example.equipmentcatalog.databinding.FragmentModuleMovesBinding
import com.example.equipmentcatalog.presentation.ui.moves.AddMoveActivity
import com.example.equipmentcatalog.utils.TokenManager
import kotlinx.coroutines.launch

class ModuleMovesFragment : Fragment() {

    private var _binding: FragmentModuleMovesBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: ModuleDetailViewModel

    private var moduleId: Int = -1
    private var moduleName: String = ""
    private var currentLocationId: Int? = null
    private var currentLocationName: String? = null
    private lateinit var adapter: MoveAdapter

    companion object {
        private const val REQUEST_ADD_MOVE = 1001
        private const val ARG_MODULE_ID = "module_id"
        private const val ARG_MODULE_NAME = "module_name"
        private const val ARG_CURRENT_LOCATION_ID = "current_location_id"
        private const val ARG_CURRENT_LOCATION_NAME = "current_location_name"

        fun newInstance(
            moduleId: Int,
            moduleName: String,
            currentLocationId: Int?,
            currentLocationName: String?
        ): ModuleMovesFragment {
            return ModuleMovesFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_MODULE_ID, moduleId)
                    putString(ARG_MODULE_NAME, moduleName)
                    putInt(ARG_CURRENT_LOCATION_ID, currentLocationId ?: -1)
                    putString(ARG_CURRENT_LOCATION_NAME, currentLocationName)
                }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentModuleMovesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        moduleId = arguments?.getInt(ARG_MODULE_ID) ?: -1
        moduleName = arguments?.getString(ARG_MODULE_NAME) ?: ""
        currentLocationId = arguments?.getInt(ARG_CURRENT_LOCATION_ID, -1).takeIf { it != -1 }
        currentLocationName = arguments?.getString(ARG_CURRENT_LOCATION_NAME)

        val factory = ModuleDetailViewModelFactory(
            moduleId,
            EquipmentCatalogApp.getModuleRepository(),
            EquipmentCatalogApp.getVerificationRepository()
        )
        viewModel = ViewModelProvider(requireActivity(), factory)[ModuleDetailViewModel::class.java]

        setupRecyclerView()
        observeMoves()
        checkAndShowButton()
        setupClickListeners()
    }

    private fun setupRecyclerView() {
        adapter = MoveAdapter()
        binding.rvMoves.layoutManager = LinearLayoutManager(requireContext())
        binding.rvMoves.adapter = adapter
    }

    private fun observeMoves() {
        lifecycleScope.launch {
            viewModel.moves.collect { moves ->
                if (moves.isNotEmpty()) {
                    adapter.submitList(moves)
                    binding.rvMoves.visibility = View.VISIBLE
                    binding.tvEmptyMoves.visibility = View.GONE
                } else {
                    binding.rvMoves.visibility = View.GONE
                    binding.tvEmptyMoves.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun checkAndShowButton() {
        val tokenManager = TokenManager(requireContext())
        val userRole = tokenManager.getUserRole()
        val canAddMoves = userRole == "admin" || userRole == "user"
        binding.btnAddMove.visibility = if (canAddMoves) View.VISIBLE else View.GONE
    }

    private fun setupClickListeners() {
        binding.btnAddMove.setOnClickListener {
            openAddMoveScreen()
        }
    }

    private fun openAddMoveScreen() {
        val intent = AddMoveActivity.newIntent(
            requireContext(),
            moduleId,
            moduleName,
            currentLocationId,
            currentLocationName
        )
        startActivityForResult(intent, REQUEST_ADD_MOVE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_ADD_MOVE && resultCode == Activity.RESULT_OK) {
            lifecycleScope.launch {
                viewModel.refreshMoves()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}