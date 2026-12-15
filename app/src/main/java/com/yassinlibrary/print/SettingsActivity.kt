package com.yassinlibrary.print

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.yassinlibrary.print.databinding.ActivitySettingsBinding
import com.yassinlibrary.print.model.PrintJobSettings
import com.yassinlibrary.print.model.PrintPrefsManager

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val saved = PrintPrefsManager.loadPinnedSettings(this)
        binding.etDefaultCopies.setText(saved.copies.toString())
        binding.switchDefaultColor.isChecked = saved.isColor
        binding.switchLockSettings.isChecked = saved.pinSettingsLocked
        binding.etDefaultPin.setText(saved.jobAccountingCode)

        when (saved.duplexMode) {
            "two-sided-long-edge" -> binding.rbDefDuplexLong.isChecked = true
            "two-sided-short-edge" -> binding.rbDefDuplexShort.isChecked = true
            else -> binding.rbDefOneSided.isChecked = true
        }
        when (saved.paperSize) {
            "iso_a3_297x420mm" -> binding.rbDefA3.isChecked = true
            "iso_a5_148x210mm" -> binding.rbDefA5.isChecked = true
            else -> binding.rbDefA4.isChecked = true
        }

        binding.btnSaveAllSettings.setOnClickListener {
            val copies = binding.etDefaultCopies.text.toString().toIntOrNull()?.coerceIn(1, 999) ?: 1
            val duplex = when {
                binding.rbDefDuplexLong.isChecked -> "two-sided-long-edge"
                binding.rbDefDuplexShort.isChecked -> "two-sided-short-edge"
                else -> "one-sided"
            }
            val paper = when {
                binding.rbDefA3.isChecked -> "iso_a3_297x420mm"
                binding.rbDefA5.isChecked -> "iso_a5_148x210mm"
                else -> "iso_a4_210x297mm"
            }
            PrintPrefsManager.savePinnedSettings(
                this,
                PrintJobSettings(
                    copies = copies,
                    isColor = binding.switchDefaultColor.isChecked,
                    duplexMode = duplex,
                    paperSize = paper,
                    jobAccountingCode = binding.etDefaultPin.text.toString().trim(),
                    pinSettingsLocked = binding.switchLockSettings.isChecked
                )
            )
            Toast.makeText(this, getString(R.string.settings_saved_msg), Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
