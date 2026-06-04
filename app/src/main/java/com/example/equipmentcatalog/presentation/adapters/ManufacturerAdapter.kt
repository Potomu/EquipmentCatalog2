package com.example.equipmentcatalog.presentation.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.equipmentcatalog.databinding.ItemManufacturerBinding
import com.example.equipmentcatalog.domain.model.Manufacturer

class ManufacturerAdapter(
    private val onItemClick: (Manufacturer) -> Unit
) : RecyclerView.Adapter<ManufacturerAdapter.ManufacturerViewHolder>() {

    private var items = listOf<Manufacturer>()

    fun submitList(list: List<Manufacturer>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ManufacturerViewHolder {
        val binding = ItemManufacturerBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ManufacturerViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ManufacturerViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount() = items.size

    inner class ManufacturerViewHolder(
        private val binding: ItemManufacturerBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(manufacturer: Manufacturer) {
            binding.tvManufacturerName.text = manufacturer.name
            binding.root.setOnClickListener {
                onItemClick(manufacturer)
            }
        }
    }
}