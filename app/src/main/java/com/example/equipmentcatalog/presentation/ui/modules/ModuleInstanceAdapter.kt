package com.example.equipmentcatalog.presentation.ui.modules

import android.text.SpannableString
import android.text.style.BackgroundColorSpan
import android.view.LayoutInflater
import android.view.ViewGroup
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.equipmentcatalog.R
import com.example.equipmentcatalog.databinding.ItemModuleTableBinding
import com.example.equipmentcatalog.domain.model.Module

class ModuleInstanceAdapter(
    private val onItemClick: (Module) -> Unit
) : RecyclerView.Adapter<ModuleInstanceAdapter.ModuleViewHolder>() {

    private var items: List<Module> = emptyList()
    private var searchQuery: String = ""

    fun submitList(newItems: List<Module>) {
        items = newItems
        notifyDataSetChanged()
    }

    fun setSearchQuery(query: String) {
        searchQuery = query
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ModuleViewHolder {
        val binding = ItemModuleTableBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ModuleViewHolder(binding, onItemClick)
    }

    override fun onBindViewHolder(holder: ModuleViewHolder, position: Int) {
        holder.bind(items[position], position + 1, searchQuery)
    }

    override fun getItemCount(): Int = items.size

    class ModuleViewHolder(
        private val binding: ItemModuleTableBinding,
        private val onItemClick: (Module) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(module: Module, position: Int, searchQuery: String) {
            // Номер
            binding.tvNumber.text = position.toString()

            // Название модуля
            binding.tvName.text = module.name

            // Серийный номер
            binding.tvSerialNumber.text = module.serialNumber.ifEmpty { "Не указан" }

            Log.d("LOCATION_DEBUG", "=== Module ${module.id} ===")
            Log.d("LOCATION_DEBUG", "name: ${module.name}")
            Log.d("LOCATION_DEBUG", "currentLocation: '${module.currentLocation}'")
            Log.d("LOCATION_DEBUG", "location: '${module.location}'")

            // Расположение
            val location = when {
                !module.currentLocation.isNullOrEmpty() -> module.currentLocation
                !module.location.isNullOrEmpty() -> module.location
                else -> "Не указано"
            }

            Log.d("LOCATION_DEBUG", "final location: '$location'")
            binding.tvLocation.text = location
            // Подсветка найденного текста
            if (searchQuery.isNotEmpty()) {
                highlightText(binding.tvName, binding.tvName.text.toString(), searchQuery)
                highlightText(binding.tvSerialNumber, binding.tvSerialNumber.text.toString(), searchQuery)
                highlightText(binding.tvLocation, binding.tvLocation.text.toString(), searchQuery)
            }

            // Чередование цветов строк
            binding.root.setBackgroundColor(
                if (position % 2 == 0) {
                    ContextCompat.getColor(binding.root.context, R.color.row_even)
                } else {
                    ContextCompat.getColor(binding.root.context, R.color.row_odd)
                }
            )

            binding.root.setOnClickListener {
                onItemClick(module)
            }
        }

        private fun highlightText(textView: android.widget.TextView, text: String, query: String) {
            if (text.isEmpty()) return

            val spannable = SpannableString(text)
            val lowerText = text.lowercase()
            val lowerQuery = query.lowercase()

            var startIndex = lowerText.indexOf(lowerQuery)
            while (startIndex >= 0) {
                val endIndex = startIndex + query.length
                spannable.setSpan(
                    BackgroundColorSpan(android.graphics.Color.parseColor("#FFEB3B")),
                    startIndex,
                    endIndex,
                    SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                startIndex = lowerText.indexOf(lowerQuery, endIndex)
            }
            textView.text = spannable
        }
    }
}