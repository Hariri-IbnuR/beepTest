package lat.pam.beeptest

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.view.View
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object Exporter {

    fun exportToPdf(context: Context, result: TestResult, userName: String, isMale: Boolean, ageYears: Int = 24) {
        try {
            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 portrait
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val id = Locale("id", "ID")

            // Background header
            paint.color = Color.parseColor("#006398")
            canvas.drawRect(0f, 0f, 595f, 100f, paint)

            // Header text
            paint.color = Color.WHITE
            paint.textSize = 22f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("BLEEP TEST REPORT", 30f, 45f, paint)

            paint.textSize = 12f
            paint.typeface = Typeface.DEFAULT
            canvas.drawText("Nama: $userName · Tanggal: ${result.fullDateLabel()}", 30f, 75f, paint)

            // Primary Card Box
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E3F3FF")
            }
            canvas.drawRoundRect(30f, 120f, 565f, 220f, 16f, 16f, cardPaint)

            paint.color = Color.parseColor("#0F172A")
            paint.textSize = 14f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("SKOR AKHIR & KATEGORI", 50f, 150f, paint)

            paint.textSize = 32f
            canvas.drawText("Stage ${result.level} · Shuttle ${result.shuttle}", 50f, 195f, paint)

            val categoryStr = BeepTestEngine.category(result.level, result.shuttle, isMale, ageYears)
            paint.textSize = 16f
            paint.color = Color.parseColor("#0284C7")
            canvas.drawText("Kategori: $categoryStr", 380f, 195f, paint)

            // Metrics Section
            paint.color = Color.parseColor("#0F172A")
            paint.textSize = 12f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            
            val totalDistance = BeepTestEngine.totalDistance(result.level, result.shuttle)
            val maxSpeed = BeepTestEngine.speedKmh(result.level)

            canvas.drawText("ESTIMASI VO2 MAX:", 50f, 260f, paint)
            canvas.drawText("DURASI TOTAL:", 300f, 260f, paint)

            paint.textSize = 20f
            paint.color = Color.parseColor("#006398")
            canvas.drawText("${String.format(id, "%.1f", result.vo2)} ml/kg/menit", 50f, 290f, paint)
            canvas.drawText("${result.formattedDuration()} menit", 300f, 290f, paint)

            paint.textSize = 12f
            paint.color = Color.parseColor("#0F172A")
            canvas.drawText("KECEPATAN MAKSIMAL:", 50f, 330f, paint)
            canvas.drawText("JARAK TEMPUH:", 300f, 330f, paint)

            paint.textSize = 20f
            paint.color = Color.parseColor("#006398")
            canvas.drawText("${String.format(id, "%.1f", maxSpeed)} km/jam", 50f, 360f, paint)
            canvas.drawText("$totalDistance meter", 300f, 360f, paint)

            // Table Breakdown Header
            paint.color = Color.parseColor("#0F172A")
            paint.textSize = 14f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("RINCIAN STAGE & SHUTTLE", 50f, 410f, paint)

            var yPos = 440f
            paint.color = Color.parseColor("#707881")
            paint.textSize = 11f
            paint.typeface = Typeface.DEFAULT
            canvas.drawText("Stage", 50f, yPos, paint)
            canvas.drawText("Pencapaian Shuttle", 150f, yPos, paint)
            canvas.drawText("Kecepatan", 320f, yPos, paint)
            canvas.drawText("Durasi", 450f, yPos, paint)

            paint.color = Color.parseColor("#DBE3EE")
            canvas.drawLine(50f, yPos + 8f, 545f, yPos + 8f, paint)
            yPos += 30f

            val breakdown = BeepTestEngine.getStageBreakdown(result.level, result.shuttle)
            paint.color = Color.parseColor("#0F172A")
            paint.textSize = 12f

            for (item in breakdown) {
                canvas.drawText("Stage ${item.stage}", 50f, yPos, paint)
                canvas.drawText("${item.completedShuttles} / ${item.maxShuttles} Shuttle", 150f, yPos, paint)
                canvas.drawText("${String.format(id, "%.1f", item.speedKmh)} km/jam", 320f, yPos, paint)
                canvas.drawText(item.durationFormatted(), 450f, yPos, paint)
                yPos += 26f
            }

            pdfDocument.finishPage(page)

            val dir = File(context.cacheProviderDir(), "exports").apply { mkdirs() }
            val file = File(dir, "BleepTest_${result.timestamp}.pdf")
            pdfDocument.writeTo(FileOutputStream(file))
            pdfDocument.close()

            shareFile(context, file, "application/pdf", "Bagikan Laporan PDF")
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Gagal mengekspor PDF: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun exportViewToPng(context: Context, view: View, filenamePrefix: String = "BleepTest") {
        try {
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            view.draw(canvas)

            val dir = File(context.cacheProviderDir(), "exports").apply { mkdirs() }
            val file = File(dir, "${filenamePrefix}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            shareFile(context, file, "image/png", "Bagikan Laporan Gambar PNG")
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Gagal mengekspor PNG: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun Context.cacheProviderDir(): File = cacheDir

    private fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }
}
