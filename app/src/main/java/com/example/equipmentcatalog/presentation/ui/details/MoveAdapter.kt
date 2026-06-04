package com.example.equipmentcatalog.presentation.ui.details

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.equipmentcatalog.databinding.ItemMoveBinding
import com.example.equipmentcatalog.domain.model.UserMove
import java.text.SimpleDateFormat
import java.util.*

class MoveAdapter : RecyclerView.Adapter<MoveAdapter.MoveViewHolder>() {

    private var items: List<UserMove> = emptyList()

    fun submitList(list: List<UserMove>) {
        items = list.reversed()
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MoveViewHolder {
        val binding = ItemMoveBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MoveViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MoveViewHolder, position: Int) {
        holder.bind(items[position], position + 1)
    }

    override fun getItemCount() = items.size

    class MoveViewHolder(private val binding: ItemMoveBinding) : RecyclerView.ViewHolder(binding.root) {

        private fun formatDate(dateString: String?): String {
            if (dateString.isNullOrEmpty()) return "Дата не указана"

            return try {
                val novosibirskTimeZone = TimeZone.getTimeZone("Asia/Novosibirsk")
                val format = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
                format.timeZone = novosibirskTimeZone
                val date = format.parse(dateString)
                val outputFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
                outputFormat.timeZone = novosibirskTimeZone
                outputFormat.format(date)
            } catch (e: Exception) {
                dateString
            }
        }

        fun bind(move: UserMove, number: Int) {
            binding.tvMoveTitle.text = "Перемещение №$number"

            binding.tvFromLocation.text = move.fromLocationName?.takeIf { it.isNotBlank() } ?: "Не указано"

            binding.tvToLocation.text = move.toLocationName?.takeIf { it.isNotBlank() } ?: "Не указано"

            binding.tvUsername.text = move.userName?.takeIf { it.isNotBlank() } ?: "Не указан"

            binding.tvDate.text = formatDate(move.moveDate)

            binding.tvComment.text = move.comment?.takeIf { it.isNotBlank() } ?: "Нет комментария"
        }
    }
}