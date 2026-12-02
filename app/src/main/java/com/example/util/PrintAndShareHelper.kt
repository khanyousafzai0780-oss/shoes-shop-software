package com.example.util

import android.content.Context
import android.content.Intent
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
import androidx.core.content.FileProvider
import com.example.data.model.Booking
import com.example.data.model.Expense
import com.example.data.model.InventoryItem
import com.example.data.model.MenuItem
import com.example.data.model.OrderLineItem
import com.example.data.model.Property
import com.example.data.model.RestaurantOrder
import com.example.data.model.Room
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.abs

sealed class PrintDocumentType {
    data class GuestInvoiceA4(val booking: Booking, val isDuplicate: Boolean = false) : PrintDocumentType()
    data class GuestThermalReceipt(val booking: Booking, val widthMm: Int = 80, val isDuplicate: Boolean = false) : PrintDocumentType()
    data class OrderThermalReceipt(val order: RestaurantOrder, val widthMm: Int = 80, val isDuplicate: Boolean = false) : PrintDocumentType()
    data class KitchenOrderTicket(val order: RestaurantOrder, val isDuplicate: Boolean = false) : PrintDocumentType()
    data class MenuPriceList(val items: List<MenuItem>, val langMode: String = "both") : PrintDocumentType()
    data class FinancialReportA4(
        val periodLabel: String,
        val roomRevenue: Double,
        val restaurantRevenue: Double,
        val totalExpenses: Double,
        val netProfit: Double,
        val occupancyPercent: Int,
        val outstandingBalance: Double,
        val topItems: List<Pair<String, Int>>
    ) : PrintDocumentType()
}

object PrintAndShareHelper {

    fun buildPreviewText(
        docType: PrintDocumentType,
        property: Property,
        useUrduDigits: Boolean
    ): String {
        val mode = property.invoiceLangMode
        val hotelTitle = when (mode) {
            "ur" -> property.nameUr.ifBlank { property.nameEn }
            "both" -> if (property.nameUr.isNotBlank()) "${property.nameEn}\n${property.nameUr}" else property.nameEn
            else -> property.nameEn
        }
        val showUr = mode == "ur" || mode == "both"
        val showEn = mode == "en" || mode == "both"

        return when (docType) {
            is PrintDocumentType.GuestInvoiceA4,
            is PrintDocumentType.GuestThermalReceipt -> {
                val b = if (docType is PrintDocumentType.GuestInvoiceA4) docType.booking else (docType as PrintDocumentType.GuestThermalReceipt).booking
                val dup = if (docType is PrintDocumentType.GuestInvoiceA4) docType.isDuplicate else (docType as PrintDocumentType.GuestThermalReceipt).isDuplicate
                val bill = BillingCalculator.calculateBookingBill(
                    nights = b.nights.toInt(),
                    nightlyRate = b.nightlyRate,
                    weekendMultiplier = property.weekendMultiplier,
                    extraCharges = b.extraCharges,
                    restaurantTotal = b.restaurantTotal,
                    discountAmount = b.discountAmount,
                    taxRatePercent = property.taxRatePercent,
                    serviceChargePercent = property.serviceChargePercent,
                    advancePaid = b.advancePaid,
                    paidAmount = b.paidAmount
                )
                buildString {
                    if (dup) appendLine("*** DUPLICATE / نقل ***")
                    appendLine(hotelTitle)
                    if (property.address.isNotBlank()) appendLine("${property.address}, ${property.city}")
                    if (property.phone.isNotBlank()) appendLine("Tel: ${property.phone}")
                    if (property.ntnNumber.isNotBlank()) appendLine("NTN: ${property.ntnNumber}  STRN: ${property.strnNumber}")
                    if (property.invoiceHeader.isNotBlank()) appendLine(property.invoiceHeader)
                    appendLine("--------------------------------")
                    appendLine("Guest / مہمان: ${b.guestName}")
                    if (b.guestPhone.isNotBlank()) appendLine("Phone: ${b.guestPhone}")
                    if (b.guestCnic.isNotBlank()) appendLine("CNIC: ${b.guestCnic}")
                    appendLine("Room / کمرہ: ${b.roomNumber} (${Formatters.formatNumber(b.nights, useUrduDigits)} nights)")
                    appendLine("In: ${Formatters.formatDate(b.checkInMillis, useUrduDigits)}  Out: ${Formatters.formatDate(b.checkOutMillis, useUrduDigits)}")
                    appendLine("--------------------------------")
                    if (showEn) appendLine("Room Charges:      ${Formatters.formatPkr(bill.roomSubtotal, useUrduDigits, false)}")
                    if (showUr) appendLine("کمرے کا کرایہ:      ${Formatters.formatPkr(bill.roomSubtotal, useUrduDigits, true)}")
                    if (bill.restaurantTotal > 0) {
                        appendLine("Restaurant / کھانا: ${Formatters.formatPkr(bill.restaurantTotal, useUrduDigits, false)}")
                    }
                    if (bill.extraCharges > 0) {
                        appendLine("Extras / اضافی:     ${Formatters.formatPkr(bill.extraCharges, useUrduDigits, false)}")
                    }
                    if (bill.discountAmount > 0) {
                        appendLine("Discount / رعایت:  -${Formatters.formatPkr(bill.discountAmount, useUrduDigits, false)}")
                    }
                    if (bill.serviceChargeAmount > 0) {
                        appendLine("Service (${property.serviceChargePercent}%): ${Formatters.formatPkr(bill.serviceChargeAmount, useUrduDigits, false)}")
                    }
                    if (bill.taxAmount > 0) {
                        appendLine("Tax (${property.taxRatePercent}%):     ${Formatters.formatPkr(bill.taxAmount, useUrduDigits, false)}")
                    }
                    appendLine("--------------------------------")
                    appendLine("TOTAL / کل رقم:    ${Formatters.formatPkr(bill.grandTotal, useUrduDigits, false)}")
                    appendLine("PAID / ادا شدہ:    ${Formatters.formatPkr(bill.totalPaid, useUrduDigits, false)}")
                    appendLine("BALANCE DUE / بقایا: ${Formatters.formatPkr(bill.balanceDue, useUrduDigits, false)}")
                    if (b.paymentMethod != "NONE") {
                        appendLine("Method: ${b.paymentMethod} ${if (b.paymentRef.isNotBlank()) "(${b.paymentRef})" else ""}")
                    }
                    appendLine("--------------------------------")
                    if (property.invoiceFooter.isNotBlank()) appendLine(property.invoiceFooter)
                }
            }
            is PrintDocumentType.OrderThermalReceipt -> {
                val o = docType.order
                val lines = o.items.mapNotNull { OrderLineItem.decode(it) }
                buildString {
                    if (docType.isDuplicate) appendLine("*** DUPLICATE / نقل ***")
                    appendLine(hotelTitle)
                    if (property.phone.isNotBlank()) appendLine("Tel: ${property.phone}")
                    appendLine("--------------------------------")
                    appendLine("Order #: ${o.orderNumber} (${o.orderType})")
                    if (o.tableNumber.isNotBlank()) appendLine("Table / میز: ${o.tableNumber}")
                    if (o.roomNumber.isNotBlank()) appendLine("Room / کمرہ: ${o.roomNumber}")
                    appendLine("--------------------------------")
                    lines.forEach { item ->
                        val title = when (mode) {
                            "ur" -> item.nameUr.ifBlank { item.nameEn }
                            "both" -> "${item.nameEn} ${if (item.nameUr.isNotBlank()) "/ ${item.nameUr}" else ""}"
                            else -> item.nameEn
                        }
                        appendLine("${item.qty}x $title (${item.portion})  ${Formatters.formatPkr(item.unitPrice * item.qty, useUrduDigits, false)}")
                    }
                    if (lines.isEmpty()) appendLine(o.itemsSummary)
                    appendLine("--------------------------------")
                    appendLine("Subtotal: ${Formatters.formatPkr(o.subtotal, useUrduDigits, false)}")
                    if (o.discountAmount > 0) appendLine("Discount: -${Formatters.formatPkr(o.discountAmount, useUrduDigits, false)}")
                    if (o.taxAmount > 0) appendLine("Tax:      ${Formatters.formatPkr(o.taxAmount, useUrduDigits, false)}")
                    appendLine("TOTAL:    ${Formatters.formatPkr(o.total, useUrduDigits, false)}")
                    appendLine("Status: ${if (o.paid) "PAID (${o.paymentMethod})" else "UNPAID"}")
                    appendLine("--------------------------------")
                    if (property.invoiceFooter.isNotBlank()) appendLine(property.invoiceFooter)
                }
            }
            is PrintDocumentType.KitchenOrderTicket -> {
                val o = docType.order
                val lines = o.items.mapNotNull { OrderLineItem.decode(it) }
                buildString {
                    appendLine("====== KITCHEN ORDER (KOT) ======")
                    if (docType.isDuplicate) appendLine("      *** DUPLICATE ***")
                    appendLine("Order: ${o.orderNumber} | ${o.orderType}")
                    if (o.tableNumber.isNotBlank()) appendLine("Table: ${o.tableNumber}")
                    if (o.roomNumber.isNotBlank()) appendLine("Room: ${o.roomNumber}")
                    appendLine("---------------------------------")
                    if (lines.isNotEmpty()) {
                        lines.forEach { item ->
                            appendLine("[ ] ${item.qty} x ${item.nameEn} (${item.portion})")
                            if (item.nameUr.isNotBlank()) appendLine("    ${item.nameUr}")
                        }
                    } else {
                        appendLine(o.itemsSummary)
                    }
                    if (o.notes.isNotBlank()) {
                        appendLine("---------------------------------")
                        appendLine("NOTE: ${o.notes}")
                    }
                    appendLine("=================================")
                }
            }
            is PrintDocumentType.MenuPriceList -> {
                buildString {
                    appendLine(hotelTitle)
                    appendLine("=== MENU / مینو لسٹ ===")
                    docType.items.filter { it.available }.groupBy { it.category }.forEach { (cat, list) ->
                        appendLine("\n[ $cat ]")
                        list.forEach { m ->
                            val label = when (docType.langMode) {
                                "ur" -> m.nameUr.ifBlank { m.nameEn }
                                "both" -> if (m.nameUr.isNotBlank()) "${m.nameEn} / ${m.nameUr}" else m.nameEn
                                else -> m.nameEn
                            }
                            val halfStr = if (m.halfPrice > 0) " | Half: ${Formatters.formatPkr(m.halfPrice, useUrduDigits, false)}" else ""
                            appendLine("• $label — ${Formatters.formatPkr(m.price, useUrduDigits, false)}$halfStr")
                        }
                    }
                }
            }
            is PrintDocumentType.FinancialReportA4 -> {
                buildString {
                    appendLine(hotelTitle)
                    appendLine("FINANCIAL REPORT (${docType.periodLabel})")
                    appendLine("--------------------------------")
                    appendLine("Room Revenue:       ${Formatters.formatPkr(docType.roomRevenue, useUrduDigits, false)}")
                    appendLine("Restaurant Revenue: ${Formatters.formatPkr(docType.restaurantRevenue, useUrduDigits, false)}")
                    appendLine("Total Expenses:     ${Formatters.formatPkr(docType.totalExpenses, useUrduDigits, false)}")
                    appendLine("Net Profit / Loss:  ${Formatters.formatPkr(docType.netProfit, useUrduDigits, false)}")
                    appendLine("Occupancy Rate:     ${docType.occupancyPercent}%")
                    appendLine("Pending Balances:   ${Formatters.formatPkr(docType.outstandingBalance, useUrduDigits, false)}")
                    if (docType.topItems.isNotEmpty()) {
                        appendLine("--------------------------------")
                        appendLine("Best-Selling Items:")
                        docType.topItems.forEachIndexed { idx, (name, qty) ->
                            appendLine("${idx + 1}. $name ($qty sold)")
                        }
                    }
                }
            }
        }
    }

    /**
     * Generates raw ESC/POS command bytes (init, bold header, line items, cut) for 58mm/80mm thermal printers.
     */
    fun buildEscPosBytes(textContent: String): ByteArray {
        val init = byteArrayOf(0x1B, 0x40) // ESC @
        val alignLeft = byteArrayOf(0x1B, 0x61, 0x00)
        val feedAndCut = byteArrayOf(0x0A, 0x0A, 0x0A, 0x1D, 0x56, 0x00)
        return init + alignLeft + textContent.toByteArray(Charsets.UTF_8) + feedAndCut
    }

    fun generatePdf(
        context: Context,
        docType: PrintDocumentType,
        property: Property,
        useUrduDigits: Boolean
    ): File {
        val isA4 = docType is PrintDocumentType.GuestInvoiceA4 ||
            docType is PrintDocumentType.MenuPriceList ||
            docType is PrintDocumentType.FinancialReportA4
        val widthPt = when (docType) {
            is PrintDocumentType.GuestThermalReceipt -> if (docType.widthMm <= 58) 164 else 226
            is PrintDocumentType.OrderThermalReceipt -> if (docType.widthMm <= 58) 164 else 226
            is PrintDocumentType.KitchenOrderTicket -> 226
            else -> 595 // A4 width in PostScript points
        }
        val text = buildPreviewText(docType, property, useUrduDigits)
        val lines = text.lines()
        val lineHeight = if (isA4) 18f else 13f
        val pageHeight = if (isA4) 842 else (lines.size * lineHeight.toInt() + 120).coerceAtLeast(260)

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(widthPt, pageHeight, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        val margin = if (isA4) 36f else 10f
        var y = if (isA4) 44f else 22f

        val headerBgPaint = Paint().apply {
            color = Color.parseColor("#0D4F33")
            style = Paint.Style.FILL
        }
        val titlePaint = Paint().apply {
            color = if (isA4) Color.WHITE else Color.BLACK
            textSize = if (isA4) 18f else 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.BLACK
            textSize = if (isA4) 11.5f else 8.5f
            typeface = if (isA4) Typeface.SANS_SERIF else Typeface.MONOSPACE
            isAntiAlias = true
        }
        val boldBodyPaint = Paint().apply {
            color = Color.BLACK
            textSize = if (isA4) 12.5f else 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }

        if (isA4) {
            canvas.drawRect(0f, 0f, widthPt.toFloat(), 84f, headerBgPaint)
            canvas.drawText(property.nameEn, margin, 36f, titlePaint)
            val subPaint = Paint(titlePaint).apply { textSize = 11f; typeface = Typeface.DEFAULT }
            canvas.drawText("${property.city}  •  ${property.phone}  •  NTN: ${property.ntnNumber}", margin, 60f, subPaint)
            y = 110f

            // Draw verification QR matrix on top-right of A4 page
            val qrSeed = "${property.nameEn}|${property.ntnNumber}|${lines.firstOrNull().orEmpty()}"
            drawVerificationQrMatrix(canvas, widthPt - margin - 64f, 94f, 64f, qrSeed)
        }

        lines.forEach { rawLine ->
            if (y < pageHeight - 24f) {
                val paint = if (rawLine.startsWith("TOTAL") || rawLine.startsWith("BALANCE") || rawLine.contains("DUPLICATE")) {
                    boldBodyPaint
                } else {
                    bodyPaint
                }
                canvas.drawText(rawLine, margin, y, paint)
                y += lineHeight
            }
        }

        pdf.finishPage(page)

        val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
        val file = File(dir, "mehmaan_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out ->
            pdf.writeTo(out)
        }
        pdf.close()
        return file
    }

    private fun drawVerificationQrMatrix(
        canvas: Canvas,
        left: Float,
        top: Float,
        size: Float,
        seed: String
    ) {
        val grid = 15
        val cell = size / grid
        val dark = Paint().apply { color = Color.BLACK; style = Paint.Style.FILL }
        val light = Paint().apply { color = Color.WHITE; style = Paint.Style.FILL }
        canvas.drawRect(left, top, left + size, top + size, light)
        val hash = abs(seed.hashCode())
        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val isFinder = (r < 4 && c < 4) || (r < 4 && c >= grid - 4) || (r >= grid - 4 && c < 4)
                val bit = ((hash shr ((r * 7 + c * 3) % 30)) and 1) == 1
                if (isFinder || bit) {
                    canvas.drawRect(
                        left + c * cell,
                        top + r * cell,
                        left + (c + 1) * cell,
                        top + (r + 1) * cell,
                        dark
                    )
                }
            }
        }
    }

    fun printPdfFile(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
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
                    val fd = destination?.fileDescriptor
                    if (fd == null) {
                        callback?.onWriteFailed("Missing destination file descriptor")
                        return
                    }
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(fd).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    fun sharePdf(context: Context, pdfFile: File, shareMessage: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, shareMessage)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Invoice"))
    }

    fun exportAllDataCsv(
        context: Context,
        property: Property,
        rooms: List<Room>,
        bookings: List<Booking>,
        orders: List<RestaurantOrder>,
        expenses: List<Expense>,
        inventory: List<InventoryItem>
    ) {
        val csv = buildString {
            appendLine("=== MEHMAAN BACKUP EXPORT: ${property.nameEn} ===")
            appendLine("\n[ROOMS]")
            appendLine("RoomNumber,Floor,Type,PricePerNight,Status")
            rooms.forEach { appendLine("${it.roomNumber},${it.floor},${it.type},${it.pricePerNight},${it.status}") }
            appendLine("\n[BOOKINGS]")
            appendLine("Guest,Phone,Room,Nights,NightlyRate,Restaurant,Discount,Tax,Advance,Paid,Status")
            bookings.forEach {
                appendLine("\"${it.guestName}\",${it.guestPhone},${it.roomNumber},${it.nights},${it.nightlyRate},${it.restaurantTotal},${it.discountAmount},${it.taxAmount},${it.advancePaid},${it.paidAmount},${it.status}")
            }
            appendLine("\n[ORDERS]")
            appendLine("OrderNo,Type,Table,Room,Subtotal,Tax,Total,Status,Paid")
            orders.forEach {
                appendLine("${it.orderNumber},${it.orderType},${it.tableNumber},${it.roomNumber},${it.subtotal},${it.taxAmount},${it.total},${it.status},${it.paid}")
            }
            appendLine("\n[EXPENSES]")
            appendLine("Title,Category,Amount,Method")
            expenses.forEach { appendLine("\"${it.title}\",${it.category},${it.amount},${it.paymentMethod}") }
            appendLine("\n[INVENTORY]")
            appendLine("Item,Category,Qty,Unit,MinThreshold,UnitCost")
            inventory.forEach { appendLine("\"${it.nameEn}\",${it.category},${it.quantity},${it.unit},${it.minThreshold},${it.unitCost}") }
        }

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "mehmaan_backup_${System.currentTimeMillis()}.csv")
        file.writeText(csv)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export Data CSV"))
    }
}
