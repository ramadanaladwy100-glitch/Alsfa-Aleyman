package com.example.utils

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.local.entities.CustomerEntity
import com.example.data.local.entities.CustomerPaymentEntity
import com.example.data.local.entities.InvoiceEntity
import com.example.data.local.entities.InvoiceItemEntity
import com.example.data.local.entities.ProductReturnEntity
import com.example.data.local.entities.StoreSettingsEntity
import java.io.File
import java.io.FileOutputStream
import java.io.FileInputStream

object InvoiceUtils {

    fun generateShareableText(
        invoice: InvoiceEntity,
        items: List<InvoiceItemEntity>,
        settings: StoreSettingsEntity
    ): String {
        val sb = StringBuilder()
        sb.appendLine("🧾 *فاتورة مبيعات - ${settings.storeName}*")
        sb.appendLine("👤 صاحب المحل: ${settings.ownerName}")
        if (settings.phone.isNotBlank()) sb.appendLine("📞 هاتف: ${settings.phone}")
        if (settings.address.isNotBlank()) sb.appendLine("📍 العنوان: ${settings.address}")
        sb.appendLine("━━━━━━━━━━━━━━━━━━━")
        sb.appendLine("🔹 رقم الفاتورة: ${invoice.invoiceNumber}")
        sb.appendLine("📅 التاريخ: ${FormatUtils.formatDate(invoice.date)}")
        sb.appendLine("👤 العميل: ${invoice.customerName}")
        if (invoice.customerPhone.isNotBlank()) {
            sb.appendLine("📱 هاتف العميل: ${invoice.customerPhone}")
        }
        sb.appendLine("━━━━━━━━━━━━━━━━━━━")
        sb.appendLine("📋 *تفاصيل الأصناف:*")
        items.forEachIndexed { index, item ->
            val total = FormatUtils.formatMoney(item.totalSell, settings.currency)
            sb.appendLine("${index + 1}. *${item.productName}*")
            sb.appendLine("   الكمية: ${FormatUtils.formatQuantity(item.quantity, item.unit)} × ${FormatUtils.formatMoney(item.sellPrice, settings.currency)} = $total")
        }
        sb.appendLine("━━━━━━━━━━━━━━━━━━━")
        sb.appendLine("💰 *إجمالي المشتريات:* ${FormatUtils.formatMoney(invoice.totalAmount, settings.currency)}")
        sb.appendLine("💵 *المبلغ المدفوع:* ${FormatUtils.formatMoney(invoice.paidAmount, settings.currency)}")
        if (invoice.remainingAmount > 0) {
            sb.appendLine("⚠️ *المبلغ المتبقي (آجل):* ${FormatUtils.formatMoney(invoice.remainingAmount, settings.currency)}")
        }
        val statusArabic = when (invoice.paymentType) {
            "CASH" -> "خالصة الدفع (نقدي)"
            "DEBT" -> "آجل بالكامل"
            else -> "مدفوع جزئيًا"
        }
        sb.appendLine("🏷️ *حالة الفاتورة:* $statusArabic")
        if (invoice.notes.isNotBlank()) {
            sb.appendLine("📝 *ملاحظات:* ${invoice.notes}")
        }
        sb.appendLine("━━━━━━━━━━━━━━━━━━━")
        sb.appendLine(settings.invoiceFooter)
        return sb.toString()
    }

    fun shareTextInvoice(context: Context, text: String, recipientPhone: String? = null) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            if (!recipientPhone.isNullOrBlank()) {
                val cleanPhone = recipientPhone.replace(Regex("[^0-9]"), "")
                putExtra("jid", "$cleanPhone@s.whatsapp.net")
            }
        }
        val chooser = Intent.createChooser(intent, "مشاركة الفاتورة عبر:")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun generateAndShareInvoiceImage(
        context: Context,
        invoice: InvoiceEntity,
        items: List<InvoiceItemEntity>,
        settings: StoreSettingsEntity
    ): File? {
        try {
            val width = 720
            val rowHeight = 70
            val headerHeight = 360
            val footerHeight = 340
            val height = headerHeight + (items.size * rowHeight) + footerHeight

            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)

            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(20, 30, 45)
                textSize = 28f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }

            // Header Background
            val headerPaint = Paint().apply {
                color = Color.rgb(15, 118, 110) // Emerald Theme
            }
            canvas.drawRect(0f, 0f, width.toFloat(), 150f, headerPaint)

            // Store Name
            paint.color = Color.WHITE
            paint.textSize = 38f
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(settings.storeName, width / 2f, 65f, paint)

            paint.textSize = 22f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText("صاحب المحل: ${settings.ownerName}", width / 2f, 105f, paint)
            if (settings.phone.isNotBlank()) {
                canvas.drawText("هاتف: ${settings.phone}", width / 2f, 135f, paint)
            }

            // Invoice Meta Box
            val metaPaint = Paint().apply {
                color = Color.rgb(243, 244, 246)
            }
            canvas.drawRoundRect(24f, 165f, width - 24f, 320f, 16f, 16f, metaPaint)

            paint.color = Color.rgb(30, 41, 59)
            paint.textSize = 22f
            paint.textAlign = Paint.Align.RIGHT
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

            canvas.drawText("رقم الفاتورة: ${invoice.invoiceNumber}", width - 50f, 205f, paint)
            canvas.drawText("التاريخ: ${FormatUtils.formatDate(invoice.date)}", width - 50f, 245f, paint)
            canvas.drawText("العميل: ${invoice.customerName}", width - 50f, 285f, paint)

            if (invoice.customerPhone.isNotBlank()) {
                paint.textAlign = Paint.Align.LEFT
                canvas.drawText("هاتف: ${invoice.customerPhone}", 50f, 285f, paint)
                paint.textAlign = Paint.Align.RIGHT
            }

            // Table Header
            val tableHeaderPaint = Paint().apply {
                color = Color.rgb(226, 232, 240)
            }
            canvas.drawRect(24f, 335f, width - 24f, 385f, tableHeaderPaint)

            paint.color = Color.rgb(15, 23, 42)
            paint.textSize = 20f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

            canvas.drawText("الصنف", width - 40f, 368f, paint)
            canvas.drawText("الكمية", width - 340f, 368f, paint)
            canvas.drawText("السعر", width - 480f, 368f, paint)
            canvas.drawText("الإجمالي", 50f, 368f, paint)

            // Table Rows
            var currentY = 425f
            val linePaint = Paint().apply {
                color = Color.rgb(241, 245, 249)
                strokeWidth = 2f
            }

            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            items.forEach { item ->
                paint.color = Color.rgb(30, 41, 59)
                paint.textAlign = Paint.Align.RIGHT
                val shortName = if (item.productName.length > 22) item.productName.take(20) + ".." else item.productName
                canvas.drawText(shortName, width - 40f, currentY, paint)
                canvas.drawText(FormatUtils.formatQuantity(item.quantity, item.unit), width - 340f, currentY, paint)
                canvas.drawText(FormatUtils.formatMoney(item.sellPrice, ""), width - 480f, currentY, paint)

                paint.textAlign = Paint.Align.LEFT
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText(FormatUtils.formatMoney(item.totalSell, settings.currency), 50f, currentY, paint)
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)

                canvas.drawLine(24f, currentY + 20f, width - 24f, currentY + 20f, linePaint)
                currentY += rowHeight
            }

            // Summary Totals Box
            currentY += 20f
            val summaryBg = Paint().apply {
                color = Color.rgb(240, 253, 244)
            }
            canvas.drawRoundRect(24f, currentY, width - 24f, currentY + 160f, 16f, 16f, summaryBg)

            paint.textAlign = Paint.Align.RIGHT
            paint.textSize = 24f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.color = Color.rgb(21, 128, 61)
            canvas.drawText("إجمالي المشتريات:", width - 50f, currentY + 45f, paint)
            paint.textAlign = Paint.Align.LEFT
            canvas.drawText(FormatUtils.formatMoney(invoice.totalAmount, settings.currency), 50f, currentY + 45f, paint)

            paint.textAlign = Paint.Align.RIGHT
            paint.color = Color.rgb(30, 41, 59)
            paint.textSize = 21f
            canvas.drawText("المبلغ المدفوع:", width - 50f, currentY + 90f, paint)
            paint.textAlign = Paint.Align.LEFT
            canvas.drawText(FormatUtils.formatMoney(invoice.paidAmount, settings.currency), 50f, currentY + 90f, paint)

            if (invoice.remainingAmount > 0) {
                paint.textAlign = Paint.Align.RIGHT
                paint.color = Color.rgb(220, 38, 38)
                canvas.drawText("المبلغ المتبقي (آجل):", width - 50f, currentY + 135f, paint)
                paint.textAlign = Paint.Align.LEFT
                canvas.drawText(FormatUtils.formatMoney(invoice.remainingAmount, settings.currency), 50f, currentY + 135f, paint)
            }

            // Footer
            currentY += 190f
            paint.color = Color.rgb(100, 116, 139)
            paint.textSize = 20f
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            canvas.drawText(settings.invoiceFooter, width / 2f, currentY, paint)

            // Save to Cache File
            val cacheDir = File(context.cacheDir, "invoices").apply { mkdirs() }
            val file = File(cacheDir, "invoice_${invoice.invoiceNumber.replace("#", "")}.png")
            val out = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
            out.close()

            // Trigger Share Intent
            val contentUri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_TEXT, generateShareableText(invoice, items, settings))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "مشاركة صورة الفاتورة")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)

            return file
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "حدث خطأ أثناء إنشاء الصورة: ${e.message}", Toast.LENGTH_SHORT).show()
            return null
        }
    }

    fun generateAndShareInvoicePdf(
        context: Context,
        invoice: InvoiceEntity,
        items: List<InvoiceItemEntity>,
        settings: StoreSettingsEntity
    ): File? {
        try {
            val pdfDoc = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdfDoc.startPage(pageInfo)
            val canvas = page.canvas

            val paint = Paint(Paint.ANTI_ALIAS_FLAG)

            // Header Banner
            paint.color = Color.rgb(15, 118, 110)
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 90f, paint)

            paint.color = Color.WHITE
            paint.textSize = 24f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(settings.storeName, pageWidth / 2f, 40f, paint)

            paint.textSize = 14f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText("صاحب المحل: ${settings.ownerName}  |  هاتف: ${settings.phone}", pageWidth / 2f, 65f, paint)

            // Info Box
            val bgPaint = Paint().apply { color = Color.rgb(245, 245, 245) }
            canvas.drawRoundRect(20f, 105f, pageWidth - 20f, 185f, 8f, 8f, bgPaint)

            paint.color = Color.rgb(30, 41, 59)
            paint.textSize = 13f
            paint.textAlign = Paint.Align.RIGHT
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

            canvas.drawText("رقم الفاتورة: ${invoice.invoiceNumber}", pageWidth - 35f, 130f, paint)
            canvas.drawText("التاريخ: ${FormatUtils.formatDate(invoice.date)}", pageWidth - 35f, 152f, paint)
            canvas.drawText("العميل: ${invoice.customerName} ${if (invoice.customerPhone.isNotBlank()) "(${invoice.customerPhone})" else ""}", pageWidth - 35f, 174f, paint)

            // Table Header
            paint.color = Color.rgb(220, 230, 240)
            canvas.drawRect(20f, 200f, pageWidth - 20f, 225f, paint)

            paint.color = Color.BLACK
            paint.textSize = 12f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("الصنف", pageWidth - 30f, 217f, paint)
            canvas.drawText("الكمية", pageWidth - 260f, 217f, paint)
            canvas.drawText("السعر", pageWidth - 360f, 217f, paint)
            canvas.drawText("الإجمالي", 35f, 217f, paint)

            var y = 245f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            val linePaint = Paint().apply { color = Color.rgb(230, 230, 230); strokeWidth = 1f }

            items.forEach { item ->
                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText(item.productName, pageWidth - 30f, y, paint)
                canvas.drawText(FormatUtils.formatQuantity(item.quantity, item.unit), pageWidth - 260f, y, paint)
                canvas.drawText(FormatUtils.formatMoney(item.sellPrice, ""), pageWidth - 360f, y, paint)

                paint.textAlign = Paint.Align.LEFT
                canvas.drawText(FormatUtils.formatMoney(item.totalSell, settings.currency), 35f, y, paint)

                canvas.drawLine(20f, y + 10f, pageWidth - 20f, y + 10f, linePaint)
                y += 30f
            }

            // Totals
            y += 20f
            val totPaint = Paint().apply { color = Color.rgb(240, 253, 244) }
            canvas.drawRoundRect(20f, y, pageWidth - 20f, y + 90f, 8f, 8f, totPaint)

            paint.color = Color.rgb(21, 128, 61)
            paint.textSize = 14f
            paint.textAlign = Paint.Align.RIGHT
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("إجمالي الفاتورة:", pageWidth - 35f, y + 28f, paint)
            paint.textAlign = Paint.Align.LEFT
            canvas.drawText(FormatUtils.formatMoney(invoice.totalAmount, settings.currency), 35f, y + 28f, paint)

            paint.color = Color.rgb(30, 41, 59)
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText("المدفوع:", pageWidth - 35f, y + 54f, paint)
            paint.textAlign = Paint.Align.LEFT
            canvas.drawText(FormatUtils.formatMoney(invoice.paidAmount, settings.currency), 35f, y + 54f, paint)

            if (invoice.remainingAmount > 0) {
                paint.color = Color.rgb(220, 38, 38)
                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText("المتبقي (آجل):", pageWidth - 35f, y + 80f, paint)
                paint.textAlign = Paint.Align.LEFT
                canvas.drawText(FormatUtils.formatMoney(invoice.remainingAmount, settings.currency), 35f, y + 80f, paint)
            }

            // Footer
            y += 120f
            paint.color = Color.GRAY
            paint.textSize = 12f
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(settings.invoiceFooter, pageWidth / 2f, y, paint)

            pdfDoc.finishPage(page)

            val cacheDir = File(context.cacheDir, "pdf_invoices").apply { mkdirs() }
            val file = File(cacheDir, "invoice_${invoice.invoiceNumber.replace("#", "")}.pdf")
            val out = FileOutputStream(file)
            pdfDoc.writeTo(out)
            out.flush()
            out.close()
            pdfDoc.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "مشاركة ملف PDF للفاتورة")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)

            return file
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "فشل إنشاء ملف PDF: ${e.message}", Toast.LENGTH_SHORT).show()
            return null
        }
    }

    fun printInvoice(
        context: Context,
        invoice: InvoiceEntity,
        items: List<InvoiceItemEntity>,
        settings: StoreSettingsEntity
    ) {
        val pdfFile = generateAndShareInvoicePdf(context, invoice, items, settings) ?: return
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            Toast.makeText(context, "الطباعة غير مدعومة على هذا الجهاز", Toast.LENGTH_SHORT).show()
            return
        }

        val printAdapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: android.os.Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("فاتورة_${invoice.invoiceNumber}.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                try {
                    val input = FileInputStream(pdfFile)
                    val output = FileOutputStream(destination?.fileDescriptor)
                    val buffer = ByteArray(1024)
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } >= 0) {
                        output.write(buffer, 0, bytesRead)
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    input.close()
                    output.close()
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }

        printManager.print("فاتورة_${invoice.invoiceNumber}", printAdapter, PrintAttributes.Builder().build())
    }

    // --- Customer Statement Utilities ---
    fun generateCustomerStatementText(
        customer: CustomerEntity,
        invoices: List<InvoiceEntity>,
        payments: List<CustomerPaymentEntity>,
        returns: List<ProductReturnEntity>,
        latestInvoice: InvoiceEntity?,
        latestInvoiceItems: List<InvoiceItemEntity>,
        settings: StoreSettingsEntity
    ): String {
        val sb = StringBuilder()
        sb.appendLine("📋 *كشف حساب عميل - ${settings.storeName}*")
        sb.appendLine("👤 صاحب المحل: ${settings.ownerName}")
        if (settings.phone.isNotBlank()) sb.appendLine("📞 هاتف المحل: ${settings.phone}")
        sb.appendLine("━━━━━━━━━━━━━━━━━━━")
        sb.appendLine("👤 *العميل:* ${customer.name}")
        if (customer.phone.isNotBlank()) sb.appendLine("📱 *الهاتف:* ${customer.phone}")
        if (customer.address.isNotBlank()) sb.appendLine("📍 *العنوان:* ${customer.address}")
        sb.appendLine("📅 *تاريخ التقرير:* ${FormatUtils.formatDate(System.currentTimeMillis())}")
        sb.appendLine("━━━━━━━━━━━━━━━━━━━")
        sb.appendLine("💰 *الموقف المالي الحالي:*")
        sb.appendLine("• إجمالي المشتريات: ${FormatUtils.formatMoney(customer.totalPurchases, settings.currency)}")
        sb.appendLine("• إجمالي المسدد: ${FormatUtils.formatMoney(customer.totalPaid, settings.currency)}")
        if (customer.totalDebt > 0) {
            sb.appendLine("⚠️ *المبلغ المستحق (المديونية الحالية):* ${FormatUtils.formatMoney(customer.totalDebt, settings.currency)}")
        } else {
            sb.appendLine("✅ *الحساب خالص (لا توجد مديونية)*")
        }
        sb.appendLine("━━━━━━━━━━━━━━━━━━━")

        // Latest Invoice Breakdown
        if (latestInvoice != null) {
            sb.appendLine("🧾 *تفاصيل آخر فاتورة (${latestInvoice.invoiceNumber}):*")
            sb.appendLine("📅 التاريخ: ${FormatUtils.formatDate(latestInvoice.date)}")
            if (latestInvoiceItems.isNotEmpty()) {
                sb.appendLine("📦 *الأصناف المشتراة في آخر فاتورة:*")
                latestInvoiceItems.forEachIndexed { index, item ->
                    val total = FormatUtils.formatMoney(item.totalSell, settings.currency)
                    sb.appendLine(" ${index + 1}. ${item.productName} (${FormatUtils.formatQuantity(item.quantity, item.unit)} × ${FormatUtils.formatMoney(item.sellPrice, settings.currency)} = $total)")
                }
            }
            sb.appendLine("💵 إجمالي الفاتورة: ${FormatUtils.formatMoney(latestInvoice.totalAmount, settings.currency)} | المدفوع: ${FormatUtils.formatMoney(latestInvoice.paidAmount, settings.currency)}")
            if (latestInvoice.remainingAmount > 0) {
                sb.appendLine("⚠️ المتبقي منها: ${FormatUtils.formatMoney(latestInvoice.remainingAmount, settings.currency)}")
            }
            sb.appendLine("━━━━━━━━━━━━━━━━━━━")
        }

        // Invoices Summary
        if (invoices.isNotEmpty()) {
            sb.appendLine("📜 *سجل الفواتير (${invoices.size} فاتورة):*")
            invoices.take(6).forEach { inv ->
                val dateStr = FormatUtils.formatDate(inv.date)
                val totalStr = FormatUtils.formatMoney(inv.totalAmount, settings.currency)
                val remStr = if (inv.remainingAmount > 0) " (متبقي: ${FormatUtils.formatMoney(inv.remainingAmount, settings.currency)})" else " (خالص)"
                sb.appendLine("• فاتورة ${inv.invoiceNumber} بتاريـخ $dateStr بمبلغ $totalStr $remStr")
            }
            if (invoices.size > 6) {
                sb.appendLine("• ... وعدد ${invoices.size - 6} فواتير أخرى")
            }
            sb.appendLine("━━━━━━━━━━━━━━━━━━━")
        }

        // Payments Summary
        if (payments.isNotEmpty()) {
            sb.appendLine("💵 *سجل دفعات السداد (${payments.size} دفعة):*")
            payments.take(6).forEach { pay ->
                val dateStr = FormatUtils.formatDate(pay.date)
                val amountStr = FormatUtils.formatMoney(pay.amount, settings.currency)
                val noteStr = if (pay.notes.isNotBlank()) " - ${pay.notes}" else ""
                sb.appendLine("• سداد $amountStr بتاريخ $dateStr$noteStr")
            }
            sb.appendLine("━━━━━━━━━━━━━━━━━━━")
        }

        sb.appendLine("نسعد بخدمتكم دائماً 🙏")
        sb.appendLine(settings.invoiceFooter)
        return sb.toString()
    }

    fun shareCustomerStatement(context: Context, text: String, phone: String? = null) {
        shareTextInvoice(context, text, phone)
    }
}
