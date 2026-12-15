package com.yassinlibrary.print.network

import com.yassinlibrary.print.model.PrintJobSettings
import com.yassinlibrary.print.model.PrintProtocol
import com.yassinlibrary.print.model.PrinterDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL

object IppPrintClient {

    suspend fun sendPrintJob(
        printer: PrinterDevice,
        documentBytes: ByteArray,
        mimeType: String,
        jobName: String,
        settings: PrintJobSettings
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (printer.protocol == PrintProtocol.RAW_9100) {
                sendRaw9100(printer.ipAddress, printer.port, documentBytes)
            } else {
                sendIppRequest(printer, documentBytes, mimeType, jobName, settings)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun sendRaw9100(ip: String, port: Int, data: ByteArray): Result<String> {
        Socket().use { socket ->
            socket.connect(InetSocketAddress(ip, port), 8000)
            socket.getOutputStream().use { out ->
                out.write(data)
                out.flush()
            }
        }
        return Result.success("تم إرسال أمر الطباعة عبر المنفذ $port بنجاح")
    }

    private fun sendIppRequest(
        printer: PrinterDevice,
        documentBytes: ByteArray,
        mimeType: String,
        jobName: String,
        settings: PrintJobSettings
    ): Result<String> {
        val printerUri = "ipp://${printer.ipAddress}:${printer.port}/ipp/print"
        val httpUrl = URL("http://${printer.ipAddress}:${printer.port}/ipp/print")
        val ippPayload = buildIppPrintJobPacket(printerUri, jobName, mimeType, settings)

        val conn = (httpUrl.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10000
            readTimeout = 20000
            doOutput = true
            setRequestProperty("Content-Type", "application/ipp")
            setRequestProperty("Accept", "application/ipp")
        }

        conn.outputStream.use { out ->
            out.write(ippPayload)
            out.write(documentBytes)
            out.flush()
        }

        val code = conn.responseCode
        return if (code in 200..299) {
            Result.success("تم إرسال المستند إلى الطابعة بنجاح (IPP $code)")
        } else {
            Result.failure(Exception("استجابة الطابعة: HTTP $code"))
        }
    }

    private fun buildIppPrintJobPacket(
        printerUri: String,
        jobName: String,
        mimeType: String,
        settings: PrintJobSettings
    ): ByteArray {
        val baos = ByteArrayOutputStream()
        val dos = DataOutputStream(baos)

        dos.writeShort(0x0200)
        dos.writeShort(0x0002)
        dos.writeInt(1)

        dos.writeByte(0x01)
        writeAttr(dos, 0x47, "attributes-charset", "utf-8")
        writeAttr(dos, 0x48, "attributes-natural-language", "en")
        writeAttr(dos, 0x45, "printer-uri", printerUri)
        writeAttr(dos, 0x42, "requesting-user-name", "YassinLibraryPrint")
        writeAttr(dos, 0x42, "job-name", jobName)
        writeAttr(dos, 0x49, "document-format", mimeType)

        dos.writeByte(0x02)
        writeIntAttr(dos, 0x21, "copies", settings.copies)
        writeAttr(dos, 0x44, "sides", settings.duplexMode)
        writeAttr(dos, 0x44, "media", settings.paperSize)
        writeAttr(
            dos,
            0x44,
            "print-color-mode",
            if (settings.isColor) "color" else "monochrome"
        )
        if (settings.jobAccountingCode.isNotBlank()) {
            writeAttr(dos, 0x42, "job-account-id", settings.jobAccountingCode)
        }

        dos.writeByte(0x03)
        dos.flush()
        return baos.toByteArray()
    }

    private fun writeAttr(dos: DataOutputStream, tag: Int, name: String, value: String) {
        val nameBytes = name.toByteArray(Charsets.UTF_8)
        val valBytes = value.toByteArray(Charsets.UTF_8)
        dos.writeByte(tag)
        dos.writeShort(nameBytes.size)
        dos.write(nameBytes)
        dos.writeShort(valBytes.size)
        dos.write(valBytes)
    }

    private fun writeIntAttr(dos: DataOutputStream, tag: Int, name: String, value: Int) {
        val nameBytes = name.toByteArray(Charsets.UTF_8)
        dos.writeByte(tag)
        dos.writeShort(nameBytes.size)
        dos.write(nameBytes)
        dos.writeShort(4)
        dos.writeInt(value)
    }
}
