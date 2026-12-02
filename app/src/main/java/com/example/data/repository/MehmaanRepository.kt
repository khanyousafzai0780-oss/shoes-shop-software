package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.ActivityLog
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.Expense
import com.example.data.model.Guest
import com.example.data.model.InventoryItem
import com.example.data.model.MenuItem
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.Property
import com.example.data.model.RestaurantOrder
import com.example.data.model.Room
import com.example.data.model.RoomStatus
import com.example.data.model.RoomType
import com.example.data.model.StaffMember
import com.example.data.model.StaffRole
import com.example.util.OperationType
import com.example.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class MehmaanRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T> observeSubcollection(collectionName: String): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$collectionName"
        emitAll(
            userRoot(uid).collection(collectionName)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exToLog = firestoreError ?: (error as? Exception)
                    if (exToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProperties(): Flow<List<Property>> = observeSubcollection("properties")
    fun observeRooms(): Flow<List<Room>> = observeSubcollection("rooms")
    fun observeGuests(): Flow<List<Guest>> = observeSubcollection("guests")
    fun observeBookings(): Flow<List<Booking>> = observeSubcollection("bookings")
    fun observeMenuItems(): Flow<List<MenuItem>> = observeSubcollection("menuItems")
    fun observeOrders(): Flow<List<RestaurantOrder>> = observeSubcollection("orders")
    fun observeInventory(): Flow<List<InventoryItem>> = observeSubcollection("inventory")
    fun observeExpenses(): Flow<List<Expense>> = observeSubcollection("expenses")
    fun observeStaff(): Flow<List<StaffMember>> = observeSubcollection("staff")
    fun observeActivityLogs(): Flow<List<ActivityLog>> = observeSubcollection("activityLogs")

    private fun newId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    // --- Properties ---

    suspend fun saveProperty(property: Property): Result<String> {
        var path = "users/unauthenticated/properties"
        return try {
            val uid = requireUserId()
            val propId = property.id.ifBlank { newId("prop") }
            val docRef = userRoot(uid).collection("properties").document(propId)
            path = docRef.path
            if (property.id.isBlank()) {
                val payload = mapOf(
                    "userId" to uid,
                    "nameEn" to property.nameEn.take(100).ifBlank { "My Hotel" },
                    "nameUr" to property.nameUr.take(100),
                    "city" to property.city.take(80),
                    "address" to property.address.take(200),
                    "phone" to property.phone.take(30),
                    "ntnNumber" to property.ntnNumber.take(40),
                    "strnNumber" to property.strnNumber.take(40),
                    "taxRatePercent" to property.taxRatePercent.coerceIn(0.0, 50.0),
                    "serviceChargePercent" to property.serviceChargePercent.coerceIn(0.0, 30.0),
                    "weekendMultiplier" to property.weekendMultiplier.coerceIn(0.5, 5.0),
                    "invoiceHeader" to property.invoiceHeader.take(200),
                    "invoiceFooter" to property.invoiceFooter.take(200),
                    "invoiceLangMode" to property.invoiceLangMode,
                    "preferredLang" to property.preferredLang,
                    "useUrduDigits" to property.useUrduDigits,
                    "onboardingCompleted" to property.onboardingCompleted,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "nameEn" to property.nameEn.take(100).ifBlank { "My Hotel" },
                        "nameUr" to property.nameUr.take(100),
                        "city" to property.city.take(80),
                        "address" to property.address.take(200),
                        "phone" to property.phone.take(30),
                        "ntnNumber" to property.ntnNumber.take(40),
                        "strnNumber" to property.strnNumber.take(40),
                        "taxRatePercent" to property.taxRatePercent.coerceIn(0.0, 50.0),
                        "serviceChargePercent" to property.serviceChargePercent.coerceIn(0.0, 30.0),
                        "weekendMultiplier" to property.weekendMultiplier.coerceIn(0.5, 5.0),
                        "invoiceHeader" to property.invoiceHeader.take(200),
                        "invoiceFooter" to property.invoiceFooter.take(200),
                        "invoiceLangMode" to property.invoiceLangMode,
                        "preferredLang" to property.preferredLang,
                        "useUrduDigits" to property.useUrduDigits,
                        "onboardingCompleted" to property.onboardingCompleted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(propId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLanguagePrefs(propertyId: String, preferredLang: String, useUrduDigits: Boolean): Result<Unit> {
        var path = "users/unauthenticated/properties/$propertyId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("properties").document(propertyId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "preferredLang" to preferredLang,
                    "useUrduDigits" to useUrduDigits,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Rooms ---

    suspend fun saveRoom(room: Room): Result<String> {
        var path = "users/unauthenticated/rooms"
        return try {
            val uid = requireUserId()
            val roomId = room.id.ifBlank { newId("rm") }
            val docRef = userRoot(uid).collection("rooms").document(roomId)
            path = docRef.path
            if (room.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "propertyId" to room.propertyId,
                        "roomNumber" to room.roomNumber.take(20),
                        "floor" to room.floor.take(20),
                        "type" to room.type,
                        "pricePerNight" to room.pricePerNight.coerceIn(0.0, 500000.0),
                        "capacity" to room.capacity.coerceIn(1L, 20L),
                        "amenities" to room.amenities.take(300),
                        "status" to room.status,
                        "currentBookingId" to room.currentBookingId.take(128),
                        "notes" to room.notes.take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "roomNumber" to room.roomNumber.take(20),
                        "floor" to room.floor.take(20),
                        "type" to room.type,
                        "pricePerNight" to room.pricePerNight.coerceIn(0.0, 500000.0),
                        "capacity" to room.capacity.coerceIn(1L, 20L),
                        "amenities" to room.amenities.take(300),
                        "status" to room.status,
                        "currentBookingId" to room.currentBookingId.take(128),
                        "notes" to room.notes.take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(roomId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRoomStatus(roomId: String, status: RoomStatus, currentBookingId: String = ""): Result<Unit> {
        var path = "users/unauthenticated/rooms/$roomId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("rooms").document(roomId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "currentBookingId" to currentBookingId.take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(collection: String, docId: String): Result<Unit> {
        var path = "users/unauthenticated/$collection/$docId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection(collection).document(docId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Guests ---

    suspend fun saveGuest(guest: Guest): Result<String> {
        var path = "users/unauthenticated/guests"
        return try {
            val uid = requireUserId()
            val guestId = guest.id.ifBlank { newId("gst") }
            val docRef = userRoot(uid).collection("guests").document(guestId)
            path = docRef.path
            if (guest.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "propertyId" to guest.propertyId,
                        "name" to guest.name.take(100),
                        "phone" to guest.phone.take(30),
                        "cnic" to guest.cnic.take(40),
                        "address" to guest.address.take(250),
                        "idPhotoUri" to guest.idPhotoUri.take(500),
                        "totalVisits" to guest.totalVisits.coerceIn(0L, 10000L),
                        "totalSpent" to guest.totalSpent.coerceAtLeast(0.0),
                        "notes" to guest.notes.take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to guest.name.take(100),
                        "phone" to guest.phone.take(30),
                        "cnic" to guest.cnic.take(40),
                        "address" to guest.address.take(250),
                        "idPhotoUri" to guest.idPhotoUri.take(500),
                        "totalVisits" to guest.totalVisits.coerceIn(0L, 10000L),
                        "totalSpent" to guest.totalSpent.coerceAtLeast(0.0),
                        "notes" to guest.notes.take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(guestId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Bookings ---

    suspend fun createBooking(booking: Booking): Result<String> {
        var path = "users/unauthenticated/bookings"
        return try {
            val uid = requireUserId()
            val bookingId = booking.id.ifBlank { newId("bk") }
            val docRef = userRoot(uid).collection("bookings").document(bookingId)
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "propertyId" to booking.propertyId,
                    "roomId" to booking.roomId,
                    "roomNumber" to booking.roomNumber.take(20),
                    "guestId" to booking.guestId.take(128),
                    "guestName" to booking.guestName.take(100),
                    "guestPhone" to booking.guestPhone.take(30),
                    "guestCnic" to booking.guestCnic.take(40),
                    "guestAddress" to booking.guestAddress.take(250),
                    "numGuests" to booking.numGuests.coerceIn(1L, 20L),
                    "checkInMillis" to booking.checkInMillis.coerceAtLeast(0L),
                    "checkOutMillis" to booking.checkOutMillis.coerceAtLeast(booking.checkInMillis),
                    "nights" to booking.nights.coerceIn(1L, 365L),
                    "nightlyRate" to booking.nightlyRate.coerceAtLeast(0.0),
                    "extraCharges" to booking.extraCharges.coerceAtLeast(0.0),
                    "restaurantTotal" to booking.restaurantTotal.coerceAtLeast(0.0),
                    "discountAmount" to booking.discountAmount.coerceAtLeast(0.0),
                    "taxAmount" to booking.taxAmount.coerceAtLeast(0.0),
                    "serviceChargeAmount" to booking.serviceChargeAmount.coerceAtLeast(0.0),
                    "advancePaid" to booking.advancePaid.coerceAtLeast(0.0),
                    "paidAmount" to booking.paidAmount.coerceAtLeast(0.0),
                    "paymentMethod" to booking.paymentMethod,
                    "paymentRef" to booking.paymentRef.take(80),
                    "status" to booking.status,
                    "notes" to booking.notes.take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(bookingId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBooking(booking: Booking): Result<Unit> {
        var path = "users/unauthenticated/bookings/${booking.id}"
        return try {
            val uid = requireUserId()
            require(booking.id.isNotBlank()) { "Booking ID required for update" }
            val docRef = userRoot(uid).collection("bookings").document(booking.id)
            path = docRef.path
            docRef.update(
                mapOf(
                    "roomId" to booking.roomId,
                    "roomNumber" to booking.roomNumber.take(20),
                    "checkInMillis" to booking.checkInMillis.coerceAtLeast(0L),
                    "checkOutMillis" to booking.checkOutMillis.coerceAtLeast(booking.checkInMillis),
                    "nights" to booking.nights.coerceIn(1L, 365L),
                    "nightlyRate" to booking.nightlyRate.coerceAtLeast(0.0),
                    "extraCharges" to booking.extraCharges.coerceAtLeast(0.0),
                    "restaurantTotal" to booking.restaurantTotal.coerceAtLeast(0.0),
                    "discountAmount" to booking.discountAmount.coerceAtLeast(0.0),
                    "taxAmount" to booking.taxAmount.coerceAtLeast(0.0),
                    "serviceChargeAmount" to booking.serviceChargeAmount.coerceAtLeast(0.0),
                    "advancePaid" to booking.advancePaid.coerceAtLeast(0.0),
                    "paidAmount" to booking.paidAmount.coerceAtLeast(0.0),
                    "paymentMethod" to booking.paymentMethod,
                    "paymentRef" to booking.paymentRef.take(80),
                    "status" to booking.status,
                    "notes" to booking.notes.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Menu Items ---

    suspend fun saveMenuItem(item: MenuItem): Result<String> {
        var path = "users/unauthenticated/menuItems"
        return try {
            val uid = requireUserId()
            val itemId = item.id.ifBlank { newId("mn") }
            val docRef = userRoot(uid).collection("menuItems").document(itemId)
            path = docRef.path
            if (item.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "propertyId" to item.propertyId,
                        "nameEn" to item.nameEn.take(100),
                        "nameUr" to item.nameUr.take(100),
                        "category" to item.category.take(50),
                        "price" to item.price.coerceIn(0.0, 200000.0),
                        "halfPrice" to item.halfPrice.coerceIn(0.0, 200000.0),
                        "available" to item.available,
                        "prepMinutes" to item.prepMinutes.coerceIn(0L, 240L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "nameEn" to item.nameEn.take(100),
                        "nameUr" to item.nameUr.take(100),
                        "category" to item.category.take(50),
                        "price" to item.price.coerceIn(0.0, 200000.0),
                        "halfPrice" to item.halfPrice.coerceIn(0.0, 200000.0),
                        "available" to item.available,
                        "prepMinutes" to item.prepMinutes.coerceIn(0L, 240L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(itemId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMenuAvailability(itemId: String, available: Boolean): Result<Unit> {
        var path = "users/unauthenticated/menuItems/$itemId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("menuItems").document(itemId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "available" to available,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Restaurant Orders ---

    suspend fun createOrder(order: RestaurantOrder): Result<String> {
        var path = "users/unauthenticated/orders"
        return try {
            val uid = requireUserId()
            val orderId = order.id.ifBlank { newId("ord") }
            val docRef = userRoot(uid).collection("orders").document(orderId)
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "propertyId" to order.propertyId,
                    "orderNumber" to order.orderNumber.take(30),
                    "orderType" to order.orderType,
                    "tableNumber" to order.tableNumber.take(20),
                    "bookingId" to order.bookingId.take(128),
                    "roomNumber" to order.roomNumber.take(20),
                    "guestName" to order.guestName.take(100),
                    "itemsSummary" to order.itemsSummary.take(2000).ifBlank { "Order" },
                    "items" to order.items.take(40),
                    "subtotal" to order.subtotal.coerceAtLeast(0.0),
                    "taxAmount" to order.taxAmount.coerceAtLeast(0.0),
                    "discountAmount" to order.discountAmount.coerceAtLeast(0.0),
                    "total" to order.total.coerceAtLeast(0.0),
                    "status" to order.status,
                    "paymentMethod" to order.paymentMethod.take(40),
                    "paymentRef" to order.paymentRef.take(80),
                    "paid" to order.paid,
                    "notes" to order.notes.take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(orderId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, status: OrderStatus): Result<Unit> {
        var path = "users/unauthenticated/orders/$orderId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("orders").document(orderId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun settleOrderPayment(
        orderId: String,
        paymentMethod: PaymentMethod,
        paymentRef: String,
        discountAmount: Double,
        taxAmount: Double,
        total: Double
    ): Result<Unit> {
        var path = "users/unauthenticated/orders/$orderId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("orders").document(orderId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to OrderStatus.BILLED.name,
                    "paymentMethod" to paymentMethod.name,
                    "paymentRef" to paymentRef.take(80),
                    "paid" to true,
                    "discountAmount" to discountAmount.coerceAtLeast(0.0),
                    "taxAmount" to taxAmount.coerceAtLeast(0.0),
                    "total" to total.coerceAtLeast(0.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Inventory ---

    suspend fun saveInventoryItem(item: InventoryItem): Result<String> {
        var path = "users/unauthenticated/inventory"
        return try {
            val uid = requireUserId()
            val itemId = item.id.ifBlank { newId("inv") }
            val docRef = userRoot(uid).collection("inventory").document(itemId)
            path = docRef.path
            if (item.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "propertyId" to item.propertyId,
                        "nameEn" to item.nameEn.take(100),
                        "nameUr" to item.nameUr.take(100),
                        "category" to item.category.take(50),
                        "unit" to item.unit.take(20),
                        "quantity" to item.quantity.coerceAtLeast(0.0),
                        "minThreshold" to item.minThreshold.coerceAtLeast(0.0),
                        "unitCost" to item.unitCost.coerceAtLeast(0.0),
                        "supplierName" to item.supplierName.take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "nameEn" to item.nameEn.take(100),
                        "nameUr" to item.nameUr.take(100),
                        "category" to item.category.take(50),
                        "unit" to item.unit.take(20),
                        "quantity" to item.quantity.coerceAtLeast(0.0),
                        "minThreshold" to item.minThreshold.coerceAtLeast(0.0),
                        "unitCost" to item.unitCost.coerceAtLeast(0.0),
                        "supplierName" to item.supplierName.take(100),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(itemId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Expenses ---

    suspend fun saveExpense(expense: Expense): Result<String> {
        var path = "users/unauthenticated/expenses"
        return try {
            val uid = requireUserId()
            val expId = expense.id.ifBlank { newId("exp") }
            val docRef = userRoot(uid).collection("expenses").document(expId)
            path = docRef.path
            if (expense.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "propertyId" to expense.propertyId,
                        "title" to expense.title.take(120),
                        "category" to expense.category.take(50),
                        "amount" to expense.amount.coerceAtLeast(0.0),
                        "paymentMethod" to expense.paymentMethod.take(40),
                        "notes" to expense.notes.take(300),
                        "expenseDateMillis" to expense.expenseDateMillis.coerceAtLeast(0L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to expense.title.take(120),
                        "category" to expense.category.take(50),
                        "amount" to expense.amount.coerceAtLeast(0.0),
                        "paymentMethod" to expense.paymentMethod.take(40),
                        "notes" to expense.notes.take(300),
                        "expenseDateMillis" to expense.expenseDateMillis.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(expId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Staff ---

    suspend fun saveStaff(staff: StaffMember): Result<String> {
        var path = "users/unauthenticated/staff"
        return try {
            val uid = requireUserId()
            val staffId = staff.id.ifBlank { newId("stf") }
            val docRef = userRoot(uid).collection("staff").document(staffId)
            path = docRef.path
            if (staff.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "propertyId" to staff.propertyId,
                        "name" to staff.name.take(100),
                        "phone" to staff.phone.take(30),
                        "role" to staff.role,
                        "pinCode" to staff.pinCode.take(10),
                        "monthlySalary" to staff.monthlySalary.coerceAtLeast(0.0),
                        "advanceTaken" to staff.advanceTaken.coerceAtLeast(0.0),
                        "presentToday" to staff.presentToday,
                        "active" to staff.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to staff.name.take(100),
                        "phone" to staff.phone.take(30),
                        "role" to staff.role,
                        "pinCode" to staff.pinCode.take(10),
                        "monthlySalary" to staff.monthlySalary.coerceAtLeast(0.0),
                        "advanceTaken" to staff.advanceTaken.coerceAtLeast(0.0),
                        "presentToday" to staff.presentToday,
                        "active" to staff.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(staffId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleStaffAttendance(staffId: String, presentToday: Boolean): Result<Unit> {
        var path = "users/unauthenticated/staff/$staffId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("staff").document(staffId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "presentToday" to presentToday,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Activity Log ---

    suspend fun logActivity(
        propertyId: String,
        actorName: String,
        actorRole: String,
        action: String,
        details: String
    ): Result<Unit> {
        var path = "users/unauthenticated/activityLogs"
        return try {
            val uid = requireUserId()
            val logId = newId("log")
            val docRef = userRoot(uid).collection("activityLogs").document(logId)
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "propertyId" to propertyId,
                    "actorName" to actorName.take(100).ifBlank { "Owner" },
                    "actorRole" to actorRole.take(40).ifBlank { "OWNER" },
                    "action" to action.take(120),
                    "details" to details.take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Pakistani Hotel & Restaurant Demo Seeder ---

    suspend fun seedDemoData(property: Property): Result<String> {
        return try {
            val propId = saveProperty(property.copy(onboardingCompleted = true)).getOrThrow()
            val now = System.currentTimeMillis()
            val dayMs = 86_400_000L

            val rooms = listOf(
                Room(userId = "", propertyId = propId, roomNumber = "101", floor = "1", type = RoomType.DOUBLE.name, pricePerNight = 7500.0, capacity = 2, amenities = "WiFi, Heater, Breakfast", status = RoomStatus.OCCUPIED.name),
                Room(userId = "", propertyId = propId, roomNumber = "102", floor = "1", type = RoomType.SINGLE.name, pricePerNight = 5500.0, capacity = 1, amenities = "WiFi, Geyser", status = RoomStatus.AVAILABLE.name),
                Room(userId = "", propertyId = propId, roomNumber = "103", floor = "1", type = RoomType.DOUBLE.name, pricePerNight = 8000.0, capacity = 2, amenities = "WiFi, Valley View, Heater", status = RoomStatus.CLEANING.name),
                Room(userId = "", propertyId = propId, roomNumber = "201", floor = "2", type = RoomType.FAMILY.name, pricePerNight = 13500.0, capacity = 4, amenities = "WiFi, Balcony, Kitchenette", status = RoomStatus.RESERVED.name),
                Room(userId = "", propertyId = propId, roomNumber = "202", floor = "2", type = RoomType.SUITE.name, pricePerNight = 18000.0, capacity = 3, amenities = "King Bed, Lounge, River View", status = RoomStatus.AVAILABLE.name),
                Room(userId = "", propertyId = propId, roomNumber = "203", floor = "2", type = RoomType.FAMILY.name, pricePerNight = 12500.0, capacity = 4, amenities = "WiFi, Heater, Parking", status = RoomStatus.MAINTENANCE.name)
            )
            val savedRoomIds = rooms.map { saveRoom(it).getOrThrow() }

            val g1Id = saveGuest(
                Guest(
                    propertyId = propId,
                    name = "Ahmed Raza Khan",
                    phone = "0300-8451290",
                    cnic = "35202-4418923-1",
                    address = "Gulberg III, Lahore",
                    totalVisits = 3,
                    totalSpent = 42500.0,
                    notes = "Prefers quiet room"
                )
            ).getOrThrow()

            val g2Id = saveGuest(
                Guest(
                    propertyId = propId,
                    name = "Sana Tariq",
                    phone = "0333-5120987",
                    cnic = "61101-8892314-2",
                    address = "F-10/3, Islamabad",
                    totalVisits = 1,
                    totalSpent = 27000.0,
                    notes = "Family trip"
                )
            ).getOrThrow()

            val bk1Id = createBooking(
                Booking(
                    propertyId = propId,
                    roomId = savedRoomIds[0],
                    roomNumber = "101",
                    guestId = g1Id,
                    guestName = "Ahmed Raza Khan",
                    guestPhone = "0300-8451290",
                    guestCnic = "35202-4418923-1",
                    guestAddress = "Gulberg III, Lahore",
                    numGuests = 2,
                    checkInMillis = now - dayMs,
                    checkOutMillis = now + dayMs,
                    nights = 2,
                    nightlyRate = 7500.0,
                    restaurantTotal = 2150.0,
                    taxAmount = 2573.0,
                    serviceChargeAmount = 858.0,
                    advancePaid = 5000.0,
                    paymentMethod = PaymentMethod.JAZZCASH.name,
                    paymentRef = "JC-78412",
                    status = BookingStatus.CHECKED_IN.name,
                    notes = "Airport pickup arranged"
                )
            ).getOrThrow()
            updateRoomStatus(savedRoomIds[0], RoomStatus.OCCUPIED, bk1Id)

            val bk2Id = createBooking(
                Booking(
                    propertyId = propId,
                    roomId = savedRoomIds[3],
                    roomNumber = "201",
                    guestId = g2Id,
                    guestName = "Sana Tariq",
                    guestPhone = "0333-5120987",
                    guestCnic = "61101-8892314-2",
                    guestAddress = "F-10/3, Islamabad",
                    numGuests = 4,
                    checkInMillis = now,
                    checkOutMillis = now + (dayMs * 2),
                    nights = 2,
                    nightlyRate = 13500.0,
                    advancePaid = 10000.0,
                    paymentMethod = PaymentMethod.BANK.name,
                    paymentRef = "HBL-33019",
                    status = BookingStatus.RESERVED.name,
                    notes = "Arriving evening"
                )
            ).getOrThrow()
            updateRoomStatus(savedRoomIds[3], RoomStatus.RESERVED, bk2Id)

            val menu = listOf(
                MenuItem(propertyId = propId, nameEn = "Chicken Karahi", nameUr = "چکن کڑاہی", category = "Karahi & BBQ", price = 2200.0, halfPrice = 1200.0, prepMinutes = 25),
                MenuItem(propertyId = propId, nameEn = "Peshawari Chapli Kabab", nameUr = "پشاوری چپلی کباب", category = "Karahi & BBQ", price = 950.0, halfPrice = 500.0, prepMinutes = 15),
                MenuItem(propertyId = propId, nameEn = "Mutton Dum Biryani", nameUr = "مٹن دم بریانی", category = "Rice", price = 850.0, halfPrice = 480.0, prepMinutes = 12),
                MenuItem(propertyId = propId, nameEn = "Dal Makhani", nameUr = "دال مکھنی", category = "Veg & Lentils", price = 650.0, halfPrice = 380.0, prepMinutes = 15),
                MenuItem(propertyId = propId, nameEn = "Tandoori Roghni Naan", nameUr = "تندوری روغنی نان", category = "Tandoor", price = 90.0, halfPrice = 0.0, prepMinutes = 5),
                MenuItem(propertyId = propId, nameEn = "Kashmiri Pink Chai", nameUr = "کشمیری گلابی چائے", category = "Tea & Drinks", price = 180.0, halfPrice = 0.0, prepMinutes = 6),
                MenuItem(propertyId = propId, nameEn = "Doodh Patti Chai", nameUr = "دودھ پتی چائے", category = "Tea & Drinks", price = 140.0, halfPrice = 0.0, prepMinutes = 5),
                MenuItem(propertyId = propId, nameEn = "Fresh Mint Margarita", nameUr = "فریش منٹ مارگریٹا", category = "Tea & Drinks", price = 280.0, halfPrice = 0.0, prepMinutes = 4)
            )
            menu.forEach { saveMenuItem(it) }

            createOrder(
                RestaurantOrder(
                    propertyId = propId,
                    orderNumber = "ORD-101",
                    orderType = OrderType.ROOM_SERVICE.name,
                    bookingId = bk1Id,
                    roomNumber = "101",
                    guestName = "Ahmed Raza Khan",
                    itemsSummary = "1x Chicken Karahi (Half), 3x Roghni Naan, 2x Kashmiri Chai",
                    items = listOf(
                        "m1|Chicken Karahi|چکن کڑاہی|1|1200.0|HALF",
                        "m5|Tandoori Roghni Naan|تندوری روغنی نان|3|90.0|FULL",
                        "m6|Kashmiri Pink Chai|کشمیری گلابی چائے|2|180.0|FULL"
                    ),
                    subtotal = 1830.0,
                    taxAmount = 275.0,
                    total = 2105.0,
                    status = OrderStatus.SERVED.name,
                    paymentMethod = PaymentMethod.NONE.name,
                    paid = false,
                    notes = "Posted to Room 101"
                )
            )

            createOrder(
                RestaurantOrder(
                    propertyId = propId,
                    orderNumber = "ORD-102",
                    orderType = OrderType.DINE_IN.name,
                    tableNumber = "3",
                    guestName = "Walk-in Table 3",
                    itemsSummary = "2x Mutton Dum Biryani, 2x Doodh Patti Chai",
                    items = listOf(
                        "m3|Mutton Dum Biryani|مٹن دم بریانی|2|850.0|FULL",
                        "m7|Doodh Patti Chai|دودھ پتی چائے|2|140.0|FULL"
                    ),
                    subtotal = 1980.0,
                    taxAmount = 297.0,
                    total = 2277.0,
                    status = OrderStatus.PREPARING.name,
                    paymentMethod = PaymentMethod.CASH.name,
                    paid = false
                )
            )

            val inv = listOf(
                InventoryItem(propertyId = propId, nameEn = "Super Kernel Basmati Rice", nameUr = "باسمتی چاول", category = "Kitchen", unit = "kg", quantity = 38.0, minThreshold = 10.0, unitCost = 360.0, supplierName = "Mingora Mandi"),
                InventoryItem(propertyId = propId, nameEn = "Fresh Chicken", nameUr = "تازہ مرغی", category = "Kitchen", unit = "kg", quantity = 6.0, minThreshold = 8.0, unitCost = 620.0, supplierName = "Swat Poultry"),
                InventoryItem(propertyId = propId, nameEn = "Cooking Oil", nameUr = "کوکنگ آئل", category = "Kitchen", unit = "L", quantity = 24.0, minThreshold = 10.0, unitCost = 540.0, supplierName = "Metro Wholesale"),
                InventoryItem(propertyId = propId, nameEn = "Bath Towels", nameUr = "غسل کے تولیے", category = "Housekeeping", unit = "pcs", quantity = 14.0, minThreshold = 20.0, unitCost = 850.0, supplierName = "Faisalabad Textiles"),
                InventoryItem(propertyId = propId, nameEn = "Tea Leaves (Patti)", nameUr = "چائے کی پتی", category = "Kitchen", unit = "kg", quantity = 4.5, minThreshold = 2.0, unitCost = 1450.0, supplierName = "Peshawar Tea Co.")
            )
            inv.forEach { saveInventoryItem(it) }

            val expenses = listOf(
                Expense(propertyId = propId, title = "Fresh Vegetables & Meat", category = "Groceries", amount = 14500.0, paymentMethod = PaymentMethod.CASH.name, expenseDateMillis = now),
                Expense(propertyId = propId, title = "PESCO Electricity & Generator Diesel", category = "Utilities", amount = 22000.0, paymentMethod = PaymentMethod.BANK.name, expenseDateMillis = now - dayMs),
                Expense(propertyId = propId, title = "Room Heater Repair", category = "Maintenance", amount = 3200.0, paymentMethod = PaymentMethod.EASYPAISA.name, expenseDateMillis = now)
            )
            expenses.forEach { saveExpense(it) }

            val staff = listOf(
                StaffMember(propertyId = propId, name = "Tariq Mehmood", phone = "0345-9001122", role = StaffRole.OWNER.name, pinCode = "0000", monthlySalary = 0.0, presentToday = true),
                StaffMember(propertyId = propId, name = "Bilal Khan", phone = "0312-4455667", role = StaffRole.RECEPTIONIST.name, pinCode = "0000", monthlySalary = 38000.0, advanceTaken = 5000.0, presentToday = true),
                StaffMember(propertyId = propId, name = "Ustad Gulzar", phone = "0301-7788990", role = StaffRole.KITCHEN.name, pinCode = "0000", monthlySalary = 55000.0, advanceTaken = 10000.0, presentToday = true),
                StaffMember(propertyId = propId, name = "Kamran Ali", phone = "0334-1122334", role = StaffRole.WAITER.name, pinCode = "0000", monthlySalary = 28000.0, presentToday = true),
                StaffMember(propertyId = propId, name = "Nadia Bibi", phone = "0346-9988771", role = StaffRole.HOUSEKEEPING.name, pinCode = "0000", monthlySalary = 26000.0, presentToday = false)
            )
            staff.forEach { saveStaff(it) }

            logActivity(
                propertyId = propId,
                actorName = "Owner",
                actorRole = StaffRole.OWNER.name,
                action = "DEMO_INITIALIZED",
                details = "Initialized ${property.nameEn} with Swat Valley demo rooms, menu, and staff"
            )
            Result.success(propId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
