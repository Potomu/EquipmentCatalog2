package com.example.equipmentcatalog.presentation.ui.modules

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.equipmentcatalog.R
import com.example.equipmentcatalog.databinding.ItemModuleTypeBinding
import com.example.equipmentcatalog.domain.model.ModuleTypeGroup

class ModuleTypeTableAdapter(
    private val onItemClick: (ModuleTypeGroup) -> Unit
) : RecyclerView.Adapter<ModuleTypeTableAdapter.TypeViewHolder>() {

    private var items: List<ModuleTypeGroup> = emptyList()

    fun submitList(newItems: List<ModuleTypeGroup>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TypeViewHolder {
        val binding = ItemModuleTypeBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return TypeViewHolder(binding, onItemClick)
    }

    override fun onBindViewHolder(holder: TypeViewHolder, position: Int) {
        holder.bind(items[position], position)
    }

    override fun getItemCount(): Int = items.size

    class TypeViewHolder(
        private val binding: ItemModuleTypeBinding,
        private val onItemClick: (ModuleTypeGroup) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(typeGroup: ModuleTypeGroup, position: Int) {
            binding.tvNumber.text = (position + 1).toString()
            binding.tvTypeName.text = typeGroup.typeName
            binding.tvModulesCount.text = "${typeGroup.uniqueModelsCount}"
            binding.tvTotalCount.text = typeGroup.totalInstancesCount.toString()

            binding.root.setBackgroundColor(
                if (position % 2 == 0) {
                    ContextCompat.getColor(binding.root.context, R.color.row_even)
                } else {
                    ContextCompat.getColor(binding.root.context, R.color.row_odd)
                }
            )

            binding.root.setOnClickListener {
                onItemClick(typeGroup)
            }
        }
    }
}