package com.yassinlibrary.print

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.yassinlibrary.print.databinding.ActivityMainBinding
import com.yassinlibrary.print.model.PrintProtocol
import com.yassinlibrary.print.model.PrinterDevice

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var selectedPrinter: PrinterDevice? = null

    private val selectPrinterLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val printer = result.data?.getSerializableExtra("printer") as? PrinterDevice
            if (printer != null) {
                saveSelectedPrinter(printer)
                updatePrinterBanner()
            }
        }
    }

    private val pickDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { openPrintPreview(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        loadSavedPrinter()
        updatePrinterBanner()

        binding.cardSelectPrinter.setOnClickListener {
            selectPrinterLauncher.launch(Intent(this, PrinterDiscoveryActivity::class.java))
        }

        binding.btnPrintDocuments.setOnClickListener {
            if (selectedPrinter == null) {
                Toast.makeText(this, getString(R.string.select_printer_first), Toast.LENGTH_SHORT).show()
                selectPrinterLauncher.launch(Intent(this, PrinterDiscoveryActivity::class.java))
                return@setOnClickListener
            }
            pickDocumentLauncher.launch(arrayOf("application/pdf", "image/*", "text/plain"))
        }

        binding.btnScan.setOnClickListener {
            if (selectedPrinter == null) {
                Toast.makeText(this, getString(R.string.select_printer_first), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val intent = Intent(this, ScanActivity::class.java).apply {
                putExtra("printer", selectedPrinter)
            }
            startActivity(intent)
        }

        binding.btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        handleIncomingShareIntent(intent)
    }

    private fun handleIncomingShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND) {
            @Suppress("DEPRECATION")
            val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
            if (uri != null && selectedPrinter != null) {
                openPrintPreview(uri)
            }
        }
    }

    private fun openPrintPreview(uri: Uri) {
        val intent = Intent(this, PrintPreviewActivity::class.java).apply {
            putExtra("printer", selectedPrinter)
            putExtra("file_uri", uri.toString())
        }
        startActivity(intent)
    }

    private fun saveSelectedPrinter(printer: PrinterDevice) {
        selectedPrinter = printer
        getSharedPreferences("yassin_print_prefs", MODE_PRIVATE).edit()
            .putString("name", printer.name)
            .putString("ip", printer.ipAddress)
            .putInt("port", printer.port)
            .putString("protocol", printer.protocol.name)
            .apply()
    }

    private fun loadSavedPrinter() {
        val prefs = getSharedPreferences("yassin_print_prefs", MODE_PRIVATE)
        val ip = prefs.getString("ip", null) ?: return
        selectedPrinter = PrinterDevice(
            name = prefs.getString("name", "TA/UTAX Printer") ?: "Printer",
            ipAddress = ip,
            port = prefs.getInt("port", 631),
            protocol = PrintProtocol.valueOf(prefs.getString("protocol", "IPP") ?: "IPP")
        )
    }

    private fun updatePrinterBanner() {
        val printer = selectedPrinter
        if (printer == null) {
            binding.tvPrinterName.text = getString(R.string.no_printer_selected)
            binding.tvPrinterIp.text = getString(R.string.tap_to_connect)
        } else {
            binding.tvPrinterName.text = printer.name
            binding.tvPrinterIp.text = "${printer.ipAddress}:${printer.port} (${printer.protocol.name})"
        }
    }
}
