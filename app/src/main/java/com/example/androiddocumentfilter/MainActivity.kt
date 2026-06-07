package com.example.androiddocumentfilter

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.androiddocumentfilter.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream
import kotlin.math.max

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private var originalBitmap: Bitmap? = null
    private var resultBitmap: Bitmap? = null

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            loadSelectedImage(uri)
        }
    }

    private val requestWritePermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                saveResult()
            } else {
                showMessage("Không có quyền ghi ảnh.")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.selectButton.setOnClickListener {
            pickImage.launch("image/*")
        }

        binding.processButton.setOnClickListener {
            processImage()
        }

        binding.saveButton.setOnClickListener {
            saveResultWithPermission()
        }
    }

    private fun loadSelectedImage(uri: Uri) {
        lifecycleScope.launch {
            setBusy(true, "Đang đọc ảnh...")
            val bitmap = withContext(Dispatchers.IO) {
                decodeBitmap(uri, maxSize = 1800)
            }

            originalBitmap = bitmap
            resultBitmap = null
            binding.originalImage.setImageBitmap(bitmap)
            binding.resultImage.setImageDrawable(null)
            binding.processButton.isEnabled = bitmap != null
            binding.saveButton.isEnabled = false
            setBusy(false, if (bitmap != null) "Đã chọn ảnh. Bấm Khử bóng để xử lý." else "Không đọc được ảnh.")
        }
    }

    private fun processImage() {
        val source = originalBitmap ?: return

        lifecycleScope.launch {
            setBusy(true, "Đang khử bóng...")
            val filtered = withContext(Dispatchers.Default) {
                DocumentShadowRemover.removeShadow(source)
            }

            resultBitmap = filtered
            binding.resultImage.setImageBitmap(filtered)
            binding.saveButton.isEnabled = true
            setBusy(false, "Hoàn tất. Có thể lưu ảnh kết quả.")
        }
    }

    private fun saveResultWithPermission() {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) {
            requestWritePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            return
        }

        saveResult()
    }

    private fun saveResult() {
        val bitmap = resultBitmap ?: return

        lifecycleScope.launch {
            setBusy(true, "Đang lưu ảnh...")
            val savedUri = withContext(Dispatchers.IO) {
                saveBitmapToPictures(bitmap)
            }

            setBusy(false, if (savedUri != null) "Đã lưu ảnh vào Pictures/AndroidDocumentFilter." else "Không lưu được ảnh.")
            if (savedUri != null) {
                showMessage("Đã lưu ảnh kết quả.")
            }
        }
    }

    private fun decodeBitmap(uri: Uri, maxSize: Int): Bitmap? {
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }

        contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        }

        if (options.outWidth <= 0 || options.outHeight <= 0) {
            return null
        }

        options.inSampleSize = calculateInSampleSize(options.outWidth, options.outHeight, maxSize)
        options.inJustDecodeBounds = false
        options.inPreferredConfig = Bitmap.Config.ARGB_8888

        return contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxSize: Int): Int {
        var sampleSize = 1
        while (max(width / sampleSize, height / sampleSize) > maxSize) {
            sampleSize *= 2
        }
        return sampleSize
    }

    private fun saveBitmapToPictures(bitmap: Bitmap): Uri? {
        val fileName = "document_filter_${System.currentTimeMillis()}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/AndroidDocumentFilter")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val resolver = contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null

        return try {
            val output = resolver.openOutputStream(uri)
            if (output == null) {
                resolver.delete(uri, null, null)
                return null
            }

            output.use { stream: OutputStream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, stream)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }

            uri
        } catch (_: Exception) {
            resolver.delete(uri, null, null)
            null
        }
    }

    private fun setBusy(isBusy: Boolean, message: String) {
        binding.selectButton.isEnabled = !isBusy
        binding.processButton.isEnabled = !isBusy && originalBitmap != null
        binding.saveButton.isEnabled = !isBusy && resultBitmap != null
        binding.statusText.text = message
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
