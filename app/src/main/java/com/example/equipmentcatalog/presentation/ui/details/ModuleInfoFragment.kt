package com.example.equipmentcatalog.presentation.ui.details

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.equipmentcatalog.EquipmentCatalogApp
import com.example.equipmentcatalog.databinding.FragmentModuleInfoBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class ModuleInfoFragment : Fragment() {

    private var _binding: FragmentModuleInfoBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: ModuleDetailViewModel
    private var moduleId: Int = -1
    private var isDataDisplayed = false  //Флаг для отслеживания отображения данных

    companion object {
        private const val ARG_MODULE_ID = "module_id"
        private const val TAG = "ModuleInfoFragment"

        fun newInstance(moduleId: Int): ModuleInfoFragment {
            return ModuleInfoFragment().apply {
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
        _binding = FragmentModuleInfoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        moduleId = arguments?.getInt(ARG_MODULE_ID) ?: -1
        Log.d(TAG, "onViewCreated - moduleId: $moduleId")

        val factory = ModuleDetailViewModelFactory(
            moduleId,
            EquipmentCatalogApp.getModuleRepository(),
            EquipmentCatalogApp.getVerificationRepository()
        )
        viewModel = ViewModelProvider(requireParentFragment(), factory)[ModuleDetailViewModel::class.java]

        lifecycleScope.launch {
            viewModel.module.collect { module ->
                if (!isAdded || _binding == null) return@collect

                if (module != null && module.id == moduleId) {
                    Log.d(TAG, "Received correct module: id=${module.id}, name=${module.name}")
                    displayModuleInfo(module)
                    isDataDisplayed = true
                }
            }
        }
    }

    private fun formatDate(dateString: String?): String {
        if (dateString.isNullOrEmpty()) return "Не указана"

        return try {
            val inputFormat = when {
                dateString.contains("-") && dateString.length == 10 -> SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                dateString.contains(".") -> SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
                else -> SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            }
            val date = inputFormat.parse(dateString)
            val outputFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
            outputFormat.format(date)
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing date: $dateString", e)
            dateString
        }
    }

    private fun displayModuleInfo(module: com.example.equipmentcatalog.domain.model.Module) {
        if (!isAdded || _binding == null) return

        Log.d(TAG, "=== DISPLAYING MODULE INFO ===")
        Log.d(TAG, "ID: ${module.id}")
        Log.d(TAG, "Name: ${module.name}")
        Log.d(TAG, "Type: ${module.moduleType}")
        Log.d(TAG, "Manufacturer: ${module.manufacturerName}")
        Log.d(TAG, "Serial: ${module.serialNumber}")

        binding.tvModuleType.text = module.moduleType?.takeIf { it.isNotBlank() } ?: "Не указан"
        binding.tvManufacturer.text = module.manufacturerName?.takeIf { it.isNotBlank() } ?: "Не указан"
        binding.tvEquipmentGroup.text = module.equipmentGroup?.takeIf { it.isNotBlank() } ?: "Не указана"
        binding.tvSerialNumber.text = module.serialNumber.ifEmpty { "Не указан" }
        binding.tvFactoryNumber.text = module.factoryNumber.ifEmpty { "Не указан" }
        binding.tvIdentificationNumber.text = module.identificationNumber?.takeIf { it.isNotBlank() } ?: "Не указан"
        binding.tvOwner.text = module.owner?.takeIf { it.isNotBlank() } ?: "Не указан"

        binding.tvManufacturingDate.text = formatDate(module.manufacturingDate)
        binding.tvVerificationDate.text = formatDate(module.verificationDate)

        binding.tvDescription.text = module.description?.takeIf { it.isNotBlank() } ?: "Нет описания"

        if (!module.websiteLink.isNullOrEmpty()) {
            binding.tvWebsiteLink.visibility = View.VISIBLE
            binding.tvWebsiteLink.text = module.websiteLink
            binding.tvWebsiteLink.setOnClickListener {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(module.websiteLink))
                startActivity(intent)
            }
        } else {
            binding.tvWebsiteLink.visibility = View.GONE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}