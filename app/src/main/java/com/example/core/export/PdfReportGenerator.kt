package com.example.core.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.core.util.Formatters
import com.example.domain.model.CustomerProfile
import com.example.domain.model.MemoRecord
import com.example.domain.model.MonthlyServiceLine
import com.example.domain.model.MonthlySummaryReport
import com.example.domain.model.PaymentRecord
import com.example.domain.model.ShopSettings
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object PdfReportGenerator {

    private fun exportDir(context: Context): File =
        File(context.cacheDir, "exports").apply { mkdirs() }

    fun generateMemoPdf(context: Context, memo: MemoRecord, settings: ShopSettings): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        drawSingleInvoice(page.canvas, 32f, 32f, 531f, memo, settings)
        doc.finishPage(page)

        val file = File(exportDir(context), "HridoyTelecom_Memo_${memo.memoNumber}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    /**
     * Monthly package: A4 Landscape (842 x 595), two invoices per page.
     */
    fun generateMonthlyPackagePdf(
        context: Context,
        yearMonth: String,
        memos: List<MemoRecord>,
        settings: ShopSettings
    ): File {
        val doc = PdfDocument()
        val pairs = memos.chunked(2)
        pairs.forEachIndexed { pageIndex, pair ->
            val pageInfo = PdfDocument.PageInfo.Builder(842, 595, pageIndex + 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            drawSingleInvoice(canvas, 24f, 24f, 382f, pair[0], settings)
            if (pair.size > 1) {
                val divider = Paint().apply {
                    color = Color.LTGRAY
                    strokeWidth = 1f
                }
                canvas.drawLine(421f, 20f, 421f, 575f, divider)
                drawSingleInvoice(canvas, 436f, 24f, 382f, pair[1], settings)
            }
            doc.finishPage(page)
        }

        val file = File(exportDir(context), "HridoyTelecom_Package_${yearMonth}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    /**
     * Customer Monthly Work Summary PDF:
     * Strictly shows Service Name, Quantity, Total Amount, and Total Work Amount ONLY.
     */
    fun generateMonthlyWorkSummaryPdf(
        context: Context,
        customer: CustomerProfile,
        yearMonth: String,
        services: List<MonthlyServiceLine>,
        totalWorkAmount: Double,
        settings: ShopSettings
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0A4D3C")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val boldPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#334155")
            textSize = 12f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        var y = 48f
        c.drawText(settings.shopName, 40f, y, titlePaint)
        y += 20f
        c.drawText("Monthly Work Summary • ${Formatters.formatYearMonthDisplay(yearMonth)}", 40f, y, boldPaint)
        y += 18f
        c.drawText("Customer: ${customer.fullName} (${customer.customerCode}) • ${customer.mobileNumber}", 40f, y, bodyPaint)
        y += 14f
        c.drawLine(40f, y, 555f, y, linePaint)
        y += 24f

        c.drawText("Service Name", 40f, y, boldPaint)
        c.drawText("Quantity", 340f, y, boldPaint)
        c.drawText("Total Amount", 455f, y, boldPaint)
        y += 10f
        c.drawLine(40f, y, 555f, y, linePaint)
        y += 20f

        services.forEach { item ->
            c.drawText(item.serviceName, 40f, y, bodyPaint)
            c.drawText("${item.quantity}", 355f, y, bodyPaint)
            c.drawText(Formatters.formatTaka(item.totalAmount), 455f, y, bodyPaint)
            y += 22f
        }

        y += 12f
        c.drawLine(40f, y, 555f, y, linePaint)
        y += 24f
        c.drawText("Total Work Amount:", 40f, y, titlePaint)
        c.drawText(Formatters.formatTaka(totalWorkAmount), 430f, y, titlePaint)

        doc.finishPage(page)
        val file = File(exportDir(context), "WorkSummary_${customer.customerCode}_${yearMonth}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun generatePaymentReceiptPdf(
        context: Context,
        payment: PaymentRecord,
        settings: ShopSettings
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 520, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0A4D3C")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val boldPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#334155")
            textSize = 12f
        }

        var y = 46f
        c.drawText(settings.shopName, 40f, y, titlePaint)
        y += 20f
        c.drawText("Official Payment Receipt", 40f, y, boldPaint)
        y += 22f
        c.drawText("Receipt ID: ${payment.id.take(8).uppercase()}", 40f, y, bodyPaint)
        y += 18f
        c.drawText("Date (Asia/Dhaka): ${Formatters.formatDhakaDateTime(payment.createdAtMillis)}", 40f, y, bodyPaint)
        y += 18f
        c.drawText("Customer: ${payment.customerName} (${payment.customerCode})", 40f, y, bodyPaint)
        y += 18f
        c.drawText("Amount Paid: ${Formatters.formatTaka(payment.amount)} via ${payment.method.name}", 40f, y, boldPaint)
        if (!payment.transactionRef.isNullOrBlank()) {
            y += 18f
            c.drawText("Ref: ${payment.transactionRef}", 40f, y, bodyPaint)
        }
        y += 24f
        c.drawText("FIFO Invoice Allocations:", 40f, y, boldPaint)
        y += 18f
        payment.allocations.forEach { alloc ->
            c.drawText("• Memo #${alloc.memoNumber}: ${Formatters.formatTaka(alloc.allocatedAmount)}", 50f, y, bodyPaint)
            y += 18f
        }

        doc.finishPage(page)
        val file = File(exportDir(context), "PaymentReceipt_${payment.id.take(8)}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun generateMonthlyAccountingPdf(
        context: Context,
        report: MonthlySummaryReport,
        memos: List<MemoRecord>,
        settings: ShopSettings
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0A4D3C")
            textSize = 19f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val boldPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#334155")
            textSize = 11f
        }

        var y = 44f
        c.drawText("${settings.shopName} — Monthly Accounting", 36f, y, titlePaint)
        y += 20f
        c.drawText("Month: ${Formatters.formatYearMonthDisplay(report.yearMonth)}", 36f, y, boldPaint)
        y += 18f
        c.drawText("Memo Count: ${report.memoCount} | Work: ${Formatters.formatTaka(report.workAmount)}", 36f, y, bodyPaint)
        y += 16f
        c.drawText("Collection: ${Formatters.formatTaka(report.totalCollection)} | Outstanding Due: ${Formatters.formatTaka(report.outstandingDue)}", 36f, y, bodyPaint)
        y += 16f
        val carryText = if (report.carryForwardApproved) {
            "Prior Month Carry-Forward Approved (${Formatters.formatTaka(report.previousMonthOutstanding)})"
        } else {
            "Carry-Forward Pending Admin Approval"
        }
        c.drawText(carryText, 36f, y, bodyPaint)
        y += 24f

        memos.take(28).forEach { m ->
            c.drawText("#${m.memoNumber} • ${m.customerName} • Total ${Formatters.formatTaka(m.grandTotal)} • Due ${Formatters.formatTaka(m.dueAmount)}", 36f, y, bodyPaint)
            y += 17f
        }

        doc.finishPage(page)
        val file = File(exportDir(context), "Accounting_${report.yearMonth}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun generateMonthlyAccountingCsv(
        context: Context,
        report: MonthlySummaryReport,
        memos: List<MemoRecord>
    ): File {
        val sb = StringBuilder()
        sb.appendLine("Month,MemoNumber,CustomerCode,CustomerName,Mobile,Subtotal,Discount,GrandTotal,Paid,Due,Status,DateDhaka")
        memos.forEach { m ->
            val totalDisc = m.discount + m.fridayDiscount + m.loyaltyDiscount
            sb.appendLine(
                "${report.yearMonth},${m.memoNumber},${m.customerCode},\"${m.customerName.replace("\"", "\"\"")}\",${m.customerMobile},${m.subtotal},$totalDisc,${m.grandTotal},${m.paidAmount},${m.dueAmount},${m.status.name},\"${Formatters.formatDhakaDateTime(m.createdAtMillis)}\""
            )
        }
        val file = File(exportDir(context), "Accounting_${report.yearMonth}.csv")
        file.writeText(sb.toString())
        return file
    }

    fun printPdfFile(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    private fun drawSingleInvoice(
        c: Canvas,
        left: Float,
        top: Float,
        width: Float,
        memo: MemoRecord,
        settings: ShopSettings
    ) {
        val brandPaint = Paint().apply {
            color = Color.parseColor("#0A4D3C")
            textSize = if (width < 420f) 14f else 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val boldPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = if (width < 420f) 10f else 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#334155")
            textSize = if (width < 420f) 9.5f else 11f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        val step = if (width < 420f) 14f else 18f
        var y = top + 16f
        c.drawText(settings.shopName, left, y, brandPaint)
        y += step
        c.drawText("${settings.shopMobile} • ${settings.shopAddress}", left, y, bodyPaint)
        y += step
        c.drawLine(left, y, left + width, y, linePaint)
        y += step

        c.drawText("Memo #${memo.memoNumber} (${memo.status.name})", left, y, boldPaint)
        y += step
        c.drawText("Date: ${Formatters.formatDhakaDateTime(memo.createdAtMillis)}", left, y, bodyPaint)
        y += step
        c.drawText("Customer: ${memo.customerName} (${memo.customerCode})", left, y, bodyPaint)
        y += step
        c.drawText("Mobile: ${memo.customerMobile}", left, y, bodyPaint)
        if (!memo.companyName.isNullOrBlank()) {
            y += step
            c.drawText("Company: ${memo.companyName}", left, y, bodyPaint)
        }
        y += 8f
        c.drawLine(left, y, left + width, y, linePaint)
        y += step

        c.drawText("Service", left, y, boldPaint)
        c.drawText("Qty×Rate", left + width * 0.50f, y, boldPaint)
        c.drawText("Total", left + width * 0.80f, y, boldPaint)
        y += 6f
        c.drawLine(left, y, left + width, y, linePaint)
        y += step

        memo.items.forEach { item ->
            c.drawText(item.serviceName.take(22), left, y, bodyPaint)
            c.drawText("${item.quantity}×${Formatters.formatTaka(item.unitRate)}", left + width * 0.50f, y, bodyPaint)
            c.drawText(Formatters.formatTaka(item.lineTotal), left + width * 0.80f, y, bodyPaint)
            y += step
        }

        y += 4f
        c.drawLine(left, y, left + width, y, linePaint)
        y += step
        c.drawText("Subtotal: ${Formatters.formatTaka(memo.subtotal)}", left, y, bodyPaint)
        val totalDiscount = memo.discount + memo.fridayDiscount + memo.loyaltyDiscount
        if (totalDiscount > 0.0) {
            y += step
            c.drawText("Discount: -${Formatters.formatTaka(totalDiscount)}", left, y, bodyPaint)
        }
        y += step
        c.drawText("Grand Total: ${Formatters.formatTaka(memo.grandTotal)}", left, y, boldPaint)
        y += step
        c.drawText("Paid: ${Formatters.formatTaka(memo.paidAmount)}   |   Due: ${Formatters.formatTaka(memo.dueAmount)}", left, y, boldPaint)
    }
}
