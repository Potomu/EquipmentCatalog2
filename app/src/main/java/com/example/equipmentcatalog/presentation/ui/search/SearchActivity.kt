package com.example.equipmentcatalog.presentation.ui.search

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Menu
import android.util.Log
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.equipmentcatalog.R
import com.example.equipmentcatalog.EquipmentCatalogApp
import com.example.equipmentcatalog.presentation.ui.details.ModuleDetailFragment
import com.example.equipmentcatalog.presentation.ui.scanner.BarcodeScannerFragment
import com.example.equipmentcatalog.databinding.ActivitySearchBinding
import com.example.equipmentcatalog.domain.model.Module
import com.example.equipmentcatalog.presentation.MainActivity
import com.example.equipmentcatalog.presentation.ui.modules.ModuleInstanceAdapter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SearchActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySearchBinding
    private lateinit var adapter: ModuleInstanceAdapter
    private var allModules: List<Module> = emptyList()
    private var currentSearchQuery: String = ""

    companion object {
        const val EXTRA_QUERY = "extra_query"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySearchBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerView()
        setupSearch()
        setupSwipeRefresh()

        loadAllModulesFromCache()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)
        supportActionBar?.title = "Поиск"
        binding.toolbar.navigationIcon?.setTint(ContextCompat.getColor(this, R.color.white))
        binding.toolbar.setTitleTextColor(ContextCompat.getColor(this, R.color.white))

        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefreshLayout.setColorSchemeColors(
            ContextCompat.getColor(this, R.color.blue)
        )
        binding.swipeRefreshLayout.setOnRefreshListener {
            refreshData()
        }
    }

    private fun refreshData() {
        lifecycleScope.launch {
            try {
                val moduleRepository = EquipmentCatalogApp.getModuleRepository()
                moduleRepository.syncModules()

                loadAllModulesFromCache()

                delay(500)
                binding.swipeRefreshLayout.isRefreshing = false
                Toast.makeText(this@SearchActivity, "Данные обновлены", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                binding.swipeRefreshLayout.isRefreshing = false
                Log.e("SearchActivity", "Refresh error: ${e.message}")
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)

        for (i in 0 until menu.size()) {
            val item = menu.getItem(i)
            item.icon?.setTint(ContextCompat.getColor(this, R.color.white))
        }

        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_scan -> {
                val fragment = BarcodeScannerFragment()
                supportFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .addToBackStack("scanner")
                    .commit()
                true
            }
            R.id.action_info -> {
                Toast.makeText(this, "Информация о приложении", Toast.LENGTH_SHORT).show()
                true
            }
            R.id.action_logout -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun setupRecyclerView() {
        adapter = ModuleInstanceAdapter { module ->
            openModuleDetails(module)
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
    }

    private fun setupSearch() {
        binding.searchEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentSearchQuery = s?.toString() ?: ""
                performSearch(currentSearchQuery)
            }

            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun loadAllModulesFromCache() {
        binding.progressBar.visibility = View.VISIBLE
        binding.emptyStateText.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val moduleRepository = EquipmentCatalogApp.getModuleRepository()

                moduleRepository.getAllModules().collect { modules ->
                    allModules = modules
                    binding.progressBar.visibility = View.GONE

                    if (allModules.isNotEmpty()) {
                        adapter.submitList(allModules)
                        binding.recyclerView.visibility = View.VISIBLE
                        binding.tableHeader.visibility = View.VISIBLE
                        binding.tvFoundCount.visibility = View.VISIBLE
                        binding.emptyStateText.visibility = View.GONE
                        updateFoundCount(allModules.size)
                    } else {
                        binding.recyclerView.visibility = View.GONE
                        binding.tableHeader.visibility = View.GONE
                        binding.emptyStateText.visibility = View.VISIBLE
                        binding.emptyStateText.text = "Нет данных"
                        binding.tvFoundCount.visibility = View.GONE
                    }

                    if (currentSearchQuery.isNotEmpty()) {
                        performSearch(currentSearchQuery)
                    }
                }
            } catch (e: Exception) {
                binding.progressBar.visibility = View.GONE
                Log.e("SearchActivity", "Error loading data: ${e.message}")
                binding.emptyStateText.visibility = View.VISIBLE
                binding.emptyStateText.text = "Ошибка загрузки данных"
            }
        }
    }

    private fun performSearch(query: String) {
        if (query.isEmpty()) {
            adapter.submitList(allModules)
            binding.recyclerView.visibility = if (allModules.isNotEmpty()) View.VISIBLE else View.GONE
            binding.tableHeader.visibility = if (allModules.isNotEmpty()) View.VISIBLE else View.GONE
            binding.emptyStateText.visibility = if (allModules.isEmpty()) View.VISIBLE else View.GONE
            if (allModules.isEmpty()) {
                binding.emptyStateText.text = "Нет данных"
            }
            updateFoundCount(allModules.size)
            return
        }

        if (allModules.isEmpty()) {
            binding.emptyStateText.visibility = View.VISIBLE
            binding.emptyStateText.text = "Загрузка данных..."
            binding.recyclerView.visibility = View.GONE
            binding.tableHeader.visibility = View.GONE
            return
        }

        val results = allModules.filter { module ->
            module.name.contains(query, ignoreCase = true) ||
                    module.serialNumber.contains(query, ignoreCase = true) ||
                    module.factoryNumber.contains(query, ignoreCase = true) ||
                    (module.identificationNumber?.contains(query, ignoreCase = true) == true) ||
                    (module.manufacturerName?.contains(query, ignoreCase = true) == true) ||
                    (module.currentLocation?.contains(query, ignoreCase = true) == true)
        }

        if (results.isNotEmpty()) {
            adapter.submitList(results)
            binding.recyclerView.visibility = View.VISIBLE
            binding.tableHeader.visibility = View.VISIBLE
            binding.emptyStateText.visibility = View.GONE
            binding.tvFoundCount.visibility = View.VISIBLE
            updateFoundCount(results.size)
        } else {
            adapter.submitList(emptyList())
            binding.recyclerView.visibility = View.GONE
            binding.tableHeader.visibility = View.GONE
            binding.emptyStateText.visibility = View.VISIBLE
            binding.tvFoundCount.visibility = View.GONE
            binding.emptyStateText.text = "Ничего не найдено по запросу \"$query\""
        }
    }

    private fun updateFoundCount(count: Int) {
        val word = when {
            count % 10 == 1 && count % 100 != 11 -> "модуль"
            count % 10 in 2..4 && (count % 100 < 10 || count % 100 > 20) -> "модуля"
            else -> "модулей"
        }
        binding.tvFoundCount.text = "Найдено: $count $word"
    }

    private fun openModuleDetails(module: Module) {
        try {
            val intent = Intent(this, MainActivity::class.java)
            intent.putExtra("open_module_id", module.id)
            intent.putExtra("open_module_details", true)
            startActivity(intent)
        } catch (e: Exception) {
            Log.e("SearchActivity", "Error opening module details", e)
            Toast.makeText(this, "Ошибка открытия: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}