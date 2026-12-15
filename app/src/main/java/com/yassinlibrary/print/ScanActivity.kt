package com.yassinlibrary.print

import android.content.ContentValues
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.yassinlibrary.print.databinding.ActivityScanBinding
import com.yassinlibrary.print.model.PrinterDevice
import com.yassinlibrary.print.network.EsclScanClient
import kotlinx.coroutines.launch

class ScanActivity : AppCompatActivity() {

    private lateinit var binding: ActivityScanBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityScanBinding.inflate(layoutInflater)
        setContentView(binding.root)

        @Suppress("DEPRECATION")
        val printer = intent.getSerializableExtra("printer") as? PrinterDevice
        if (printer == null) {
            finish()
            return
        }

        binding.tvScanPrinter.text = "${printer.name} (${printer.ipAddress})"

        binding.btnStartScan.setOnClickListener {
            val isPdf = binding.rbScanPdf.isChecked
            val format = if (isPdf) "application/pdf" else "image/jpeg"
            val ext = if (isPdf) "pdf" else "jpg"
            val dpi = if (binding.rb300Dpi.isChecked) 300 else 200

            binding.btnStartScan.isEnabled = false
            lifecycleScope.launch {
                val res = EsclScanClient.scanDocument(
                    ipAddress = printer.ipAddress,
                    dpi = dpi,
                    format = format,
                    isColor = binding.switchScanColor.isChecked
                )
                binding.btnStartScan.isEnabled = true
                res.onSuccess { bytes ->
                    saveScannedFile(bytes, format, "Scan_${System.currentTimeMillis()}.$ext")
                    Toast.makeText(this@ScanActivity, getString(R.string.scan_saved), Toast.LENGTH_LONG).show()
                }.onFailure { err ->
                    Toast.makeText(this@ScanActivity, "خطأ: ${err.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun saveScannedFile(bytes: ByteArray, mimeType: String, fileName: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/YassinLibraryPrint")
            }
            val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
            contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
        }
    }
}
