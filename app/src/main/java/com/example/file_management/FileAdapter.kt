package com.example.file_management

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class FileAdapter(
    private val items: List<FileItem>,
    private val onItemClick: (FileItem) -> Unit,
    private val onItemLongClick: (View, FileItem) -> Unit
) : RecyclerView.Adapter<FileAdapter.ViewHolder>() {

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val iconImageView: ImageView = itemView.findViewById(R.id.iconImageView)
        val nameTextView: TextView = itemView.findViewById(R.id.nameTextView)
        val infoTextView: TextView = itemView.findViewById(R.id.infoTextView)
        private var currentItem: FileItem? = null

        init {
            itemView.setOnClickListener {
                currentItem?.let { onItemClick(it) }
            }
            itemView.setOnLongClickListener {
                currentItem?.let { onItemLongClick(itemView, it) }
                true
            }
        }

        fun bind(item: FileItem) {
            currentItem = item
            nameTextView.text = item.name
            infoTextView.text = item.info
            
            if (item.isDirectory) {
                iconImageView.setImageResource(android.R.drawable.ic_menu_view)
            } else {
                val fileName = item.file.name
                val extension = if (fileName.contains(".")) {
                    fileName.substringAfterLast(".", "").lowercase()
                } else {
                    ""
                }
                when (extension) {
                    "txt" -> iconImageView.setImageResource(android.R.drawable.ic_menu_edit)
                    "jpg", "jpeg", "png", "bmp" -> iconImageView.setImageResource(android.R.drawable.ic_menu_gallery)
                    else -> iconImageView.setImageResource(android.R.drawable.ic_menu_view)
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_file, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount() = items.size
}
