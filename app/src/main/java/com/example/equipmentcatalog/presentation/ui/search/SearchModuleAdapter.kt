package com.example.equipmentcatalog.presentation.ui.search

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.equipmentcatalog.databinding.ItemSearchModuleBinding
import com.example.equipmentcatalog.domain.model.Module

class SearchModuleAdapter(
    private val onItemClick: (Module) -> Unit
) : RecyclerView.Adapter<SearchModuleAdapter.ViewHolder>() {

    private var items = listOf<Module>()

    fun submitList(list: List<Module>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemSearchModuleBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding, onItemClick)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount() = items.size

    class ViewHolder(
        private val binding: ItemSearchModuleBinding,
        private val onItemClick: (Module) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(module: Module) {
            binding.tvName.text = module.name
            binding.tvSerialNumber.text = "Серийный: ${module.serialNumber}"
            binding.tvManufacturer.text = module.manufacturerName ?: "Производитель не указан"

            binding.root.setOnClickListener {
                onItemClick(module)
            }
        }
    }
}