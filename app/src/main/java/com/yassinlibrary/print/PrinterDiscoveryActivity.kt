package com.yassinlibrary.print

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.yassinlibrary.print.databinding.ActivityPrinterDiscoveryBinding
import com.yassinlibrary.print.databinding.ItemPrinterBinding
import com.yassinlibrary.print.model.PrintProtocol
import com.yassinlibrary.print.model.PrinterDevice
import com.yassinlibrary.print.network.NsdPrinterDiscovery

class PrinterDiscoveryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPrinterDiscoveryBinding
    private lateinit var discovery: NsdPrinterDiscovery
    private val printers = mutableListOf<PrinterDevice>()
    private lateinit var adapter: PrinterAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPrinterDiscoveryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = PrinterAdapter(printers) { printer -> returnSelectedPrinter(printer) }
        binding.rvPrinters.layoutManager = LinearLayoutManager(this)
        binding.rvPrinters.adapter = adapter

        discovery = NsdPrinterDiscovery(this) { device ->
            runOnUiThread {
                if (printers.none { it.ipAddress == device.ipAddress && it.port == device.port }) {
                    printers.add(device)
                    adapter.notifyItemInserted(printers.size - 1)
                }
            }
        }

        binding.btnAddManualIp.setOnClickListener {
            val ip = binding.etManualIp.text.toString().trim()
            if (ip.isEmpty()) {
                Toast.makeText(this, getString(R.string.enter_valid_ip), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val protocol = if (binding.rbRaw9100.isChecked) PrintProtocol.RAW_9100 else PrintProtocol.IPP
            val port = if (protocol == PrintProtocol.RAW_9100) 9100 else 631
            returnSelectedPrinter(
                PrinterDevice(
                    name = "TA/UTAX ($ip)",
                    ipAddress = ip,
                    port = port,
                    protocol = protocol
                )
            )
        }
    }

    override fun onResume() {
        super.onResume()
        discovery.startDiscovery()
    }

    override fun onPause() {
        super.onPause()
        discovery.stopDiscovery()
    }

    private fun returnSelectedPrinter(printer: PrinterDevice) {
        val data = Intent().apply { putExtra("printer", printer) }
        setResult(Activity.RESULT_OK, data)
        finish()
    }

    private class PrinterAdapter(
        private val items: List<PrinterDevice>,
        private val onClick: (PrinterDevice) -> Unit
    ) : RecyclerView.Adapter<PrinterAdapter.VH>() {

        class VH(val binding: ItemPrinterBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val b = ItemPrinterBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(b)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.binding.tvItemName.text = item.name
            holder.binding.tvItemIp.text = "${item.ipAddress}:${item.port} • ${item.protocol.name}"
            holder.itemView.setOnClickListener { onClick(item) }
        }

        override fun getItemCount() = items.size
    }
}
