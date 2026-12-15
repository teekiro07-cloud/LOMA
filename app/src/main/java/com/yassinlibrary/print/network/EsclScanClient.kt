package com.yassinlibrary.print.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object EsclScanClient {

    suspend fun scanDocument(
        ipAddress: String,
        port: Int = 8080,
        format: String = "application/pdf",
        dpi: Int = 300,
        isColor: Boolean = true
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        try {
            val colorMode = if (isColor) "RGB24" else "Grayscale8"
            val scanSettingsXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <scan:ScanSettings xmlns:scan="http://schemas.hp.com/imaging/escl/2011/05/03"
                                   xmlns:pwg="http://www.pwg.org/schemas/2010/12/sm">
                    <pwg:Version>2.0</pwg:Version>
                    <scan:Intent>Document</scan:Intent>
                    <pwg:ScanRegions>
                        <pwg:ScanRegion>
                            <pwg:Height>3507</pwg:Height>
                            <pwg:Width>2480</pwg:Width>
                            <pwg:XOffset>0</pwg:XOffset>
                            <pwg:YOffset>0</pwg:YOffset>
                            <pwg:ContentRegionUnits>escl:ThreeHundredthsOfInches</pwg:ContentRegionUnits>
                        </pwg:ScanRegion>
                    </pwg:ScanRegions>
                    <scan:DocumentFormatExt>$format</scan:DocumentFormatExt>
                    <scan:XResolution>$dpi</scan:XResolution>
                    <scan:YResolution>$dpi</scan:YResolution>
                    <scan:ColorMode>$colorMode</scan:ColorMode>
                </scan:ScanSettings>
            """.trimIndent()

            val postUrl = URL("http://$ipAddress:$port/eSCL/ScanJobs")
            val conn = (postUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10000
                readTimeout = 30000
                doOutput = true
                setRequestProperty("Content-Type", "text/xml")
            }
            conn.outputStream.use { it.write(scanSettingsXml.toByteArray()) }

            if (conn.responseCode != 201 && conn.responseCode != 200) {
                return@withContext Result.failure(Exception("تعذر بدء المسح الضوئي: HTTP ${conn.responseCode}"))
            }

            val location = conn.getHeaderField("Location")
                ?: return@withContext Result.failure(Exception("لم ترجع الطابعة رابط الملف الممسوح"))

            val nextDocUrl = if (location.startsWith("http")) {
                URL("$location/NextDocument")
            } else {
                URL("http://$ipAddress:$port$location/NextDocument")
            }

            val docConn = (nextDocUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 45000
            }

            if (docConn.responseCode == 200) {
                val bytes = docConn.inputStream.use { it.readBytes() }
                Result.success(bytes)
            } else {
                Result.failure(Exception("فشل استلام الملف الممسوح: HTTP ${docConn.responseCode}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
