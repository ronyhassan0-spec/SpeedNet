package com.example.data.export

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.db.TrafficSampleEntity
import com.example.domain.SpeedFormatter
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvExporter {

    private const val HEADER =
        "timestamp_iso,active_interface,combined_bps,combined_formatted,download_bps,download_formatted,upload_bps,upload_formatted,wifi_rx_bps,wifi_tx_bps,mobile_rx_bps,mobile_tx_bps,delta_bytes"

    fun suggestedFileName(): String {
        val fmt = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
        return "speednet_traffic_${fmt.format(Date())}.csv"
    }

    fun buildCsvContent(samples: List<TrafficSampleEntity>): String {
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.US)
        val sb = StringBuilder(samples.size * 110 + HEADER.length)
        sb.append(HEADER).append('\n')

        for (sample in samples) {
            val timestampIso = isoFormat.format(Date(sample.timestampMillis))
            val combinedFmt = SpeedFormatter.formatSpeed(sample.combinedBps.toDouble()).display
            val downFmt = SpeedFormatter.formatSpeed(sample.downloadBps.toDouble()).display
            val upFmt = SpeedFormatter.formatSpeed(sample.uploadBps.toDouble()).display

            sb.append(escapeCsv(timestampIso)).append(',')
                .append(escapeCsv(sample.activeInterface)).append(',')
                .append(sample.combinedBps).append(',')
                .append(escapeCsv(combinedFmt)).append(',')
                .append(sample.downloadBps).append(',')
                .append(escapeCsv(downFmt)).append(',')
                .append(sample.uploadBps).append(',')
                .append(escapeCsv(upFmt)).append(',')
                .append(sample.wifiRxBps).append(',')
                .append(sample.wifiTxBps).append(',')
                .append(sample.mobileRxBps).append(',')
                .append(sample.mobileTxBps).append(',')
                .append(sample.deltaBytes)
                .append('\n')
        }
        return sb.toString()
    }

    fun writeToUri(context: Context, uri: Uri, samples: List<TrafficSampleEntity>): Result<Int> {
        return runCatching {
            val csv = buildCsvContent(samples)
            val stream = context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open output stream for CSV export")
            stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(csv)
                writer.flush()
            }
            samples.size
        }
    }

    fun createShareableCsvUri(context: Context, samples: List<TrafficSampleEntity>): Result<Uri> {
        return runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            // Keep cache tidy by removing older temporary CSV files
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, suggestedFileName())
            file.writeText(buildCsvContent(samples), Charsets.UTF_8)
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        }
    }

    private fun escapeCsv(value: String): String {
        return if (value.contains(',') || value.contains('"') || value.contains('\n')) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
