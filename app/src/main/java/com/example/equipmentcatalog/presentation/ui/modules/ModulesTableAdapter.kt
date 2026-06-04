package com.example.equipmentcatalog.presentation.ui.modules

import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.equipmentcatalog.R
import com.example.equipmentcatalog.databinding.ItemModuleTableBinding
import com.example.equipmentcatalog.domain.model.ModuleTableItem

class ModulesTableAdapter(
    private val onItemClick: (ModuleTableItem) -> Unit
) : RecyclerView.Adapter<ModulesTableAdapter.TableViewHolder>() {

    private var items: List<ModuleTableItem> = emptyList()
    private val TAG = "ModulesTableAdapter"

    fun submitList(newItems: List<ModuleTableItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TableViewHolder {
        val binding = ItemModuleTableBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return TableViewHolder(binding, onItemClick)
    }

    override fun onBindViewHolder(holder: TableViewHolder, position: Int) {
        holder.bind(items[position], position)
    }

    override fun getItemCount(): Int = items.size

    inner class TableViewHolder(
        private val binding: ItemModuleTableBinding,
        private val onItemClick: (ModuleTableItem) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ModuleTableItem, position: Int) {
            // Используем правильные ID из layout
            binding.tvNumber.text = item.position.toString()
            binding.tvSerialNumber.text = item.name
            binding.tvLocation.text = "Кол-во: ${item.count}"

            // Чередование цветов строк
            binding.root.setBackgroundColor(
                if (position % 2 == 0) {
                    ContextCompat.getColor(binding.root.context, R.color.row_even)
                } else {
                    ContextCompat.getColor(binding.root.context, R.color.row_odd)
                }
            )

            // Обработка клика
            binding.root.setOnClickListener {
                Log.d(TAG, "Item clicked at position ${item.position}: ${item.name}")
                onItemClick(item)
            }
        }
    }
}