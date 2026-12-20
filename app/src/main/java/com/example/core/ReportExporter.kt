package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.Order
import com.example.data.Product
import com.example.data.ServiceBooking
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExporter {

    private fun reportsDir(context: Context): File =
        File(context.cacheDir, "reports").apply { mkdirs() }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return "\"$clean\""
    }

    fun exportCsvAndShare(
        context: Context,
        orders: List<Order>,
        products: List<Product>,
        bookings: List<ServiceBooking>
    ): Result<String> = runCatching {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val file = File(reportsDir(context), "rx_auto_report_$stamp.csv")
        val sb = StringBuilder()
        sb.appendLine("SECTION,CODE,NAME_OR_SUMMARY,STATUS,AMOUNT_OR_QTY,DATE")
        orders.forEach { o ->
            sb.appendLine(
                listOf(
                    "ORDER",
                    csvEscape(o.orderNumber),
                    csvEscape(o.itemsSummary),
                    csvEscape(o.status),
                    String.format(Locale.US, "%.2f", o.totalAzn),
                    csvEscape(o.pickupWindow)
                ).joinToString(",")
            )
        }
        products.forEach { p ->
            sb.appendLine(
                listOf(
                    "PRODUCT",
                    csvEscape(p.sku),
                    csvEscape("${p.brand} ${p.name}"),
                    if (p.activeProduct) "ACTIVE" else "ARCHIVED",
                    p.stockQty.toString(),
                    String.format(Locale.US, "%.2f", p.finalPrice())
                ).joinToString(",")
            )
        }
        bookings.forEach { b ->
            sb.appendLine(
                listOf(
                    "SERVICE",
                    csvEscape(b.vehicleLabel),
                    csvEscape(b.serviceName),
                    csvEscape(b.status),
                    String.format(Locale.US, "%.2f", b.priceAzn),
                    csvEscape("${b.appointmentDate} ${b.appointmentTime}")
                ).joinToString(",")
            )
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        shareFile(context, file, "text/csv", "RX Auto CSV Hesabat")
        file.name
    }

    fun exportPdfAndShare(
        context: Context,
        orders: List<Order>,
        products: List<Product>,
        bookings: List<ServiceBooking>
    ): Result<String> = runCatching {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val file = File(reportsDir(context), "rx_auto_report_$stamp.pdf")
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.rgb(13, 15, 18)
            textSize = 20f
            isFakeBoldText = true
        }
        val sectionPaint = Paint().apply {
            color = Color.rgb(249, 115, 22)
            textSize = 14f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(34, 39, 49)
            textSize = 10.5f
        }

        var y = 48f
        canvas.drawText("RX AUTO - REAL ANALITIKA HESABATI", 36f, y, titlePaint)
        y += 20f
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        canvas.drawText("Tarix: $dateStr", 36f, y, bodyPaint)
        y += 26f

        val activeOrders = orders.filter { it.status !in listOf("CANCELLED", "REFUNDED") }
        val totalSales = activeOrders.sumOf { it.totalAzn }
        val completedServiceRevenue = bookings.filter { it.status == "COMPLETED" }.sumOf { it.priceAzn }
        val lowStockCount = products.count { it.stockQty <= it.lowStockThreshold }

        canvas.drawText("UMUMI GOSTERICILER", 36f, y, sectionPaint); y += 18f
        canvas.drawText("Umumi satis dovriyyesi: ${String.format(Locale.US, "%.2f AZN", totalSales)}", 36f, y, bodyPaint); y += 15f
        canvas.drawText("Umumi sifaris sayi: ${orders.size} (Aktiv: ${activeOrders.size})", 36f, y, bodyPaint); y += 15f
        canvas.drawText("Servis geliri (tamamlanmis): ${String.format(Locale.US, "%.2f AZN", completedServiceRevenue)}", 36f, y, bodyPaint); y += 15f
        canvas.drawText("Mehsullar: ${products.size} | Az qalan stok: $lowStockCount", 36f, y, bodyPaint); y += 24f

        canvas.drawText("SON SIFARISLER", 36f, y, sectionPaint); y += 16f
        orders.take(16).forEach { o ->
            if (y > 780f) return@forEach
            val line = "${o.orderNumber} | ${o.status} | ${String.format(Locale.US, "%.2f AZN", o.totalAzn)} | ${o.itemsSummary.take(45)}"
            canvas.drawText(line, 36f, y, bodyPaint)
            y += 14f
        }
        y += 14f
        if (y < 720f) {
            canvas.drawText("MEHSUL QALIQLARI", 36f, y, sectionPaint); y += 16f
            products.take(16).forEach { p ->
                if (y > 800f) return@forEach
                canvas.drawText("${p.sku} | ${p.name.take(32)} | Stok: ${p.stockQty} | ${String.format(Locale.US, "%.2f AZN", p.finalPrice())}", 36f, y, bodyPaint)
                y += 14f
            }
        }

        pdf.finishPage(page)
        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()

        shareFile(context, file, "application/pdf", "RX Auto PDF Hesabat")
        file.name
    }

    private fun shareFile(context: Context, file: File, mimeType: String, subject: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, subject))
    }
}
