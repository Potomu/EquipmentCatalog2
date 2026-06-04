package com.example.equipmentcatalog.presentation.ui.details

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.equipmentcatalog.R
import com.example.equipmentcatalog.databinding.ItemPagerImageBinding
import com.github.chrisbanes.photoview.PhotoView

class ImagePagerAdapter(
    private val imagesList: List<Bitmap?>
) : RecyclerView.Adapter<ImagePagerAdapter.ImageViewHolder>() {

    val images: List<Bitmap?> get() = imagesList

    class ImageViewHolder(val binding: ItemPagerImageBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(bitmap: Bitmap?) {
            val photoView = binding.photoView
            if (bitmap != null) {
                photoView.setImageBitmap(bitmap)
            } else {
                val placeholder = BitmapFactory.decodeResource(
                    itemView.context.resources,
                    R.drawable.ic_no_image
                )
                photoView.setImageBitmap(placeholder)
            }
            // Настройки масштабирования
            photoView.maximumScale = 3.0f  // Максимальное увеличение
            photoView.mediumScale = 1.5f   // Среднее увеличение
            photoView.minimumScale = 0.8f  // Минимальное уменьшение
            photoView.isZoomable = true
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ImageViewHolder {
        val binding = ItemPagerImageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ImageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ImageViewHolder, position: Int) {
        val image = if (position < imagesList.size) imagesList[position] else null
        holder.bind(image)
    }

    override fun getItemCount(): Int = imagesList.size
}