package com.example.equipmentcatalog.presentation.ui.menu

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.equipmentcatalog.EquipmentCatalogApp
import com.example.equipmentcatalog.R
import com.example.equipmentcatalog.databinding.FragmentMainMenuBinding
import com.example.equipmentcatalog.presentation.ui.modules.ModuleTypesFragment
import com.example.equipmentcatalog.presentation.MainActivity
import com.example.equipmentcatalog.data.repository.ModuleRepository
import kotlinx.coroutines.launch

class MainMenuFragment : Fragment() {

    private var _binding: FragmentMainMenuBinding? = null
    private val binding get() = _binding!!
    private val TAG = "MainMenuFragment"

    private val moduleRepository: ModuleRepository = EquipmentCatalogApp.getModuleRepository()

    private companion object {
        const val GROUP_MEASURING = "Измерительные системы и модули"
        const val GROUP_PRIMARY = "Первичные преобразователи"
        const val GROUP_PERIPHERAL = "Периферийное оборудование"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMainMenuBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        Log.d(TAG, "onViewCreated")

        (requireActivity() as MainActivity).updateToolbarTitle("Список оборудования")
        (requireActivity() as MainActivity).showBackButton(false)

        setupClickListeners()

        loadMeasuringSystemsData()
        loadPrimaryConvertersData()
        loadPeripheralData()

        lifecycleScope.launch {
            try {
                moduleRepository.loadEquipmentGroupsFromServer()
                moduleRepository.syncModules()
                Log.d(TAG, "Background sync completed")

                // Обновляем данные после синхронизации
                loadMeasuringSystemsData()
                loadPrimaryConvertersData()
                loadPeripheralData()
            } catch (e: Exception) {
                Log.e(TAG, "Error during background sync", e)
            }
        }
    }

    private fun loadMeasuringSystemsData() {
        lifecycleScope.launch {
            try {
                if (!isAdded || _binding == null) return@launch
                Log.d(TAG, "Loading manufacturers for group: $GROUP_MEASURING")
                val manufacturers = moduleRepository.getManufacturersByEquipmentGroup(GROUP_MEASURING)
                val manufacturerNames = manufacturers.map { it.name }
                Log.d(TAG, "Loaded ${manufacturerNames.size} manufacturers: $manufacturerNames")
                addItemsToDropdown(binding.layoutMeasuringDropdown, manufacturerNames, GROUP_MEASURING)
            } catch (e: Exception) {
                Log.e(TAG, "Error loading measuring systems", e)
            }
        }
    }

    private fun loadPrimaryConvertersData() {
        lifecycleScope.launch {
            try {
                if (!isAdded || _binding == null) return@launch
                val manufacturers = moduleRepository.getManufacturersByEquipmentGroup(GROUP_PRIMARY)
                val manufacturerNames = manufacturers.map { it.name }
                Log.d(TAG, "Loaded ${manufacturerNames.size} manufacturers for primary converters")
                addItemsToDropdown(binding.layoutPrimaryDropdown, manufacturerNames, GROUP_PRIMARY)
            } catch (e: Exception) {
                Log.e(TAG, "Error loading primary converters", e)
            }
        }
    }

    private fun loadPeripheralData() {
        lifecycleScope.launch {
            try {
                if (!isAdded || _binding == null) return@launch
                val manufacturers = moduleRepository.getManufacturersByEquipmentGroup(GROUP_PERIPHERAL)
                val manufacturerNames = manufacturers.map { it.name }
                Log.d(TAG, "Loaded ${manufacturerNames.size} manufacturers for peripheral equipment")
                addItemsToDropdown(binding.layoutPeripheralDropdown, manufacturerNames, GROUP_PERIPHERAL)
            } catch (e: Exception) {
                Log.e(TAG, "Error loading peripheral equipment", e)
            }
        }
    }

    private fun addItemsToDropdown(dropdownLayout: LinearLayout, items: List<String>, groupName: String) {
        if (!isAdded || _binding == null) return

        dropdownLayout.removeAllViews()

        if (items.isEmpty()) {
            val emptyText = TextView(requireContext()).apply {
                text = "Нет данных"
                textSize = 16f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.gray))
                setPadding(convertDpToPx(24), convertDpToPx(16), convertDpToPx(24), convertDpToPx(16))
            }
            dropdownLayout.addView(emptyText)
            return
        }

        var isFirst = true

        for (item in items) {
            if (!isFirst) {
                val divider = createDivider()
                dropdownLayout.addView(divider)
            }

            val itemLayout = createMenuItem(item, groupName)
            dropdownLayout.addView(itemLayout)
            isFirst = false
        }
    }

    private fun createDivider(): View {
        return View(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                1
            )
            setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.gray_light))
        }
    }

    private fun createMenuItem(itemName: String, groupName: String): LinearLayout {
        return LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                convertDpToPx(64)
            )
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            isClickable = true
            isFocusable = true

            setOnClickListener {
                Log.d(TAG, "Item selected: $itemName, groupName: $groupName")
                openModuleTypes(itemName, groupName)
                hideAllDropdowns()
            }

            val textView = TextView(requireContext()).apply {
                text = itemName
                textSize = 18f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.gray_dark))
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
                setPadding(convertDpToPx(24), 0, 0, 0)
            }

            val imageView = androidx.appcompat.widget.AppCompatImageView(requireContext()).apply {
                setImageResource(R.drawable.ic_arrow_forward)
                setColorFilter(ContextCompat.getColor(requireContext(), R.color.red))
                layoutParams = LinearLayout.LayoutParams(
                    convertDpToPx(24),
                    convertDpToPx(24)
                ).apply {
                    setMargins(0, 0, convertDpToPx(20), 0)
                }
            }

            addView(textView)
            addView(imageView)
        }
    }

    private fun convertDpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }

    private fun setupClickListeners() {
        binding.cardMeasuringSystems.setOnClickListener {
            toggleDropdown(binding.layoutMeasuringDropdown, binding.ivArrowMeasuring)
        }

        binding.cardPrimaryConverters.setOnClickListener {
            toggleDropdown(binding.layoutPrimaryDropdown, binding.ivArrowPrimary)
        }

        binding.cardPeripheral.setOnClickListener {
            toggleDropdown(binding.layoutPeripheralDropdown, binding.ivArrowPeripheral)
        }
    }

    private fun toggleDropdown(dropdownLayout: View, arrowView: View) {
        if (dropdownLayout.visibility == View.VISIBLE) {
            dropdownLayout.visibility = View.GONE
            arrowView.rotation = 0f
        } else {
            hideAllDropdowns()
            dropdownLayout.visibility = View.VISIBLE
            arrowView.rotation = 180f
        }
    }

    private fun hideAllDropdowns() {
        binding.layoutMeasuringDropdown.visibility = View.GONE
        binding.layoutPrimaryDropdown.visibility = View.GONE
        binding.layoutPeripheralDropdown.visibility = View.GONE
        binding.ivArrowMeasuring.rotation = 0f
        binding.ivArrowPrimary.rotation = 0f
        binding.ivArrowPeripheral.rotation = 0f
    }

    private fun openModuleTypes(manufacturerName: String, groupName: String) {
        try {
            Log.d(TAG, "openModuleTypes - manufacturer: $manufacturerName, group: $groupName")

            val fragment = ModuleTypesFragment.newInstance(manufacturerName, groupName)

            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack("module_types_${manufacturerName}")
                .commit()
        } catch (e: Exception) {
            Log.e(TAG, "Error navigating", e)
            Toast.makeText(requireContext(), "Ошибка навигации: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "onResume")
        if (isAdded && _binding != null) {
            (requireActivity() as MainActivity).updateToolbarTitle("Список оборудования")
            (requireActivity() as MainActivity).showBackButton(false)
            hideAllDropdowns()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        Log.d(TAG, "onDestroyView")
        _binding = null
    }
}