package com.example.equipmentcatalog.presentation.ui.modules

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.equipmentcatalog.R
import com.example.equipmentcatalog.databinding.ItemUniqueModelBinding
import com.example.equipmentcatalog.domain.model.UniqueModel

class UniqueModelAdapter(
    private val onItemClick: (UniqueModel) -> Unit
) : RecyclerView.Adapter<UniqueModelAdapter.UniqueModelViewHolder>() {

    private var items: List<UniqueModel> = emptyList()

    fun submitList(newItems: List<UniqueModel>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UniqueModelViewHolder {
        val binding = ItemUniqueModelBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return UniqueModelViewHolder(binding, onItemClick)
    }

    override fun onBindViewHolder(holder: UniqueModelViewHolder, position: Int) {
        holder.bind(items[position], position)
    }

    override fun getItemCount(): Int = items.size

    class UniqueModelViewHolder(
        private val binding: ItemUniqueModelBinding,
        private val onItemClick: (UniqueModel) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(model: UniqueModel, position: Int) {
            binding.tvNumber.text = (position + 1).toString()
            binding.tvName.text = model.name
            binding.tvDescription.text = model.description?.takeIf { it.isNotBlank() } ?: "Нет описания"
            binding.tvCount.text = "${model.instanceCount}"

            // Чередование цветов строк
            binding.root.setBackgroundColor(
                if (position % 2 == 0) {
                    ContextCompat.getColor(binding.root.context, R.color.row_even)
                } else {
                    ContextCompat.getColor(binding.root.context, R.color.row_odd)
                }
            )

            binding.root.setOnClickListener {
                onItemClick(model)
            }
        }
    }
}