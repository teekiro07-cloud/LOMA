package com.yassinlibrary.print.model

import android.content.Context
import java.io.Serializable

enum class PrintProtocol {
    IPP,
    RAW_9100
}

data class PrinterDevice(
    val name: String,
    val ipAddress: String,
    val port: Int = 631,
    val protocol: PrintProtocol = PrintProtocol.IPP,
    val model: String = "TA/UTAX / Network MFP"
) : Serializable

data class PrintJobSettings(
    val copies: Int = 1,
    val isColor: Boolean = false,
    val duplexMode: String = "one-sided",
    val paperSize: String = "iso_a4_210x297mm", // يدعم A4 و A3 و A5 (iso_a5_148x210mm)
    val jobAccountingCode: String = "",
    val pinSettingsLocked: Boolean = false
) : Serializable

object PrintPrefsManager {
    private const val PREFS_NAME = "yassin_print_prefs"

    fun savePinnedSettings(context: Context, settings: PrintJobSettings) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putInt("default_copies", settings.copies)
            .putBoolean("default_color", settings.isColor)
            .putString("default_duplex", settings.duplexMode)
            .putString("default_paper", settings.paperSize)
            .putString("default_pin", settings.jobAccountingCode)
            .putBoolean("pin_settings_locked", settings.pinSettingsLocked)
            .apply()
    }

    fun loadPinnedSettings(context: Context): PrintJobSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return PrintJobSettings(
            copies = prefs.getInt("default_copies", 1),
            isColor = prefs.getBoolean("default_color", false),
            duplexMode = prefs.getString("default_duplex", "one-sided") ?: "one-sided",
            paperSize = prefs.getString("default_paper", "iso_a4_210x297mm") ?: "iso_a4_210x297mm",
            jobAccountingCode = prefs.getString("default_pin", "") ?: "",
            pinSettingsLocked = prefs.getBoolean("pin_settings_locked", false)
        )
    }

    fun saveScanDefaults(context: Context, format: String, dpi: Int, isColor: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString("scan_format", format)
            .putInt("scan_dpi", dpi)
            .putBoolean("scan_color", isColor)
            .apply()
    }
}
