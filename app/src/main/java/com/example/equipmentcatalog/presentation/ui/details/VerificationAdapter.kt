package com.example.equipmentcatalog.presentation.ui.details

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.equipmentcatalog.R
import com.example.equipmentcatalog.databinding.ItemVerificationBinding
import com.example.equipmentcatalog.domain.model.Verification
import java.text.SimpleDateFormat
import android.view.View
import java.util.*

class VerificationAdapter : RecyclerView.Adapter<VerificationAdapter.VerificationViewHolder>() {

    private var items: List<Verification> = emptyList()

    fun submitList(list: List<Verification>) {
        items = list.sortedByDescending { it.verificationDate }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VerificationViewHolder {
        val binding = ItemVerificationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VerificationViewHolder(binding)
    }

    override fun onBindViewHolder(holder: VerificationViewHolder, position: Int) {
        holder.bind(items[position], position + 1)
    }

    override fun getItemCount() = items.size

    class VerificationViewHolder(private val binding: ItemVerificationBinding) : RecyclerView.ViewHolder(binding.root) {

        private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        private val outputDateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())

        private fun formatDate(dateString: String?): String {
            if (dateString.isNullOrEmpty()) return "Не указана"
            return try {
                val date = dateFormat.parse(dateString)
                if (date != null) {
                    outputDateFormat.format(date)
                } else {
                    dateString
                }
            } catch (e: Exception) {
                dateString
            }
        }

        fun bind(verification: Verification, number: Int) {
            binding.tvVerificationNumber.text = "Поверка №$number"

            binding.tvVerificationDate.text = formatDate(verification.verificationDate)
            binding.tvEndDate.text = formatDate(verification.verificationEndDate)

            val statusText = verification.getStatusText()
            val statusColor = verification.getStatusColor()

            binding.tvStatus.text = statusText
            binding.tvStatus.setTextColor(statusColor)

            binding.tvResultContainer.visibility = View.GONE
            binding.tvEquipmentContainer.visibility = View.GONE

            binding.tvOrganization.text = verification.verificationOrganization?.takeIf { it.isNotBlank() } ?: "Не указана"

            if (!verification.verificationLink.isNullOrEmpty()) {
                binding.tvLink.visibility = View.VISIBLE
                binding.tvLink.text = verification.verificationLink
                binding.tvLink.setOnClickListener {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(verification.verificationLink))
                    itemView.context.startActivity(intent)
                }
            } else {
                binding.tvLink.visibility = View.GONE
            }

            binding.root.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        }
    }
}