package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import com.example.data.ChargingHistory
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

object Exporter {

    private const val FILE_PROVIDER_AUTHORITY = "com.aistudio.chargetrack.fileprovider"

    fun exportToCsv(context: Context, historyList: List<ChargingHistory>): File? {
        return try {
            val exportDir = File(context.cacheDir, "exports")
            if (!exportDir.exists()) exportDir.mkdirs()

            val fileName = "chargetrack_history_${System.currentTimeMillis()}.csv"
            val file = File(exportDir, fileName)
            val stream = FileOutputStream(file)

            val header = "Log ID,Event Type,Battery Level,Charging Type,Date,Time,Voltage (mV),Temperature (°C),Session Duration (sec)\n"
            stream.write(header.toByteArray())

            for (item in historyList) {
                val line = "${item.id}," +
                        "\"${item.eventType}\"," +
                        "${item.batteryPercentage}%," +
                        "\"${item.chargingType}\"," +
                        "\"${item.date}\"," +
                        "\"${item.time}\"," +
                        "${item.voltage}," +
                        "${item.temperature}," +
                        "${item.durationSeconds}\n"
                stream.write(line.toByteArray())
            }

            stream.flush()
            stream.close()
            file
        } catch (e: Exception) {
            Log.e("Exporter", "CSV export failed", e)
            null
        }
    }

    fun exportToPdf(context: Context, historyList: List<ChargingHistory>): File? {
        return try {
            val exportDir = File(context.cacheDir, "exports")
            if (!exportDir.exists()) exportDir.mkdirs()

            val fileName = "chargetrack_history_${System.currentTimeMillis()}.pdf"
            val file = File(exportDir, fileName)
            val stream = FileOutputStream(file)

            val pdfDocument = PdfDocument()
            val paint = Paint()
            val titlePaint = Paint().apply {
                color = Color.rgb(211, 47, 47) // Red Accent
                textSize = 20f
                isFakeBoldText = true
            }
            val textPaint = Paint().apply {
                color = Color.BLACK
                textSize = 10f
            }
            val headerPaint = Paint().apply {
                color = Color.BLACK
                textSize = 11f
                isFakeBoldText = true
            }
            val linePaint = Paint().apply {
                color = Color.GRAY
                strokeWidth = 1f
            }

            var itemIndex = 0
            val itemsPerPage = 22
            var pageNumber = 1

            while (itemIndex < historyList.size || historyList.isEmpty()) {
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber).create() // A4 Size in points
                val page = pdfDocument.startPage(pageInfo)
                val canvas: Canvas = page.canvas

                // Header
                canvas.drawText("ChargeTrack Pro - Historical Log", 40f, 60f, titlePaint)
                canvas.drawText("Report Generated: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())}", 40f, 85f, textPaint)
                canvas.drawText("Page: $pageNumber", 500f, 85f, textPaint)

                // Separator
                canvas.drawLine(40f, 95f, 555f, 95f, linePaint)

                // Grid Titles
                canvas.drawText("Date", 40f, 115f, headerPaint)
                canvas.drawText("Time", 120f, 115f, headerPaint)
                canvas.drawText("Action", 190f, 115f, headerPaint)
                canvas.drawText("Batt %", 270f, 115f, headerPaint)
                canvas.drawText("Charger Type", 330f, 115f, headerPaint)
                canvas.drawText("Duration", 450f, 115f, headerPaint)

                canvas.drawLine(40f, 125f, 555f, 125f, linePaint)

                var currentY = 145f

                if (historyList.isEmpty()) {
                    canvas.drawText("No charging operations recorded yet.", 40f, currentY, textPaint)
                    pdfDocument.finishPage(page)
                    break
                }

                val endForPage = minOf(itemIndex + itemsPerPage, historyList.size)
                for (i in itemIndex until endForPage) {
                    val item = historyList[i]
                    canvas.drawText(item.date, 40f, currentY, textPaint)
                    canvas.drawText(item.time, 120f, currentY, textPaint)
                    
                    val actionLabel = item.eventType
                    canvas.drawText(actionLabel, 190f, currentY, textPaint)
                    canvas.drawText("${item.batteryPercentage}%", 270f, currentY, textPaint)
                    canvas.drawText(item.chargingType, 330f, currentY, textPaint)
                    
                    val durationStr = if (item.eventType == "Disconnected" && item.durationSeconds > 0) {
                        val min = item.durationSeconds / 60
                        val sec = item.durationSeconds % 60
                        "${min}m ${sec}s"
                    } else {
                        "N/A"
                    }
                    canvas.drawText(durationStr, 450f, currentY, textPaint)

                    canvas.drawLine(40f, currentY + 5, 555f, currentY + 5, linePaint)
                    currentY += 30f
                }

                pdfDocument.finishPage(page)
                itemIndex = endForPage
                pageNumber++
            }

            pdfDocument.writeTo(stream)
            pdfDocument.close()
            stream.flush()
            stream.close()
            file
        } catch (e: Exception) {
            Log.e("Exporter", "PDF export failed", e)
            null
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String) {
        try {
            val uri: Uri = FileProvider.getUriForFile(
                context.applicationContext,
                FILE_PROVIDER_AUTHORITY,
                file
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "ChargeTrack Pro - Diagnostic Export")
                putExtra(Intent.EXTRA_TEXT, "Attached is my ChargeTrack Pro device logs.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(intent, "Share Export File")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            Log.e("Exporter", "Sharing file failed", e)
        }
    }
}
