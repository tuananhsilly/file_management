package com.example.file_management

import android.content.Intent
import android.os.Bundle
import android.os.Environment
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.EditText
import android.widget.PopupMenu
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: FileAdapter
    private var currentDirectory: File? = null
    private var selectedItem: FileItem? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        recyclerView = findViewById(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        setupBackPressHandler()
        loadFiles()
    }
    
    private fun setupBackPressHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val rootDir = getRootDirectory()
                if (currentDirectory != null && currentDirectory != rootDir) {
                    currentDirectory = currentDirectory?.parentFile
                    supportActionBar?.title = currentDirectory?.name ?: getString(R.string.external_storage)
                    loadFiles()
                } else {
                    finish()
                }
            }
        })
    }
    
    private fun getRootDirectory(): File {
        // Thử truy cập external storage directory trực tiếp (SD card)
        val externalStorage = Environment.getExternalStorageDirectory()
        if (externalStorage.exists() && externalStorage.canRead()) {
            return externalStorage
        }
        
        // Thử các thư mục công khai
        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (downloadsDir.exists() && downloadsDir.canRead()) {
            return downloadsDir
        }
        
        val documentsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        if (documentsDir.exists() && documentsDir.canRead()) {
            return documentsDir
        }
        
        // Fallback về thư mục app-specific và tạo file mẫu để demo
        val appDir = getExternalFilesDir(null)
        if (appDir != null) {
            if (!appDir.exists()) {
                appDir.mkdirs()
            }
            // Tạo một số file và thư mục mẫu nếu thư mục trống
            createSampleFiles(appDir)
            return appDir
        }
        
        return externalStorage
    }
    
    private fun createSampleFiles(parentDir: File) {
        try {
            // Tạo một số thư mục mẫu
            val sampleFolder1 = File(parentDir, "Thư mục mẫu 1")
            if (!sampleFolder1.exists()) {
                sampleFolder1.mkdirs()
            }
            
            val sampleFolder2 = File(parentDir, "Thư mục mẫu 2")
            if (!sampleFolder2.exists()) {
                sampleFolder2.mkdirs()
            }
            
            // Tạo một số file văn bản mẫu
            val sampleFile1 = File(parentDir, "file_mau.txt")
            if (!sampleFile1.exists()) {
                FileWriter(sampleFile1).use { 
                    it.write("Đây là file văn bản mẫu.\nBạn có thể chỉnh sửa nội dung này.")
                }
            }
            
            val sampleFile2 = File(parentDir, "readme.txt")
            if (!sampleFile2.exists()) {
                FileWriter(sampleFile2).use { 
                    it.write("Chào mừng đến với ứng dụng quản lý file!\n\n" +
                            "Bạn có thể:\n" +
                            "- Tạo thư mục và file mới\n" +
                            "- Đổi tên và xóa file/thư mục\n" +
                            "- Xem nội dung file văn bản và ảnh")
                }
            }
        } catch (e: Exception) {
            // Ignore errors when creating sample files
        }
    }

    private fun loadFiles() {
        val rootDir = if (currentDirectory == null) {
            getRootDirectory()
        } else {
            currentDirectory!!
        }

        if (!rootDir.exists() || !rootDir.canRead()) {
            Toast.makeText(this, "Không thể truy cập thư mục", Toast.LENGTH_SHORT).show()
            return
        }

        val files = rootDir.listFiles()?.toList() ?: emptyList()
        val fileItems = files.map { file ->
            val info = if (file.isDirectory) {
                "${file.listFiles()?.size ?: 0} mục"
            } else {
                val size = file.length()
                val sizeStr = when {
                    size < 1024 -> "$size B"
                    size < 1024 * 1024 -> "${size / 1024} KB"
                    else -> "${size / (1024 * 1024)} MB"
                }
                val date = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                    .format(Date(file.lastModified()))
                "$sizeStr - $date"
            }
            FileItem(file, file.isDirectory, file.name, info)
        }.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))

        // Nếu adapter chưa được khởi tạo, tạo mới
        if (!::adapter.isInitialized) {
            adapter = FileAdapter(
                fileItems,
                onItemClick = { item ->
                    if (item.isDirectory) {
                        currentDirectory = item.file
                        supportActionBar?.title = item.name
                        loadFiles()
                    } else {
                        openFile(item)
                    }
                },
                onItemLongClick = { view, item ->
                    showContextMenu(view, item)
                }
            )
            recyclerView.adapter = adapter
        } else {
            // Cập nhật danh sách mới cho adapter hiện có
            adapter = FileAdapter(
                fileItems,
                onItemClick = { item ->
                    if (item.isDirectory) {
                        currentDirectory = item.file
                        supportActionBar?.title = item.name
                        loadFiles()
                    } else {
                        openFile(item)
                    }
                },
                onItemLongClick = { view, item ->
                    showContextMenu(view, item)
                }
            )
            recyclerView.adapter = adapter
            adapter.notifyDataSetChanged()
        }

        if (currentDirectory == null) {
            supportActionBar?.title = getString(R.string.external_storage)
        }
    }

    private fun openFile(item: FileItem) {
        val fileName = item.file.name
        val extension = if (fileName.contains(".")) {
            fileName.substringAfterLast(".", "").lowercase()
        } else {
            ""
        }
        when (extension) {
            "txt" -> {
                val intent = Intent(this, ViewFileActivity::class.java)
                intent.putExtra("file_path", item.file.absolutePath)
                intent.putExtra("file_type", "text")
                startActivity(intent)
            }
            "jpg", "jpeg", "png", "bmp" -> {
                val intent = Intent(this, ViewFileActivity::class.java)
                intent.putExtra("file_path", item.file.absolutePath)
                intent.putExtra("file_type", "image")
                startActivity(intent)
            }
            else -> {
                Toast.makeText(this, "Loại file không được hỗ trợ", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.menu_create_folder -> {
                showCreateFolderDialog()
                true
            }
            R.id.menu_create_file -> {
                showCreateFileDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showContextMenu(view: View, fileItem: FileItem) {
        selectedItem = fileItem
        val popupMenu = PopupMenu(this, view)
        val menuRes = if (fileItem.isDirectory) {
            R.menu.context_menu_folder
        } else {
            R.menu.context_menu_file
        }
        popupMenu.menuInflater.inflate(menuRes, popupMenu.menu)
        
        popupMenu.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.menu_rename_folder, R.id.menu_rename_file -> {
                    showRenameDialog(fileItem)
                    true
                }
                R.id.menu_delete_folder, R.id.menu_delete_file -> {
                    showDeleteConfirmationDialog(fileItem)
                    true
                }
                R.id.menu_copy_file -> {
                    showCopyDialog(fileItem)
                    true
                }
                else -> false
            }
        }
        
        popupMenu.show()
    }

    private fun showCreateFolderDialog() {
        val input = EditText(this)
        input.hint = getString(R.string.folder_name)
        
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.create_folder))
            .setView(input)
            .setPositiveButton(getString(R.string.ok)) { _, _ ->
                val folderName = input.text.toString().trim()
                if (folderName.isNotEmpty()) {
                    val parentDir = currentDirectory ?: getRootDirectory()
                    val newFolder = File(parentDir, folderName)
                    try {
                        // Kiểm tra thư mục đã tồn tại chưa
                        if (newFolder.exists()) {
                            Toast.makeText(this, "Thư mục đã tồn tại", Toast.LENGTH_SHORT).show()
                            return@setPositiveButton
                        }
                        
                        // Tạo thư mục
                        val created = newFolder.mkdirs()
                        if (created || newFolder.exists()) {
                            Toast.makeText(this, "Đã tạo thư mục", Toast.LENGTH_SHORT).show()
                            // Đợi một chút để đảm bảo file system đã cập nhật
                            recyclerView.postDelayed({
                                loadFiles()
                            }, 100)
                        } else {
                            Toast.makeText(this, "Không thể tạo thư mục. Vui lòng kiểm tra quyền truy cập.", Toast.LENGTH_LONG).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this, "Không thể tạo thư mục: ${e.message}", Toast.LENGTH_LONG).show()
                        e.printStackTrace()
                    }
                }
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun showCreateFileDialog() {
        val input = EditText(this)
        input.hint = getString(R.string.file_name)
        
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.create_text_file))
            .setView(input)
            .setPositiveButton(getString(R.string.ok)) { _, _ ->
                val fileName = input.text.toString().trim()
                if (fileName.isNotEmpty()) {
                    val parentDir = currentDirectory ?: getRootDirectory()
                    val finalFileName = if (fileName.endsWith(".txt")) fileName else "$fileName.txt"
                    val newFile = File(parentDir, finalFileName)
                    
                    try {
                        // Kiểm tra file đã tồn tại chưa
                        if (newFile.exists()) {
                            Toast.makeText(this, "File đã tồn tại", Toast.LENGTH_SHORT).show()
                            return@setPositiveButton
                        }
                        
                        // Đảm bảo thư mục cha tồn tại
                        if (!parentDir.exists()) {
                            parentDir.mkdirs()
                        }
                        
                        // Tạo file
                        val created = newFile.createNewFile()
                        if (created) {
                            FileWriter(newFile).use { it.write("") }
                            Toast.makeText(this, "Đã tạo file", Toast.LENGTH_SHORT).show()
                            // Đợi một chút để đảm bảo file system đã cập nhật
                            recyclerView.postDelayed({
                                loadFiles()
                            }, 100)
                        } else {
                            Toast.makeText(this, "Không thể tạo file. Vui lòng kiểm tra quyền truy cập.", Toast.LENGTH_LONG).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this, "Không thể tạo file: ${e.message}", Toast.LENGTH_LONG).show()
                        e.printStackTrace()
                    }
                }
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }
    

    private fun showRenameDialog(fileItem: FileItem) {
        val input = EditText(this)
        input.setText(fileItem.name)
        input.selectAll()
        
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.rename))
            .setView(input)
            .setPositiveButton(getString(R.string.ok)) { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isNotEmpty() && newName != fileItem.name) {
                    try {
                        val newFile = File(fileItem.file.parent, newName)
                        
                        // Kiểm tra file mới đã tồn tại chưa
                        if (newFile.exists()) {
                            Toast.makeText(this, "Tên này đã tồn tại", Toast.LENGTH_SHORT).show()
                            return@setPositiveButton
                        }
                        
                        // Kiểm tra quyền ghi
                        if (!fileItem.file.canWrite()) {
                            Toast.makeText(this, "Không có quyền đổi tên file này", Toast.LENGTH_LONG).show()
                            return@setPositiveButton
                        }
                        
                        val success = fileItem.file.renameTo(newFile)
                        if (success) {
                            Toast.makeText(this, "Đã đổi tên", Toast.LENGTH_SHORT).show()
                            recyclerView.postDelayed({
                                loadFiles()
                            }, 100)
                        } else {
                            Toast.makeText(this, "Không thể đổi tên. Vui lòng kiểm tra quyền truy cập.", Toast.LENGTH_LONG).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this, "Lỗi khi đổi tên: ${e.message}", Toast.LENGTH_LONG).show()
                        e.printStackTrace()
                    }
                }
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun showDeleteConfirmationDialog(fileItem: FileItem) {
        val message = if (fileItem.isDirectory) {
            getString(R.string.delete_folder_message)
        } else {
            getString(R.string.delete_file_message)
        }
        
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.confirm_delete))
            .setMessage(message)
            .setPositiveButton(getString(R.string.yes)) { _, _ ->
                try {
                    // Kiểm tra quyền xóa
                    if (!fileItem.file.canWrite() && !fileItem.file.canExecute()) {
                        Toast.makeText(this, "Không có quyền xóa file này", Toast.LENGTH_LONG).show()
                        return@setPositiveButton
                    }
                    
                    val success = deleteRecursive(fileItem.file)
                    if (success) {
                        Toast.makeText(this, "Đã xóa", Toast.LENGTH_SHORT).show()
                        recyclerView.postDelayed({
                            loadFiles()
                        }, 100)
                    } else {
                        Toast.makeText(this, "Không thể xóa. Vui lòng kiểm tra quyền truy cập.", Toast.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this, "Lỗi khi xóa: ${e.message}", Toast.LENGTH_LONG).show()
                    e.printStackTrace()
                }
            }
            .setNegativeButton(getString(R.string.no), null)
            .show()
    }

    private fun deleteRecursive(fileOrDirectory: File): Boolean {
        return try {
            if (fileOrDirectory.isDirectory) {
                fileOrDirectory.listFiles()?.forEach { deleteRecursive(it) }
            }
            fileOrDirectory.delete()
        } catch (e: Exception) {
            false
        }
    }

    private fun showCopyDialog(fileItem: FileItem) {
        if (fileItem.isDirectory) return
        
        val directories = getDirectories()
        val directoryNames = directories.map { it.name }.toTypedArray()
        
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.select_destination))
            .setItems(directoryNames) { _, which ->
                val destinationDir = directories[which]
                val destFile = File(destinationDir, fileItem.name)
                try {
                    fileItem.file.copyTo(destFile, overwrite = false)
                    Toast.makeText(this, "Đã sao chép file", Toast.LENGTH_SHORT).show()
                    loadFiles()
                } catch (e: Exception) {
                    Toast.makeText(this, "Không thể sao chép: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun getDirectories(): List<File> {
        val rootDir = getRootDirectory()
        val directories = mutableListOf<File>()
        
        fun collectDirectories(dir: File, maxDepth: Int = 3, currentDepth: Int = 0) {
            if (currentDepth >= maxDepth) return
            try {
                dir.listFiles()?.forEach { file ->
                    if (file.isDirectory && file.canRead()) {
                        directories.add(file)
                        collectDirectories(file, maxDepth, currentDepth + 1)
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }
        }
        
        directories.add(rootDir)
        collectDirectories(rootDir)
        return directories
    }

}