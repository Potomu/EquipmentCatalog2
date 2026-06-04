package com.example.equipmentcatalog.presentation.ui.details

import android.app.AlertDialog
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.equipmentcatalog.EquipmentCatalogApp
import com.example.equipmentcatalog.R
import com.example.equipmentcatalog.databinding.FragmentModuleDetailBinding
import com.example.equipmentcatalog.presentation.MainActivity
import com.google.android.material.tabs.TabLayoutMediator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class ModuleDetailFragment : Fragment() {

    private var _binding: FragmentModuleDetailBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: ModuleDetailViewModel
    private var moduleId: Int = -1
    private var retryCount = 0
    private val MAX_RETRY = 3
    private var isImagePagerSetup = false

    private val moduleRepository by lazy { EquipmentCatalogApp.getModuleRepository() }
    private val proxyRepository by lazy { com.example.equipmentcatalog.data.repository.ProxyModuleRepository() }

    companion object {
        private const val ARG_MODULE_ID = "module_id"
        private const val TAG = "ModuleDetailFragment"

        fun newInstance(moduleId: Int): ModuleDetailFragment {
            Log.d(TAG, "Creating new instance with moduleId: $moduleId")
            return ModuleDetailFragment().apply {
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
        _binding = FragmentModuleDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        moduleId = arguments?.getInt(ARG_MODULE_ID) ?: -1

        Log.d(TAG, "=== MODULE DETAIL FRAGMENT CREATED ===")
        Log.d(TAG, "Received moduleId from arguments: $moduleId")

        if (moduleId <= 0) {
            Log.e(TAG, "INVALID MODULE ID: $moduleId")
            parentFragmentManager.popBackStack()
            return
        }

        val factory = ModuleDetailViewModelFactory(
            moduleId,
            moduleRepository,
            EquipmentCatalogApp.getVerificationRepository()
        )

        viewModel = ViewModelProvider(this, factory)[ModuleDetailViewModel::class.java]

        setupSwipeRefresh()
        setupViewPager()
        setupObservers()

        checkAdminRoleAndSetupDeleteButton()

        (requireActivity() as? MainActivity)?.updateToolbarTitle("Детали модуля")
        (requireActivity() as? MainActivity)?.showBackButton(true)

        // Быстрая загрузка изображения из кэша
        quickLoadImageFromCache()
    }

    private fun quickLoadImageFromCache() {
        lifecycleScope.launch {
            try {
                if (!isAdded || _binding == null) return@launch

                // 1. Сначала показываем заглушку
                val placeholder = BitmapFactory.decodeResource(resources, R.drawable.ic_no_image)
                val singleAdapter = ImagePagerAdapter(listOf(placeholder))
                binding.imageViewPager.adapter = singleAdapter
                binding.tabImageDots.visibility = View.GONE

                // 2. Пытаемся загрузить изображение из кэша
                val cachedImage = loadImageFromCache(moduleId)
                if (cachedImage != null) {
                    val images = mutableListOf<Bitmap?>(cachedImage)

                    // 3. Пробуем загрузить схему из кэша
                    val currentModule = viewModel.module.value
                    if (currentModule != null) {
                        var equipmentModelId = currentModule.modelId ?: 0
                        if (equipmentModelId == 0 || equipmentModelId == moduleId) {
                            try {
                                val equipmentModel = moduleRepository.getEquipmentModelByName(currentModule.name)
                                equipmentModelId = equipmentModel?.id ?: 0
                            } catch (e: Exception) {
                                Log.e(TAG, "Error getting modelId", e)
                            }
                        }

                        if (equipmentModelId > 0 && equipmentModelId != moduleId) {
                            val cachedScheme = loadSchemeFromCache(equipmentModelId)
                            if (cachedScheme != null) {
                                images.add(cachedScheme)
                            }
                        }
                    }

                    val nonNullImages = images.filterNotNull()
                    if (nonNullImages.isNotEmpty()) {
                        val adapter = ImagePagerAdapter(nonNullImages)
                        binding.imageViewPager.adapter = adapter

                        if (nonNullImages.size > 1 && _binding != null) {
                            binding.tabImageDots.visibility = View.VISIBLE
                            try {
                                TabLayoutMediator(binding.tabImageDots, binding.imageViewPager) { _, _ -> }.attach()
                            } catch (e: Exception) {
                                Log.e(TAG, "Error attaching TabLayoutMediator", e)
                            }
                        }
                        isImagePagerSetup = true
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error in quick load", e)
            }
        }
    }

    private suspend fun loadImageFromCache(moduleId: Int): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val file = File(requireContext().cacheDir, "module_images/module_$moduleId.jpg")
            if (file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath)
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun loadSchemeFromCache(modelId: Int): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val file = File(requireContext().cacheDir, "connection_schemes/scheme_$modelId.jpg")
            if (file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath)
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun setupImagePager() {
        if (isImagePagerSetup) {
            return
        }

        lifecycleScope.launch {
            try {
                if (!isAdded || _binding == null) return@launch

                var currentModule = viewModel.module.value
                var waitCount = 0
                while (currentModule == null && waitCount < 5) {  // ← Всего 0.5 секунды
                    delay(100)
                    currentModule = viewModel.module.value
                    waitCount++
                }

                if (currentModule == null) {
                    showSingleImagePlaceholder()
                    return@launch
                }

                val images = mutableListOf<Bitmap?>()

                // 1. Изображение модуля
                val moduleImage = viewModel.moduleImage.value
                images.add(moduleImage)

                // 2. Получаем equipmentModelId
                var equipmentModelId = currentModule.modelId ?: 0
                if (equipmentModelId == 0 || equipmentModelId == moduleId) {
                    try {
                        val equipmentModel = moduleRepository.getEquipmentModelByName(currentModule.name)
                        equipmentModelId = equipmentModel?.id ?: 0
                    } catch (e: Exception) {
                        Log.e(TAG, "Error getting equipment model by name", e)
                    }
                }

                // 3. Схема подключения - загружаем параллельно
                if (equipmentModelId > 0 && equipmentModelId != moduleId) {
                    launch {
                        try {
                            val schemeImage = proxyRepository.getConnectionScheme(equipmentModelId)
                            if (schemeImage != null && _binding != null) {
                                // Обновляем адаптер, добавляя схему
                                val currentImages = (binding.imageViewPager.adapter as? ImagePagerAdapter)?.images?.toMutableList() ?: mutableListOf()
                                currentImages.add(schemeImage)
                                val newAdapter = ImagePagerAdapter(currentImages)
                                binding.imageViewPager.adapter = newAdapter
                                if (currentImages.size > 1) {
                                    binding.tabImageDots.visibility = View.VISIBLE
                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Error loading scheme", e)
                        }
                    }
                }

                if (_binding == null) return@launch

                val nonNullImages = images.filterNotNull()
                val adapter = if (nonNullImages.isEmpty()) {
                    val placeholder = BitmapFactory.decodeResource(resources, R.drawable.ic_no_image)
                    ImagePagerAdapter(listOf(placeholder))
                } else {
                    ImagePagerAdapter(nonNullImages)
                }

                binding.imageViewPager.adapter = adapter

                if (nonNullImages.size > 1) {
                    binding.tabImageDots.visibility = View.VISIBLE
                    try {
                        TabLayoutMediator(binding.tabImageDots, binding.imageViewPager) { _, _ -> }.attach()
                    } catch (e: Exception) {
                        Log.e(TAG, "Error attaching TabLayoutMediator", e)
                    }
                } else {
                    binding.tabImageDots.visibility = View.GONE
                }

                binding.imageProgressBar.visibility = View.GONE
                isImagePagerSetup = true

            } catch (e: Exception) {
                Log.e(TAG, "Error setting up image pager", e)
                showSingleImagePlaceholder()
            }
        }
    }

    private fun showSingleImagePlaceholder() {
        try {
            if (_binding == null) return
            val placeholder = BitmapFactory.decodeResource(resources, R.drawable.ic_no_image)
            val adapter = ImagePagerAdapter(listOf(placeholder))
            binding.imageViewPager.adapter = adapter
            binding.tabImageDots.visibility = View.GONE
            binding.imageProgressBar.visibility = View.GONE
        } catch (e: Exception) {
            Log.e(TAG, "Error showing placeholder", e)
        }
    }

    private fun checkAdminRoleAndSetupDeleteButton() {
        try {
            val tokenManager = com.example.equipmentcatalog.utils.TokenManager(requireContext())
            val userRole = tokenManager.getUserRole()
            val isAdmin = userRole == "admin"

            if (isAdmin) {
                binding.btnDelete.visibility = View.VISIBLE
                binding.btnDelete.setOnClickListener {
                    showDeleteConfirmationDialog()
                }
            } else {
                binding.btnDelete.visibility = View.GONE
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking admin role", e)
            binding.btnDelete.visibility = View.GONE
        }
    }

    private fun showDeleteConfirmationDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Удаление модуля")
            .setMessage("Вы уверены, что хотите удалить этот модуль?")
            .setPositiveButton("Удалить") { _, _ ->
                deleteModule()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun deleteModule() {
        lifecycleScope.launch {
            try {
                Toast.makeText(requireContext(), "Удаление...", Toast.LENGTH_SHORT).show()
                val success = viewModel.deleteModule()
                if (success) {
                    Toast.makeText(requireContext(), "Модуль удалён", Toast.LENGTH_SHORT).show()
                    (requireActivity() as? MainActivity)?.onBackPressedDispatcher?.onBackPressed()
                } else {
                    Toast.makeText(requireContext(), "Ошибка удаления", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Delete error", e)
                Toast.makeText(requireContext(), "Ошибка: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefreshLayout.setColorSchemeColors(android.graphics.Color.BLACK)
        binding.swipeRefreshLayout.setOnRefreshListener {
            refreshData()
        }
    }

    private fun refreshData() {
        lifecycleScope.launch {
            try {
                viewModel.refreshData()
                delay(300)
                if (isAdded && _binding != null) {
                    Toast.makeText(requireContext(), "Данные обновлены", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Refresh error: ${e.message}", e)
            } finally {
                if (isAdded && _binding != null) {
                    binding.swipeRefreshLayout.isRefreshing = false
                }
            }
        }
    }

    private fun setupObservers() {
        lifecycleScope.launch {
            repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                viewModel.module.collect { module ->
                    if (module != null && isAdded && _binding != null) {
                        if (module.id != moduleId) {
                            if (retryCount < MAX_RETRY) {
                                retryCount++
                                viewModel.refreshData()
                            }
                        } else {
                            retryCount = 0
                            (requireActivity() as? MainActivity)?.updateToolbarTitle(module.name)
                        }
                    }
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                viewModel.moduleImage.collect { bitmap ->
                    if (!isAdded || _binding == null) return@collect
                    setupImagePager()
                    binding.imageProgressBar.visibility = View.GONE
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                viewModel.isLoading.collect { isLoading ->
                    if (!isAdded || _binding == null) return@collect
                    binding.imageProgressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
                }
            }
        }
    }

    private fun setupViewPager() {
        val adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount(): Int = 3

            override fun createFragment(position: Int): Fragment {
                return when (position) {
                    0 -> ModuleInfoFragment.newInstance(moduleId)
                    1 -> {
                        val currentModule = viewModel.module.value
                        ModuleMovesFragment.newInstance(
                            moduleId = moduleId,
                            moduleName = currentModule?.name ?: "",
                            currentLocationId = currentModule?.currentLocationId,
                            currentLocationName = currentModule?.currentLocation
                        )
                    }
                    else -> ModuleVerificationsFragment.newInstance(moduleId)
                }
            }
        }
        binding.viewPager.adapter = adapter

        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> "Основная информация"
                1 -> "История\nперемещений"
                else -> "История поверок"
            }
        }.attach()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}