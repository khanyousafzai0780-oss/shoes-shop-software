package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RoomType {
    SINGLE, DOUBLE, FAMILY, SUITE;
    companion object {
        fun safeValueOf(raw: String): RoomType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DOUBLE
    }
}

enum class RoomStatus {
    AVAILABLE, OCCUPIED, RESERVED, CLEANING, MAINTENANCE;
    companion object {
        fun safeValueOf(raw: String): RoomStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AVAILABLE
    }
}

enum class BookingStatus {
    RESERVED, CHECKED_IN, CHECKED_OUT, CANCELLED;
    companion object {
        fun safeValueOf(raw: String): BookingStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RESERVED
    }
}

enum class OrderType {
    DINE_IN, TAKEAWAY, DELIVERY, ROOM_SERVICE;
    companion object {
        fun safeValueOf(raw: String): OrderType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DINE_IN
    }
}

enum class OrderStatus {
    NEW, PREPARING, READY, SERVED, BILLED, CANCELLED;
    companion object {
        fun safeValueOf(raw: String): OrderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NEW
    }
}

enum class PaymentMethod {
    NONE, CASH, CARD, BANK, JAZZCASH, EASYPAISA;
    companion object {
        fun safeValueOf(raw: String): PaymentMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CASH
    }
}

enum class StaffRole {
    OWNER, MANAGER, RECEPTIONIST, CASHIER, WAITER, KITCHEN, HOUSEKEEPING;

    fun canAccessDashboard(): Boolean = this != KITCHEN && this != HOUSEKEEPING
    fun canManageRooms(): Boolean = this in setOf(OWNER, MANAGER, RECEPTIONIST, HOUSEKEEPING)
    fun canManageBookings(): Boolean = this in setOf(OWNER, MANAGER, RECEPTIONIST, CASHIER)
    fun canTakeOrders(): Boolean = this in setOf(OWNER, MANAGER, RECEPTIONIST, CASHIER, WAITER)
    fun canViewKitchen(): Boolean = this in setOf(OWNER, MANAGER, WAITER, KITCHEN)
    fun canManageMenu(): Boolean = this in setOf(OWNER, MANAGER)
    fun canManageOperations(): Boolean = this in setOf(OWNER, MANAGER, CASHIER)
    fun canManageStaff(): Boolean = this in setOf(OWNER, MANAGER)
    fun canEditSettings(): Boolean = this in setOf(OWNER, MANAGER)

    companion object {
        fun safeValueOf(raw: String): StaffRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OWNER
    }
}

@Keep
@IgnoreExtraProperties
data class Property(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nameEn: String = "Swat Pine View Hotel",
    val nameUr: String = "سوات پائن ویو ہوٹل",
    val city: String = "Mingora, Swat",
    val address: String = "Fizagat Road, Mingora",
    val phone: String = "0345-9001122",
    val ntnNumber: String = "4120987-3",
    val strnNumber: String = "KPRA-88210",
    val taxRatePercent: Double = 15.0,
    val serviceChargePercent: Double = 5.0,
    val weekendMultiplier: Double = 1.0,
    val invoiceHeader: String = "Welcome | خوش آمدید",
    val invoiceFooter: String = "Thank you for staying with us! | آپ کی تشریف آوری کا شکریہ",
    val invoiceLangMode: String = "both",
    val preferredLang: String = "en",
    val useUrduDigits: Boolean = false,
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Room(
    @DocumentId val id: String = "",
    val userId: String = "",
    val propertyId: String = "",
    val roomNumber: String = "",
    val floor: String = "1",
    val type: String = RoomType.DOUBLE.name,
    val pricePerNight: Double = 0.0,
    val capacity: Long = 2L,
    val amenities: String = "",
    val status: String = RoomStatus.AVAILABLE.name,
    val currentBookingId: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Guest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val propertyId: String = "",
    val name: String = "",
    val phone: String = "",
    val cnic: String = "",
    val address: String = "",
    val idPhotoUri: String = "",
    val totalVisits: Long = 1L,
    val totalSpent: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val userId: String = "",
    val propertyId: String = "",
    val roomId: String = "",
    val roomNumber: String = "",
    val guestId: String = "",
    val guestName: String = "",
    val guestPhone: String = "",
    val guestCnic: String = "",
    val guestAddress: String = "",
    val numGuests: Long = 1L,
    val checkInMillis: Long = 0L,
    val checkOutMillis: Long = 0L,
    val nights: Long = 1L,
    val nightlyRate: Double = 0.0,
    val extraCharges: Double = 0.0,
    val restaurantTotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val serviceChargeAmount: Double = 0.0,
    val advancePaid: Double = 0.0,
    val paidAmount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.NONE.name,
    val paymentRef: String = "",
    val status: String = BookingStatus.RESERVED.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MenuItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val propertyId: String = "",
    val nameEn: String = "",
    val nameUr: String = "",
    val category: String = "Main Course",
    val price: Double = 0.0,
    val halfPrice: Double = 0.0,
    val available: Boolean = true,
    val prepMinutes: Long = 15L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class OrderLineItem(
    val menuItemId: String,
    val nameEn: String,
    val nameUr: String,
    val qty: Int,
    val unitPrice: Double,
    val portion: String = "FULL"
) {
    fun encode(): String = "$menuItemId|${nameEn.replace("|", " ")}|${nameUr.replace("|", " ")}|$qty|$unitPrice|$portion"

    companion object {
        fun decode(raw: String): OrderLineItem? {
            val parts = raw.split("|")
            if (parts.size < 6) return null
            return OrderLineItem(
                menuItemId = parts[0],
                nameEn = parts[1],
                nameUr = parts[2],
                qty = parts[3].toIntOrNull() ?: 1,
                unitPrice = parts[4].toDoubleOrNull() ?: 0.0,
                portion = parts[5]
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class RestaurantOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val propertyId: String = "",
    val orderNumber: String = "",
    val orderType: String = OrderType.DINE_IN.name,
    val tableNumber: String = "",
    val bookingId: String = "",
    val roomNumber: String = "",
    val guestName: String = "",
    val itemsSummary: String = "",
    val items: List<String> = emptyList(),
    val subtotal: Double = 0.0,
    val taxAmount: Double = 0.0,
    val discountAmount: Double = 0.0,
    val total: Double = 0.0,
    val status: String = OrderStatus.NEW.name,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val paymentRef: String = "",
    val paid: Boolean = false,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val propertyId: String = "",
    val nameEn: String = "",
    val nameUr: String = "",
    val category: String = "Kitchen",
    val unit: String = "kg",
    val quantity: Double = 0.0,
    val minThreshold: Double = 5.0,
    val unitCost: Double = 0.0,
    val supplierName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Expense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val propertyId: String = "",
    val title: String = "",
    val category: String = "Utilities",
    val amount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val notes: String = "",
    val expenseDateMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StaffMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val propertyId: String = "",
    val name: String = "",
    val phone: String = "",
    val role: String = StaffRole.RECEPTIONIST.name,
    val pinCode: String = "0000",
    val monthlySalary: Double = 0.0,
    val advanceTaken: Double = 0.0,
    val presentToday: Boolean = true,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val propertyId: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val action: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
