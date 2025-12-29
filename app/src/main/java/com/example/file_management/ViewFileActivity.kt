package com.example.file_management

import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class ViewFileActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_file)

        val filePath = intent.getStringExtra("file_path") ?: return
        val fileType = intent.getStringExtra("file_type") ?: return
        
        val file = File(filePath)
        if (!file.exists()) {
            finish()
            return
        }

        supportActionBar?.title = file.name
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val imageView: ImageView = findViewById(R.id.imageView)
        val textView: TextView = findViewById(R.id.textView)

        when (fileType) {
            "text" -> {
                textView.visibility = TextView.VISIBLE
                imageView.visibility = ImageView.GONE
                try {
                    val content = file.readText()
                    textView.text = if (content.isEmpty()) {
                        "(File trống)"
                    } else {
                        content
                    }
                } catch (e: Exception) {
                    textView.text = "Không thể đọc file: ${e.message}"
                }
            }
            "image" -> {
                imageView.visibility = ImageView.VISIBLE
                textView.visibility = TextView.GONE
                try {
                    val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                    if (bitmap != null) {
                        imageView.setImageBitmap(bitmap)
                        imageView.scaleType = ImageView.ScaleType.FIT_CENTER
                    } else {
                        textView.visibility = TextView.VISIBLE
                        imageView.visibility = ImageView.GONE
                        textView.text = "Không thể giải mã file ảnh. File có thể bị hỏng hoặc không phải định dạng ảnh hợp lệ."
                    }
                } catch (e: Exception) {
                    textView.visibility = TextView.VISIBLE
                    imageView.visibility = ImageView.GONE
                    textView.text = "Không thể hiển thị ảnh: ${e.message}"
                }
            }
            else -> {
                textView.visibility = TextView.VISIBLE
                imageView.visibility = ImageView.GONE
                textView.text = "Loại file không được hỗ trợ"
            }
        }
    }
    
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
