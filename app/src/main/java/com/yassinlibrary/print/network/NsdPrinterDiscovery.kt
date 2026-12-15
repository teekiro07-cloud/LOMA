package com.yassinlibrary.print.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import com.yassinlibrary.print.model.PrintProtocol
import com.yassinlibrary.print.model.PrinterDevice

class NsdPrinterDiscovery(
    private val context: Context,
    private val onPrinterFound: (PrinterDevice) -> Unit
) {
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private var multicastLock: WifiManager.MulticastLock? = null
    private val activeListeners = mutableListOf<NsdManager.DiscoveryListener>()

    private val serviceTypes = listOf("_ipp._tcp.", "_pdl-datastream._tcp.", "_printer._tcp.")

    fun startDiscovery() {
        stopDiscovery()
        multicastLock = wifiManager.createMulticastLock("yassin_print_mdns").apply {
            setReferenceCounted(true)
            acquire()
        }

        serviceTypes.forEach { serviceType ->
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {}
                override fun onServiceFound(service: NsdServiceInfo) {
                    nsdManager.resolveService(service, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                        override fun onServiceResolved(resolved: NsdServiceInfo) {
                            val host = resolved.host?.hostAddress ?: return
                            val protocol = if (serviceType.contains("pdl-datastream")) {
                                PrintProtocol.RAW_9100
                            } else {
                                PrintProtocol.IPP
                            }
                            onPrinterFound(
                                PrinterDevice(
                                    name = resolved.serviceName,
                                    ipAddress = host,
                                    port = resolved.port,
                                    protocol = protocol
                                )
                            )
                        }
                    })
                }

                override fun onServiceLost(service: NsdServiceInfo) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            }
            activeListeners.add(listener)
            nsdManager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    fun stopDiscovery() {
        activeListeners.forEach {
            try { nsdManager.stopServiceDiscovery(it) } catch (_: Exception) {}
        }
        activeListeners.clear()
        try {
            if (multicastLock?.isHeld == true) multicastLock?.release()
        } catch (_: Exception) {}
    }
}
