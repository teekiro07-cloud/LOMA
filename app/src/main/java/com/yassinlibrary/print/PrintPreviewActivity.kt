package com.yassinlibrary.print

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.yassinlibrary.print.databinding.ActivityPrintPreviewBinding
import com.yassinlibrary.print.model.PrintJobSettings
import com.yassinlibrary.print.model.PrintPrefsManager
import com.yassinlibrary.print.model.PrinterDevice
import com.yassinlibrary.print.network.IppPrintClient
import kotlinx.coroutines.launch

class PrintPreviewActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPrintPreviewBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPrintPreviewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        @Suppress("DEPRECATION")
        val printer = intent.getSerializableExtra("printer") as? PrinterDevice
        val uriString = intent.getStringExtra("file_uri")
        if (printer == null || uriString == null) {
            finish()
            return
        }

        val fileUri = Uri.parse(uriString)
        val mimeType = contentResolver.getType(fileUri) ?: "application/pdf"
        binding.tvFileInfo.text = "الطابعة: ${printer.name}\nنوع الملف: $mimeType"

        // تحميل الإعدادات المثبتة تلقائياً
        applySavedSettings(PrintPrefsManager.loadPinnedSettings(this))

        binding.btnPinCurrentSettings.setOnClickListener {
            val current = collectCurrentSettings(pinLocked = true)
            PrintPrefsManager.savePinnedSettings(this, current)
            Toast.makeText(this, getString(R.string.settings_pinned_msg), Toast.LENGTH_SHORT).show()
        }

        binding.btnExecutePrint.setOnClickListener {
            val settings = collectCurrentSettings(pinLocked = false)
            binding.btnExecutePrint.isEnabled = false
            lifecycleScope.launch {
                val bytes = contentResolver.openInputStream(fileUri)?.use { it.readBytes() }
                if (bytes == null) {
                    Toast.makeText(this@PrintPreviewActivity, "تعذر قراءة الملف", Toast.LENGTH_LONG).show()
                    binding.btnExecutePrint.isEnabled = true
                    return@launch
                }

                val result = IppPrintClient.sendPrintJob(
                    printer = printer,
                    documentBytes = bytes,
                    mimeType = mimeType,
                    jobName = "YassinPrintJob",
                    settings = settings
                )
                binding.btnExecutePrint.isEnabled = true
                result.onSuccess { msg ->
                    Toast.makeText(this@PrintPreviewActivity, msg, Toast.LENGTH_LONG).show()
                    finish()
                }.onFailure { err ->
                    Toast.makeText(this@PrintPreviewActivity, "خطأ: ${err.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun applySavedSettings(s: PrintJobSettings) {
        binding.etCopies.setText(s.copies.toString())
        binding.switchColor.isChecked = s.isColor
        when (s.duplexMode) {
            "two-sided-long-edge" -> binding.rbDuplexLong.isChecked = true
            "two-sided-short-edge" -> binding.rbDuplexShort.isChecked = true
            else -> binding.rbOneSided.isChecked = true
        }
        when (s.paperSize) {
            "iso_a3_297x420mm" -> binding.rbA3.isChecked = true
            "iso_a5_148x210mm" -> binding.rbA5.isChecked = true
            else -> binding.rbA4.isChecked = true
        }
        binding.etPinCode.setText(s.jobAccountingCode)
    }

    private fun collectCurrentSettings(pinLocked: Boolean): PrintJobSettings {
        val copies = binding.etCopies.text.toString().toIntOrNull()?.coerceIn(1, 999) ?: 1
        val duplex = when {
            binding.rbDuplexLong.isChecked -> "two-sided-long-edge"
            binding.rbDuplexShort.isChecked -> "two-sided-short-edge"
            else -> "one-sided"
        }
        val paper = when {
            binding.rbA3.isChecked -> "iso_a3_297x420mm"
            binding.rbA5.isChecked -> "iso_a5_148x210mm"
            else -> "iso_a4_210x297mm"
        }
        return PrintJobSettings(
            copies = copies,
            isColor = binding.switchColor.isChecked,
            duplexMode = duplex,
            paperSize = paper,
            jobAccountingCode = binding.etPinCode.text.toString().trim(),
            pinSettingsLocked = pinLocked
        )
    }
}
