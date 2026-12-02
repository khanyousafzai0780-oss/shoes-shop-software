package com.example.util

import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

object Formatters {
    private val urduDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun toDigits(input: String, useUrduDigits: Boolean): String {
        if (!useUrduDigits) return input
        val sb = StringBuilder(input.length)
        for (c in input) {
            if (c in '0'..'9') {
                sb.append(urduDigits[c - '0'])
            } else {
                sb.append(c)
            }
        }
        return sb.toString()
    }

    fun formatPkr(amount: Double, useUrduDigits: Boolean = false, isUrdu: Boolean = false): String {
        val rounded = amount.roundToLong()
        val nf = NumberFormat.getNumberInstance(Locale.US)
        val formatted = nf.format(rounded)
        val prefix = if (isUrdu) "روپے " else "Rs. "
        return toDigits("$prefix$formatted", useUrduDigits)
    }

    fun formatNumber(value: Number, useUrduDigits: Boolean = false): String {
        val nf = NumberFormat.getNumberInstance(Locale.US)
        return toDigits(nf.format(value), useUrduDigits)
    }

    fun formatDate(millis: Long, useUrduDigits: Boolean = false): String {
        if (millis <= 0L) return "-"
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
        return toDigits(sdf.format(Date(millis)), useUrduDigits)
    }

    fun formatDateTime(millis: Long, useUrduDigits: Boolean = false): String {
        if (millis <= 0L) return "-"
        val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH)
        return toDigits(sdf.format(Date(millis)), useUrduDigits)
    }
}

data class BillBreakdown(
    val roomSubtotal: Double,
    val restaurantTotal: Double,
    val extraCharges: Double,
    val grossSubtotal: Double,
    val discountAmount: Double,
    val taxableAmount: Double,
    val serviceChargeAmount: Double,
    val taxAmount: Double,
    val grandTotal: Double,
    val totalPaid: Double,
    val balanceDue: Double
)

object BillingCalculator {
    fun calculateBookingBill(
        nights: Int,
        nightlyRate: Double,
        weekendMultiplier: Double = 1.0,
        extraCharges: Double = 0.0,
        restaurantTotal: Double = 0.0,
        discountAmount: Double = 0.0,
        taxRatePercent: Double = 0.0,
        serviceChargePercent: Double = 0.0,
        advancePaid: Double = 0.0,
        paidAmount: Double = 0.0
    ): BillBreakdown {
        val safeNights = max(1, nights)
        val roomSubtotal = safeNights * nightlyRate * weekendMultiplier
        val gross = roomSubtotal + restaurantTotal + extraCharges
        val safeDiscount = discountAmount.coerceIn(0.0, gross)
        val taxable = max(0.0, gross - safeDiscount)
        val serviceCharge = (taxable * (serviceChargePercent / 100.0)).roundToLong().toDouble()
        val tax = (taxable * (taxRatePercent / 100.0)).roundToLong().toDouble()
        val grandTotal = taxable + serviceCharge + tax
        val totalPaid = advancePaid + paidAmount
        val balanceDue = max(0.0, grandTotal - totalPaid)
        return BillBreakdown(
            roomSubtotal = roomSubtotal,
            restaurantTotal = restaurantTotal,
            extraCharges = extraCharges,
            grossSubtotal = gross,
            discountAmount = safeDiscount,
            taxableAmount = taxable,
            serviceChargeAmount = serviceCharge,
            taxAmount = tax,
            grandTotal = grandTotal,
            totalPaid = totalPaid,
            balanceDue = balanceDue
        )
    }

    fun calculateOrderTotals(
        subtotal: Double,
        discountAmount: Double,
        taxRatePercent: Double
    ): Triple<Double, Double, Double> {
        val safeDiscount = discountAmount.coerceIn(0.0, subtotal)
        val taxable = max(0.0, subtotal - safeDiscount)
        val tax = (taxable * (taxRatePercent / 100.0)).roundToLong().toDouble()
        val total = taxable + tax
        return Triple(safeDiscount, tax, total)
    }

    /**
     * Prevents double-booking for active RESERVED or CHECKED_IN reservations on the same room.
     */
    fun hasBookingConflict(
        existingBookings: List<Booking>,
        roomId: String,
        newCheckInMillis: Long,
        newCheckOutMillis: Long,
        ignoreBookingId: String? = null
    ): Boolean {
        if (newCheckOutMillis <= newCheckInMillis) return true
        return existingBookings.any { b ->
            b.id != ignoreBookingId &&
                b.roomId == roomId &&
                (b.status == BookingStatus.RESERVED.name || b.status == BookingStatus.CHECKED_IN.name) &&
                newCheckInMillis < b.checkOutMillis &&
                newCheckOutMillis > b.checkInMillis
        }
    }
}
