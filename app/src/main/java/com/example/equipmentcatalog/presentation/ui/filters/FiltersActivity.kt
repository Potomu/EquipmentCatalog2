package com.example.equipmentcatalog.presentation.ui.filters

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Filter
import androidx.appcompat.app.AppCompatActivity
import com.example.equipmentcatalog.R
import com.example.equipmentcatalog.databinding.ActivityFiltersBinding
import com.example.equipmentcatalog.domain.model.FilterOptions
import com.example.equipmentcatalog.domain.model.ModuleFilters

class FiltersActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFiltersBinding

    companion object {
        const val EXTRA_FILTERS = "extra_filters"
        const val EXTRA_FILTER_OPTIONS = "extra_filter_options"
        const val EXTRA_MODULE_NAME = "extra_module_name"

        fun newIntent(
            context: android.content.Context,
            currentFilters: ModuleFilters,
            filterOptions: FilterOptions,
            moduleName: String
        ): Intent {
            return Intent(context, FiltersActivity::class.java).apply {
                putExtra(EXTRA_FILTERS, currentFilters)
                putExtra(EXTRA_FILTER_OPTIONS, filterOptions)
                putExtra(EXTRA_MODULE_NAME, moduleName)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFiltersBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupAutoCompleteTextViews()
        loadCurrentFilters()
        setupClickListeners()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)

        val moduleName = intent.getStringExtra(EXTRA_MODULE_NAME) ?: "Фильтрация"
        supportActionBar?.title = "Фильтры модуля: $moduleName"

        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupAutoCompleteTextViews() {
        val filterOptions = intent.getSerializableExtra(EXTRA_FILTER_OPTIONS) as? FilterOptions ?: return

        setupAutoComplete(binding.actvFactoryNumber, filterOptions.factoryNumbers)
        setupAutoComplete(binding.actvSerialNumber, filterOptions.serialNumbers)
        setupAutoComplete(binding.actvIdentificationNumber, filterOptions.identificationNumbers)
        setupAutoComplete(binding.actvManufacturer, filterOptions.manufacturers)
        setupAutoComplete(binding.actvOwner, filterOptions.owners)
        setupAutoComplete(binding.actvLocation, filterOptions.locations)
    }

    private fun setupAutoComplete(autoComplete: AutoCompleteTextView, items: List<String>) {
        // Добавляем пустую строку для возможности очистки
        val list = items.toMutableList().apply {
            add(0, "")
        }

        val adapter = object : ArrayAdapter<String>(this, android.R.layout.simple_dropdown_item_1line, list) {
            override fun getFilter(): Filter {
                return object : Filter() {
                    override fun performFiltering(constraint: CharSequence?): FilterResults {
                        val results = FilterResults()
                        val query = constraint?.toString()?.lowercase() ?: ""

                        val filtered = if (query.isEmpty()) {
                            list
                        } else {
                            list.filter { it.lowercase().contains(query) }
                        }

                        results.values = filtered.toTypedArray()
                        results.count = filtered.size
                        return results
                    }

                    @Suppress("UNCHECKED_CAST")
                    override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                        clear()
                        if (results != null && results.values != null) {
                            val filteredValues = results.values as Array<String>
                            for (item in filteredValues) {
                                add(item)
                            }
                        }
                        notifyDataSetChanged()
                    }
                }
            }
        }

        autoComplete.setAdapter(adapter)
        autoComplete.threshold = 1

        autoComplete.setOnItemClickListener { _, _, position, _ ->
            val selected = adapter.getItem(position) ?: ""
            autoComplete.setText(selected)
        }
    }

    private fun loadCurrentFilters() {
        val filters = intent.getSerializableExtra(EXTRA_FILTERS) as? ModuleFilters ?: ModuleFilters()

        setAutoCompleteValue(binding.actvFactoryNumber, filters.factoryNumber)
        setAutoCompleteValue(binding.actvSerialNumber, filters.serialNumber)
        setAutoCompleteValue(binding.actvIdentificationNumber, filters.identificationNumber)
        setAutoCompleteValue(binding.actvManufacturer, filters.manufacturer)
        setAutoCompleteValue(binding.actvOwner, filters.owner)
        setAutoCompleteValue(binding.actvLocation, filters.location)
    }

    private fun setAutoCompleteValue(autoComplete: AutoCompleteTextView, value: String) {
        autoComplete.setText(if (value.isBlank()) "" else value)
    }

    private fun setupClickListeners() {
        binding.btnApply.setOnClickListener {
            applyFiltersAndClose()
        }

        binding.btnClear.setOnClickListener {
            clearFiltersAndApply()
        }
    }

    private fun applyFiltersAndClose() {
        val filters = ModuleFilters(
            factoryNumber = getAutoCompleteValue(binding.actvFactoryNumber),
            serialNumber = getAutoCompleteValue(binding.actvSerialNumber),
            identificationNumber = getAutoCompleteValue(binding.actvIdentificationNumber),
            moduleName = "",
            moduleType = "",
            manufacturer = getAutoCompleteValue(binding.actvManufacturer),
            owner = getAutoCompleteValue(binding.actvOwner),
            location = getAutoCompleteValue(binding.actvLocation)
        )

        val resultIntent = Intent().apply {
            putExtra(EXTRA_FILTERS, filters)
        }
        setResult(RESULT_OK, resultIntent)
        finish()
    }

    private fun clearFiltersAndApply() {
        binding.actvFactoryNumber.setText("")
        binding.actvSerialNumber.setText("")
        binding.actvIdentificationNumber.setText("")
        binding.actvManufacturer.setText("")
        binding.actvOwner.setText("")
        binding.actvLocation.setText("")

        val filters = ModuleFilters()

        val resultIntent = Intent().apply {
            putExtra(EXTRA_FILTERS, filters)
        }
        setResult(RESULT_OK, resultIntent)
        finish()
    }

    private fun getAutoCompleteValue(autoComplete: AutoCompleteTextView): String {
        return autoComplete.text.toString().trim()
    }
}