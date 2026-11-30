package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import com.example.R
import com.example.domain.model.BusinessProfile
import com.example.domain.model.InvoiceRecord
import java.io.File
import java.io.FileOutputStream

object PdfInvoiceGenerator {

    private const val PAGE_WIDTH = 595 // A4 width in points (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height in points

    fun generateInvoicePdf(
        context: Context,
        business: BusinessProfile,
        invoice: InvoiceRecord
    ): File {
        val dir = File(context.filesDir, "invoices").apply {
            if (!exists()) mkdirs()
        }
        val safeFileName = "${invoice.invoiceNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")}.pdf"
        val outFile = File(dir, safeFileName)

        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        drawInvoicePage(context, canvas, business, invoice)

        document.finishPage(page)
        FileOutputStream(outFile).use { fos ->
            document.writeTo(fos)
        }
        document.close()
        return outFile
    }

    private fun drawInvoicePage(
        context: Context,
        canvas: Canvas,
        business: BusinessProfile,
        invoice: InvoiceRecord
    ) {
        val navyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0D2C49") }
        val greenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#128C47") }
        val lightBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F3F6FA") }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 11f
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D2C49")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 11.5f
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 10.5f
        }

        // White background
        canvas.drawColor(Color.WHITE)

        // Top Navy Banner
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 116f, navyPaint)
        canvas.drawRect(0f, 116f, PAGE_WIDTH.toFloat(), 122f, greenPaint)

        // Business Logo
        val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.img_poultry_logo)
        if (logoBitmap != null) {
            val destRect = RectF(32f, 24f, 96f, 88f)
            canvas.drawBitmap(logoBitmap, null, destRect, null)
            logoBitmap.recycle()
        }

        canvas.drawText(business.name, 112f, 48f, titlePaint)
        canvas.drawText(business.subtitle, 112f, 67f, subWhitePaint)
        canvas.drawText("${business.phone}  |  ${business.address}", 112f, 85f, subWhitePaint)

        // Invoice Badge on Top Right
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("INVOICE", PAGE_WIDTH - 32f, 48f, badgePaint)
        val invSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#86EFAC")
            textSize = 12f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("#${invoice.invoiceNumber}", PAGE_WIDTH - 32f, 68f, invSub)
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Date: ${invoice.date}", PAGE_WIDTH - 32f, 86f, datePaint)

        // Customer Details Box
        val customerBox = RectF(32f, 146f, PAGE_WIDTH - 32f, 238f)
        canvas.drawRoundRect(customerBox, 8f, 8f, lightBgPaint)
        canvas.drawRoundRect(customerBox, 8f, 8f, borderPaint)

        canvas.drawText("BILL TO / ग्राहक विवरण", 48f, 168f, headingPaint)
        canvas.drawText(invoice.customerName, 48f, 190f, boldBodyPaint)
        canvas.drawText("Mobile: ${invoice.customerPhone}", 48f, 208f, bodyPaint)
        canvas.drawText("Address: ${invoice.customerAddress}", 48f, 226f, bodyPaint)

        // Item Table Header
        val tableTop = 264f
        canvas.drawRoundRect(RectF(32f, tableTop, PAGE_WIDTH - 32f, tableTop + 34f), 6f, 6f, navyPaint)
        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Description / माल विवरण", 46f, tableTop + 21f, thPaint)
        canvas.drawText("Qty (Birds)", 280f, tableTop + 21f, thPaint)
        canvas.drawText("Rate", 385f, tableTop + 21f, thPaint)
        val rightTh = Paint(thPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("Amount", PAGE_WIDTH - 46f, tableTop + 21f, rightTh)

        // Item Row
        val rowTop = tableTop + 34f
        canvas.drawRect(32f, rowTop, PAGE_WIDTH - 32f, rowTop + 44f, borderPaint)
        canvas.drawText("Live Broiler Poultry Birds", 46f, rowTop + 26f, boldBodyPaint)
        canvas.drawText(formatNumber(invoice.quantity), 280f, rowTop + 26f, bodyPaint)
        canvas.drawText(formatInr(invoice.rate), 385f, rowTop + 26f, bodyPaint)
        val rightBody = Paint(boldBodyPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText(formatInr(invoice.totalAmount), PAGE_WIDTH - 46f, rowTop + 26f, rightBody)

        // Financial Summary Box
        val sumTop = rowTop + 72f
        val sumBox = RectF(260f, sumTop, PAGE_WIDTH - 32f, sumTop + 178f)
        canvas.drawRoundRect(sumBox, 8f, 8f, lightBgPaint)
        canvas.drawRoundRect(sumBox, 8f, 8f, borderPaint)

        var y = sumTop + 28f
        val labelX = 276f
        val valX = PAGE_WIDTH - 46f

        fun drawSummaryRow(label: String, value: String, paint: Paint = bodyPaint) {
            canvas.drawText(label, labelX, y, paint)
            val rp = Paint(paint).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText(value, valX, y, rp)
            y += 26f
        }

        drawSummaryRow("Today's Bill Amount:", formatInr(invoice.totalAmount))
        drawSummaryRow("Previous Balance:", formatInr(invoice.previousBalance))
        val combined = invoice.totalAmount + invoice.previousBalance
        drawSummaryRow("Total Outstanding:", formatInr(combined), boldBodyPaint)
        val greenValPaint = Paint(boldBodyPaint).apply { color = Color.parseColor("#128C47") }
        drawSummaryRow("Payment Received (${invoice.paymentMethod.name}):", "- ${formatInr(invoice.paymentReceived)}", greenValPaint)

        // Highlighted Remaining Balance Bar
        val balBar = RectF(268f, y - 6f, PAGE_WIDTH - 40f, y + 30f)
        val barColor = if (invoice.remainingBalance > 0) Color.parseColor("#FEECEC") else Color.parseColor("#E6F7EC")
        val barTextColor = if (invoice.remainingBalance > 0) Color.parseColor("#DC2626") else Color.parseColor("#128C47")
        canvas.drawRoundRect(balBar, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = barColor })
        val finalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = barTextColor
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Remaining Balance:", labelX, y + 17f, finalPaint)
        val finalRight = Paint(finalPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText(formatInr(invoice.remainingBalance), valX, y + 17f, finalRight)

        // Footer
        canvas.drawLine(32f, PAGE_HEIGHT - 96f, PAGE_WIDTH - 32f, PAGE_HEIGHT - 96f, borderPaint)
        canvas.drawText("Thank you for your business! / आपके व्यापार के लिए धन्यवाद!", 32f, PAGE_HEIGHT - 70f, headingPaint)
        canvas.drawText("Authorized Signature (${business.name})", PAGE_WIDTH - 220f, PAGE_HEIGHT - 46f, mutedPaint)
        canvas.drawText("Generated by Stock & Billing Manager", 32f, PAGE_HEIGHT - 46f, mutedPaint)
    }

    fun renderPdfFirstPageBitmap(file: File): Bitmap? {
        if (!file.exists()) return null
        return runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return null
                    renderer.openPage(0).use { page ->
                        val scale = 2
                        val bitmap = Bitmap.createBitmap(
                            page.width * scale,
                            page.height * scale,
                            Bitmap.Config.ARGB_8888
                        )
                        val canvas = Canvas(bitmap)
                        canvas.drawColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        }.getOrNull()
    }

    fun sharePdf(context: Context, file: File, invoiceNumber: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Invoice #$invoiceNumber")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Invoice PDF"))
    }

    fun openPdfExternal(context: Context, file: File): Boolean {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching {
            context.startActivity(viewIntent)
            true
        }.getOrDefault(false)
    }
}
