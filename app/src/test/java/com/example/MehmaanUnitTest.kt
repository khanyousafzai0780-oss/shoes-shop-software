package com.example

import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.StaffRole
import com.example.util.BillingCalculator
import com.example.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MehmaanUnitTest {

    @Test
    fun bookingBillCalculation_computesTaxServiceDiscountAndBalanceAccurately() {
        val bill = BillingCalculator.calculateBookingBill(
            nights = 2,
            nightlyRate = 7500.0,
            weekendMultiplier = 1.0,
            extraCharges = 1000.0,
            restaurantTotal = 2000.0,
            discountAmount = 1000.0,
            taxRatePercent = 15.0,
            serviceChargePercent = 5.0,
            advancePaid = 5000.0,
            paidAmount = 2000.0
        )

        assertEquals(15000.0, bill.roomSubtotal, 0.01)
        assertEquals(18000.0, bill.grossSubtotal, 0.01)
        assertEquals(17000.0, bill.taxableAmount, 0.01)
        assertEquals(850.0, bill.serviceChargeAmount, 0.01)
        assertEquals(2550.0, bill.taxAmount, 0.01)
        assertEquals(20400.0, bill.grandTotal, 0.01)
        assertEquals(7000.0, bill.totalPaid, 0.01)
        assertEquals(13400.0, bill.balanceDue, 0.01)
    }

    @Test
    fun orderTotals_clampsExcessDiscountAndAppliesConfiguredTax() {
        val (safeDiscount, tax, total) = BillingCalculator.calculateOrderTotals(
            subtotal = 2000.0,
            discountAmount = 5000.0,
            taxRatePercent = 16.0
        )
        assertEquals(2000.0, safeDiscount, 0.01)
        assertEquals(0.0, tax, 0.01)
        assertEquals(0.0, total, 0.01)

        val (disc2, tax2, total2) = BillingCalculator.calculateOrderTotals(
            subtotal = 1000.0,
            discountAmount = 100.0,
            taxRatePercent = 15.0
        )
        assertEquals(100.0, disc2, 0.01)
        assertEquals(135.0, tax2, 0.01)
        assertEquals(1035.0, total2, 0.01)
    }

    @Test
    fun bookingConflict_preventsDoubleBookingAcrossOverlappingDates() {
        val day = 86_400_000L
        val existing = listOf(
            Booking(
                id = "bk1",
                roomId = "rm101",
                checkInMillis = 10 * day,
                checkOutMillis = 12 * day,
                status = BookingStatus.RESERVED.name
            ),
            Booking(
                id = "bk2",
                roomId = "rm102",
                checkInMillis = 10 * day,
                checkOutMillis = 12 * day,
                status = BookingStatus.CANCELLED.name
            )
        )

        // Overlapping window on rm101 -> conflict
        assertTrue(BillingCalculator.hasBookingConflict(existing, "rm101", 11 * day, 13 * day))
        // Touching checkout == checkin (back-to-back) -> allowed
        assertFalse(BillingCalculator.hasBookingConflict(existing, "rm101", 12 * day, 14 * day))
        // Editing same booking ignores itself -> allowed
        assertFalse(BillingCalculator.hasBookingConflict(existing, "rm101", 10 * day, 13 * day, ignoreBookingId = "bk1"))
        // Cancelled booking on rm102 -> allowed
        assertFalse(BillingCalculator.hasBookingConflict(existing, "rm102", 10 * day, 12 * day))
        // Invalid inverted dates -> conflict
        assertTrue(BillingCalculator.hasBookingConflict(existing, "rm103", 12 * day, 10 * day))
    }

    @Test
    fun staffRolePermissions_enforcesLeastPrivilegeAccess() {
        assertTrue(StaffRole.OWNER.canEditSettings())
        assertTrue(StaffRole.OWNER.canManageStaff())
        assertFalse(StaffRole.KITCHEN.canAccessDashboard())
        assertFalse(StaffRole.KITCHEN.canManageBookings())
        assertTrue(StaffRole.KITCHEN.canViewKitchen())
        assertFalse(StaffRole.WAITER.canEditSettings())
        assertTrue(StaffRole.WAITER.canTakeOrders())
        assertTrue(StaffRole.RECEPTIONIST.canManageBookings())
        assertFalse(StaffRole.RECEPTIONIST.canManageMenu())
    }

    @Test
    fun formatters_formatsPkrAndConvertsUrduDigits() {
        assertEquals("Rs. 12,500", Formatters.formatPkr(12500.0, useUrduDigits = false, isUrdu = false))
        assertEquals("روپے ۱۲,۵۰۰", Formatters.formatPkr(12500.0, useUrduDigits = true, isUrdu = true))
    }
}
