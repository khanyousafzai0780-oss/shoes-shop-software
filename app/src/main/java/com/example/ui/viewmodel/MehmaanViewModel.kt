package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ActivityLog
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.Expense
import com.example.data.model.Guest
import com.example.data.model.InventoryItem
import com.example.data.model.MenuItem
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.Property
import com.example.data.model.RestaurantOrder
import com.example.data.model.Room
import com.example.data.model.RoomStatus
import com.example.data.model.StaffMember
import com.example.data.model.StaffRole
import com.example.data.repository.MehmaanRepository
import com.example.data.repository.VoiceAiDecision
import com.example.data.repository.VoiceAiRepository
import com.example.i18n.AppLanguage
import com.example.util.BillingCalculator
import com.example.util.Formatters
import com.example.util.PrintDocumentType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class VoiceUiState(
    val isListening: Boolean = false,
    val isProcessing: Boolean = false,
    val transcript: String = "",
    val replyText: String = "",
    val pendingDecision: VoiceAiDecision? = null,
    val errorMessage: String? = null,
    val ttsEnabled: Boolean = true
)

class MehmaanViewModel(
    private val repository: MehmaanRepository,
    private val voiceAiRepository: VoiceAiRepository,
    private val currentUserId: String
) : ViewModel() {

    private fun <T> Flow<List<T>>.toUiStateFlow(label: String): StateFlow<UiState<List<T>>> =
        this.map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val propertiesState = repository.observeProperties().toUiStateFlow("properties")
    val roomsState = repository.observeRooms().toUiStateFlow("rooms")
    val guestsState = repository.observeGuests().toUiStateFlow("guests")
    val bookingsState = repository.observeBookings().toUiStateFlow("bookings")
    val menuState = repository.observeMenuItems().toUiStateFlow("menuItems")
    val ordersState = repository.observeOrders().toUiStateFlow("orders")
    val inventoryState = repository.observeInventory().toUiStateFlow("inventory")
    val expensesState = repository.observeExpenses().toUiStateFlow("expenses")
    val staffState = repository.observeStaff().toUiStateFlow("staff")
    val activityLogsState = repository.observeActivityLogs().toUiStateFlow("activityLogs")

    private val _selectedPropertyId = MutableStateFlow<String?>(null)
    val selectedPropertyId: StateFlow<String?> = _selectedPropertyId.asStateFlow()

    private val _language = MutableStateFlow(AppLanguage.ENGLISH)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _useUrduDigits = MutableStateFlow(false)
    val useUrduDigits: StateFlow<Boolean> = _useUrduDigits.asStateFlow()

    private val _activeStaff = MutableStateFlow(
        StaffMember(name = "Owner", role = StaffRole.OWNER.name, pinCode = "0000")
    )
    val activeStaff: StateFlow<StaffMember> = _activeStaff.asStateFlow()

    private val _cartItems = MutableStateFlow<List<OrderLineItem>>(emptyList())
    val cartItems: StateFlow<List<OrderLineItem>> = _cartItems.asStateFlow()

    private val _printPreviewDoc = MutableStateFlow<PrintDocumentType?>(null)
    val printPreviewDoc: StateFlow<PrintDocumentType?> = _printPreviewDoc.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _voiceState = MutableStateFlow(VoiceUiState())
    val voiceState: StateFlow<VoiceUiState> = _voiceState.asStateFlow()

    private val _showVoiceSheet = MutableStateFlow(false)
    val showVoiceSheet: StateFlow<Boolean> = _showVoiceSheet.asStateFlow()

    private val _openNewBookingDialog = MutableStateFlow(false)
    val openNewBookingDialog: StateFlow<Boolean> = _openNewBookingDialog.asStateFlow()

    fun activeProperty(): Property {
        val list = (propertiesState.value as? UiState.Success)?.data.orEmpty()
        val chosen = list.firstOrNull { it.id == _selectedPropertyId.value } ?: list.firstOrNull()
        return chosen ?: Property(userId = currentUserId)
    }

    fun selectProperty(property: Property) {
        _selectedPropertyId.value = property.id
        _language.value = AppLanguage.fromCode(property.preferredLang)
        _useUrduDigits.value = property.useUrduDigits
    }

    fun syncPrefsFromProperty(property: Property) {
        if (_selectedPropertyId.value == null && property.id.isNotBlank()) {
            _selectedPropertyId.value = property.id
            _language.value = AppLanguage.fromCode(property.preferredLang)
            _useUrduDigits.value = property.useUrduDigits
        }
    }

    fun toggleLanguage() {
        val next = if (_language.value == AppLanguage.ENGLISH) AppLanguage.URDU else AppLanguage.ENGLISH
        _language.value = next
        val prop = activeProperty()
        if (prop.id.isNotBlank()) {
            viewModelScope.launch {
                repository.updateLanguagePrefs(prop.id, next.code, _useUrduDigits.value)
            }
        }
    }

    fun setUrduDigits(enabled: Boolean) {
        _useUrduDigits.value = enabled
        val prop = activeProperty()
        if (prop.id.isNotBlank()) {
            viewModelScope.launch {
                repository.updateLanguagePrefs(prop.id, _language.value.code, enabled)
            }
        }
    }

    fun switchStaffProfile(staff: StaffMember) {
        _activeStaff.value = staff
        logAction("SWITCH_STAFF", "Active user switched to ${staff.name} (${staff.role})")
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun postMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun openPrintPreview(doc: PrintDocumentType) {
        _printPreviewDoc.value = doc
    }

    fun closePrintPreview() {
        _printPreviewDoc.value = null
    }

    fun setShowVoiceSheet(show: Boolean) {
        _showVoiceSheet.value = show
    }

    fun setOpenNewBookingDialog(open: Boolean) {
        _openNewBookingDialog.value = open
    }

    // --- Onboarding & Property ---

    fun completeOnboardingWithDemo(property: Property) {
        viewModelScope.launch {
            val res = repository.seedDemoData(
                property.copy(
                    preferredLang = _language.value.code,
                    useUrduDigits = _useUrduDigits.value,
                    onboardingCompleted = true
                )
            )
            res.onSuccess { propId ->
                _selectedPropertyId.value = propId
                _snackbarMessage.value = "Setup complete"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Setup failed"
            }
        }
    }

    fun savePropertySettings(property: Property) {
        viewModelScope.launch {
            repository.saveProperty(property)
                .onSuccess { propId ->
                    _selectedPropertyId.value = propId
                    logAction("UPDATE_PROPERTY", "Updated ${property.nameEn} tax=${property.taxRatePercent}%")
                    _snackbarMessage.value = "Saved"
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Save failed" }
        }
    }

    // --- Rooms ---

    fun saveRoom(room: Room) {
        viewModelScope.launch {
            val propId = activeProperty().id
            repository.saveRoom(room.copy(propertyId = propId))
                .onSuccess {
                    logAction(if (room.id.isBlank()) "ADD_ROOM" else "EDIT_ROOM", "Room ${room.roomNumber} (${room.pricePerNight})")
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save room" }
        }
    }

    fun updateRoomStatus(roomId: String, roomNumber: String, status: RoomStatus) {
        viewModelScope.launch {
            repository.updateRoomStatus(roomId, status)
                .onSuccess {
                    logAction("ROOM_STATUS", "Room $roomNumber -> ${status.name}")
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    // --- Bookings & Combined Billing ---

    fun createBookingChecked(
        booking: Booking,
        conflictErrorMsg: String,
        onSuccess: () -> Unit
    ) {
        val allBookings = (bookingsState.value as? UiState.Success)?.data.orEmpty()
        if (BillingCalculator.hasBookingConflict(allBookings, booking.roomId, booking.checkInMillis, booking.checkOutMillis)) {
            _snackbarMessage.value = conflictErrorMsg
            return
        }
        viewModelScope.launch {
            val prop = activeProperty()
            val guestId = repository.saveGuest(
                Guest(
                    propertyId = prop.id,
                    name = booking.guestName,
                    phone = booking.guestPhone,
                    cnic = booking.guestCnic,
                    address = booking.guestAddress,
                    totalVisits = 1L,
                    totalSpent = booking.advancePaid
                )
            ).getOrDefault("")

            val bill = BillingCalculator.calculateBookingBill(
                nights = booking.nights.toInt(),
                nightlyRate = booking.nightlyRate,
                weekendMultiplier = prop.weekendMultiplier,
                extraCharges = booking.extraCharges,
                restaurantTotal = booking.restaurantTotal,
                discountAmount = booking.discountAmount,
                taxRatePercent = prop.taxRatePercent,
                serviceChargePercent = prop.serviceChargePercent,
                advancePaid = booking.advancePaid,
                paidAmount = booking.paidAmount
            )

            val payload = booking.copy(
                propertyId = prop.id,
                guestId = guestId,
                taxAmount = bill.taxAmount,
                serviceChargeAmount = bill.serviceChargeAmount
            )
            repository.createBooking(payload)
                .onSuccess { bkId ->
                    val targetRoomStatus = if (booking.status == BookingStatus.CHECKED_IN.name) RoomStatus.OCCUPIED else RoomStatus.RESERVED
                    repository.updateRoomStatus(booking.roomId, targetRoomStatus, bkId)
                    logAction("NEW_BOOKING", "Room ${booking.roomNumber} for ${booking.guestName}")
                    onSuccess()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Booking failed" }
        }
    }

    fun checkInBooking(booking: Booking) {
        viewModelScope.launch {
            repository.updateBooking(booking.copy(status = BookingStatus.CHECKED_IN.name))
                .onSuccess {
                    repository.updateRoomStatus(booking.roomId, RoomStatus.OCCUPIED, booking.id)
                    logAction("CHECK_IN", "Room ${booking.roomNumber} (${booking.guestName})")
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Check-in failed" }
        }
    }

    fun checkOutBooking(booking: Booking) {
        viewModelScope.launch {
            repository.updateBooking(booking.copy(status = BookingStatus.CHECKED_OUT.name))
                .onSuccess {
                    repository.updateRoomStatus(booking.roomId, RoomStatus.CLEANING, "")
                    logAction("CHECK_OUT", "Room ${booking.roomNumber} (${booking.guestName})")
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Check-out failed" }
        }
    }

    fun extendBookingOneNight(booking: Booking) {
        val allBookings = (bookingsState.value as? UiState.Success)?.data.orEmpty()
        val newCheckOut = booking.checkOutMillis + 86_400_000L
        if (BillingCalculator.hasBookingConflict(allBookings, booking.roomId, booking.checkInMillis, newCheckOut, booking.id)) {
            _snackbarMessage.value = "Room reserved for next date"
            return
        }
        viewModelScope.launch {
            val prop = activeProperty()
            val newNights = booking.nights + 1L
            val bill = BillingCalculator.calculateBookingBill(
                nights = newNights.toInt(),
                nightlyRate = booking.nightlyRate,
                weekendMultiplier = prop.weekendMultiplier,
                extraCharges = booking.extraCharges,
                restaurantTotal = booking.restaurantTotal,
                discountAmount = booking.discountAmount,
                taxRatePercent = prop.taxRatePercent,
                serviceChargePercent = prop.serviceChargePercent,
                advancePaid = booking.advancePaid,
                paidAmount = booking.paidAmount
            )
            repository.updateBooking(
                booking.copy(
                    nights = newNights,
                    checkOutMillis = newCheckOut,
                    taxAmount = bill.taxAmount,
                    serviceChargeAmount = bill.serviceChargeAmount
                )
            ).onSuccess {
                logAction("EXTEND_STAY", "Room ${booking.roomNumber} extended to $newNights nights")
            }
        }
    }

    fun changeBookingRoom(booking: Booking, newRoom: Room, conflictErrorMsg: String) {
        val allBookings = (bookingsState.value as? UiState.Success)?.data.orEmpty()
        if (BillingCalculator.hasBookingConflict(allBookings, newRoom.id, booking.checkInMillis, booking.checkOutMillis, booking.id)) {
            _snackbarMessage.value = conflictErrorMsg
            return
        }
        viewModelScope.launch {
            repository.updateBooking(
                booking.copy(
                    roomId = newRoom.id,
                    roomNumber = newRoom.roomNumber,
                    nightlyRate = newRoom.pricePerNight
                )
            ).onSuccess {
                repository.updateRoomStatus(booking.roomId, RoomStatus.CLEANING, "")
                val newStatus = if (booking.status == BookingStatus.CHECKED_IN.name) RoomStatus.OCCUPIED else RoomStatus.RESERVED
                repository.updateRoomStatus(newRoom.id, newStatus, booking.id)
                logAction("CHANGE_ROOM", "${booking.guestName}: ${booking.roomNumber} -> ${newRoom.roomNumber}")
            }
        }
    }

    fun cancelBooking(booking: Booking) {
        viewModelScope.launch {
            repository.updateBooking(booking.copy(status = BookingStatus.CANCELLED.name))
                .onSuccess {
                    repository.updateRoomStatus(booking.roomId, RoomStatus.AVAILABLE, "")
                    logAction("CANCEL_BOOKING", "Room ${booking.roomNumber} (${booking.guestName})")
                }
        }
    }

    fun updateBookingBilling(
        booking: Booking,
        extraCharges: Double,
        discountAmount: Double,
        additionalPayment: Double,
        method: PaymentMethod,
        ref: String
    ) {
        viewModelScope.launch {
            val prop = activeProperty()
            val newPaid = booking.paidAmount + additionalPayment
            val bill = BillingCalculator.calculateBookingBill(
                nights = booking.nights.toInt(),
                nightlyRate = booking.nightlyRate,
                weekendMultiplier = prop.weekendMultiplier,
                extraCharges = extraCharges,
                restaurantTotal = booking.restaurantTotal,
                discountAmount = discountAmount,
                taxRatePercent = prop.taxRatePercent,
                serviceChargePercent = prop.serviceChargePercent,
                advancePaid = booking.advancePaid,
                paidAmount = newPaid
            )
            repository.updateBooking(
                booking.copy(
                    extraCharges = extraCharges,
                    discountAmount = discountAmount,
                    taxAmount = bill.taxAmount,
                    serviceChargeAmount = bill.serviceChargeAmount,
                    paidAmount = newPaid,
                    paymentMethod = method.name,
                    paymentRef = ref
                )
            ).onSuccess {
                logAction("RECORD_PAYMENT", "Room ${booking.roomNumber}: +${Formatters.formatPkr(additionalPayment)} via ${method.name}")
                _snackbarMessage.value = "Payment recorded"
            }
        }
    }

    fun attachGuestIdPhoto(guest: Guest, photoUri: String) {
        viewModelScope.launch {
            repository.saveGuest(guest.copy(idPhotoUri = photoUri))
                .onSuccess { logAction("ATTACH_GUEST_ID", "Saved ID photo for ${guest.name}") }
        }
    }

    // --- POS & Kitchen ---

    fun addToCart(item: MenuItem, isHalf: Boolean) {
        val portion = if (isHalf && item.halfPrice > 0) "HALF" else "FULL"
        val unitPrice = if (portion == "HALF") item.halfPrice else item.price
        val current = _cartItems.value.toMutableList()
        val idx = current.indexOfFirst { it.menuItemId == item.id && it.portion == portion }
        if (idx >= 0) {
            current[idx] = current[idx].copy(qty = current[idx].qty + 1)
        } else {
            current.add(OrderLineItem(item.id, item.nameEn, item.nameUr, 1, unitPrice, portion))
        }
        _cartItems.value = current
    }

    fun decrementCartItem(line: OrderLineItem) {
        val current = _cartItems.value.toMutableList()
        val idx = current.indexOfFirst { it.menuItemId == line.menuItemId && it.portion == line.portion }
        if (idx >= 0) {
            if (current[idx].qty > 1) {
                current[idx] = current[idx].copy(qty = current[idx].qty - 1)
            } else {
                current.removeAt(idx)
            }
        }
        _cartItems.value = current
    }

    fun clearCart() {
        _cartItems.value = emptyList()
    }

    fun submitPosOrder(
        orderType: OrderType,
        tableNumber: String,
        targetBooking: Booking?,
        discountAmount: Double,
        notes: String,
        onCreated: (RestaurantOrder) -> Unit
    ) {
        val lines = _cartItems.value
        if (lines.isEmpty()) return
        val prop = activeProperty()
        val subtotal = lines.sumOf { it.qty * it.unitPrice }
        val (safeDiscount, tax, total) = BillingCalculator.calculateOrderTotals(subtotal, discountAmount, prop.taxRatePercent)
        val summary = lines.joinToString(", ") { "${it.qty}x ${it.nameEn} (${it.portion})" }
        val encoded = lines.map { it.encode() }
        val orderNum = "ORD-${(System.currentTimeMillis() % 10000).toString().padStart(4, '0')}"

        val order = RestaurantOrder(
            propertyId = prop.id,
            orderNumber = orderNum,
            orderType = orderType.name,
            tableNumber = if (orderType == OrderType.DINE_IN) tableNumber else "",
            bookingId = if (orderType == OrderType.ROOM_SERVICE) targetBooking?.id.orEmpty() else "",
            roomNumber = if (orderType == OrderType.ROOM_SERVICE) targetBooking?.roomNumber.orEmpty() else "",
            guestName = targetBooking?.guestName ?: if (tableNumber.isNotBlank()) "Table $tableNumber" else orderType.name,
            itemsSummary = summary,
            items = encoded,
            subtotal = subtotal,
            taxAmount = tax,
            discountAmount = safeDiscount,
            total = total,
            status = OrderStatus.NEW.name,
            paymentMethod = PaymentMethod.NONE.name,
            paid = false,
            notes = notes
        )

        viewModelScope.launch {
            repository.createOrder(order)
                .onSuccess { orderId ->
                    if (orderType == OrderType.ROOM_SERVICE && targetBooking != null) {
                        val updatedRestTotal = targetBooking.restaurantTotal + total
                        val bill = BillingCalculator.calculateBookingBill(
                            nights = targetBooking.nights.toInt(),
                            nightlyRate = targetBooking.nightlyRate,
                            weekendMultiplier = prop.weekendMultiplier,
                            extraCharges = targetBooking.extraCharges,
                            restaurantTotal = updatedRestTotal,
                            discountAmount = targetBooking.discountAmount,
                            taxRatePercent = prop.taxRatePercent,
                            serviceChargePercent = prop.serviceChargePercent,
                            advancePaid = targetBooking.advancePaid,
                            paidAmount = targetBooking.paidAmount
                        )
                        repository.updateBooking(
                            targetBooking.copy(
                                restaurantTotal = updatedRestTotal,
                                taxAmount = bill.taxAmount,
                                serviceChargeAmount = bill.serviceChargeAmount
                            )
                        )
                    }
                    _cartItems.value = emptyList()
                    logAction("CREATE_ORDER", "$orderNum ($summary) = ${Formatters.formatPkr(total)}")
                    onCreated(order.copy(id = orderId))
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Order failed" }
        }
    }

    fun updateOrderStatus(order: RestaurantOrder, nextStatus: OrderStatus) {
        viewModelScope.launch {
            repository.updateOrderStatus(order.id, nextStatus)
                .onSuccess { logAction("ORDER_STATUS", "${order.orderNumber} -> ${nextStatus.name}") }
        }
    }

    fun settleOrder(order: RestaurantOrder, method: PaymentMethod, ref: String) {
        viewModelScope.launch {
            repository.settleOrderPayment(order.id, method, ref, order.discountAmount, order.taxAmount, order.total)
                .onSuccess {
                    logAction("SETTLE_ORDER", "${order.orderNumber} paid ${Formatters.formatPkr(order.total)} via ${method.name}")
                }
        }
    }

    fun saveMenuItem(item: MenuItem) {
        viewModelScope.launch {
            repository.saveMenuItem(item.copy(propertyId = activeProperty().id))
                .onSuccess { logAction("SAVE_MENU", "${item.nameEn} (${item.price})") }
        }
    }

    fun toggleMenuAvailability(item: MenuItem) {
        viewModelScope.launch {
            repository.toggleMenuAvailability(item.id, !item.available)
        }
    }

    // --- Inventory, Expenses, Staff ---

    fun saveInventoryItem(item: InventoryItem) {
        viewModelScope.launch {
            repository.saveInventoryItem(item.copy(propertyId = activeProperty().id))
                .onSuccess { logAction("SAVE_INVENTORY", "${item.nameEn}: ${item.quantity} ${item.unit}") }
        }
    }

    fun saveExpense(expense: Expense) {
        viewModelScope.launch {
            repository.saveExpense(expense.copy(propertyId = activeProperty().id, expenseDateMillis = System.currentTimeMillis()))
                .onSuccess { logAction("ADD_EXPENSE", "${expense.title}: ${Formatters.formatPkr(expense.amount)}") }
        }
    }

    fun saveStaffMember(staff: StaffMember) {
        viewModelScope.launch {
            repository.saveStaff(staff.copy(propertyId = activeProperty().id))
                .onSuccess { logAction("SAVE_STAFF", "${staff.name} (${staff.role})") }
        }
    }

    fun toggleAttendance(staff: StaffMember) {
        viewModelScope.launch {
            repository.toggleStaffAttendance(staff.id, !staff.presentToday)
        }
    }

    fun deleteItem(collection: String, id: String, label: String) {
        viewModelScope.launch {
            repository.deleteDocument(collection, id)
                .onSuccess { logAction("DELETE_$collection", "Deleted $label") }
        }
    }

    // --- Voice AI Assistant ---

    fun setVoiceListening(listening: Boolean) {
        _voiceState.value = _voiceState.value.copy(isListening = listening, errorMessage = null)
    }

    fun setVoiceError(message: String) {
        _voiceState.value = _voiceState.value.copy(isListening = false, isProcessing = false, errorMessage = message)
    }

    fun toggleTts() {
        _voiceState.value = _voiceState.value.copy(ttsEnabled = !_voiceState.value.ttsEnabled)
    }

    fun submitVoiceUtterance(utterance: String, onSpeakReply: (String) -> Unit) {
        if (utterance.isBlank()) return
        _voiceState.value = _voiceState.value.copy(
            isListening = false,
            isProcessing = true,
            transcript = utterance,
            errorMessage = null,
            pendingDecision = null
        )
        viewModelScope.launch {
            val summary = buildLiveSnapshotForAi()
            val result = voiceAiRepository.processCommand(utterance, _language.value.code, summary)
            result.onSuccess { decision ->
                _voiceState.value = _voiceState.value.copy(
                    isProcessing = false,
                    replyText = decision.replyText,
                    pendingDecision = if (decision.requiresConfirmation) decision else null
                )
                if (_voiceState.value.ttsEnabled && decision.replyText.isNotBlank()) {
                    onSpeakReply(decision.replyText)
                }
                if (!decision.requiresConfirmation) {
                    executeConfirmedVoiceAction(decision)
                }
            }.onFailure { err ->
                _voiceState.value = _voiceState.value.copy(
                    isProcessing = false,
                    errorMessage = err.localizedMessage ?: "Voice AI error"
                )
            }
        }
    }

    fun dismissPendingVoiceAction() {
        _voiceState.value = _voiceState.value.copy(pendingDecision = null)
    }

    fun executeConfirmedVoiceAction(decision: VoiceAiDecision, onNavigate: (String) -> Unit = {}) {
        val rooms = (roomsState.value as? UiState.Success)?.data.orEmpty()
        val bookings = (bookingsState.value as? UiState.Success)?.data.orEmpty()
        val menu = (menuState.value as? UiState.Success)?.data.orEmpty()

        when (decision.actionType) {
            "NAVIGATE" -> if (decision.targetRoute.isNotBlank()) onNavigate(decision.targetRoute)
            "OPEN_NEW_BOOKING" -> {
                onNavigate("rooms")
                _openNewBookingDialog.value = true
            }
            "CHECK_IN_ROOM" -> {
                val room = rooms.firstOrNull { it.roomNumber.equals(decision.targetRoomNumber.trim(), ignoreCase = true) }
                val reservedBooking = bookings.firstOrNull {
                    it.roomNumber.equals(decision.targetRoomNumber.trim(), ignoreCase = true) &&
                        it.status == BookingStatus.RESERVED.name
                }
                if (reservedBooking != null) {
                    checkInBooking(reservedBooking)
                    _snackbarMessage.value = "Room ${reservedBooking.roomNumber} checked in"
                } else if (room != null) {
                    updateRoomStatus(room.id, room.roomNumber, RoomStatus.OCCUPIED)
                    _snackbarMessage.value = "Room ${room.roomNumber} marked Occupied"
                } else {
                    _snackbarMessage.value = "Room ${decision.targetRoomNumber} not found"
                }
            }
            "CHECK_OUT_ROOM" -> {
                val activeBk = bookings.firstOrNull {
                    it.roomNumber.equals(decision.targetRoomNumber.trim(), ignoreCase = true) &&
                        it.status == BookingStatus.CHECKED_IN.name
                }
                if (activeBk != null) {
                    checkOutBooking(activeBk)
                    _snackbarMessage.value = "Room ${activeBk.roomNumber} checked out"
                } else {
                    _snackbarMessage.value = "No active stay for Room ${decision.targetRoomNumber}"
                }
            }
            "PRINT_GUEST_BILL" -> {
                val q = decision.targetGuestQuery.trim().lowercase()
                val bk = bookings.firstOrNull { it.guestName.lowercase().contains(q) || it.roomNumber.lowercase() == q }
                if (bk != null) {
                    openPrintPreview(PrintDocumentType.GuestInvoiceA4(bk))
                } else {
                    _snackbarMessage.value = "Guest '${decision.targetGuestQuery}' not found"
                }
            }
            "CREATE_ORDER" -> {
                val prop = activeProperty()
                val matchedLines = parseOrderTextToLines(decision.orderItemsText, menu)
                if (matchedLines.isNotEmpty()) {
                    _cartItems.value = matchedLines
                    submitPosOrder(
                        orderType = OrderType.DINE_IN,
                        tableNumber = decision.targetTableNumber.ifBlank { "1" },
                        targetBooking = null,
                        discountAmount = 0.0,
                        notes = "Voice order (${prop.nameEn})"
                    ) {
                        _snackbarMessage.value = "Order ${it.orderNumber} sent to Kitchen"
                    }
                } else {
                    _snackbarMessage.value = "Could not match menu items: ${decision.orderItemsText}"
                }
            }
        }
        _voiceState.value = _voiceState.value.copy(pendingDecision = null)
    }

    private fun parseOrderTextToLines(text: String, menu: List<MenuItem>): List<OrderLineItem> {
        if (text.isBlank() || menu.isEmpty()) return emptyList()
        val parts = text.split(",", "aur", "and").map { it.trim() }.filter { it.isNotBlank() }
        val result = mutableListOf<OrderLineItem>()
        for (part in parts) {
            val qtyMatch = Regex("""(\d+)""").find(part)
            val qty = qtyMatch?.groupValues?.get(1)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
            val cleaned = part.replace(Regex("""\d+x?"""), "").trim().lowercase()
            val item = menu.firstOrNull {
                it.nameEn.lowercase().contains(cleaned) ||
                    cleaned.split(" ").any { word -> word.length >= 3 && it.nameEn.lowercase().contains(word) }
            }
            if (item != null) {
                result.add(OrderLineItem(item.id, item.nameEn, item.nameUr, qty, item.price, "FULL"))
            }
        }
        return result
    }

    private fun buildLiveSnapshotForAi(): String {
        val prop = activeProperty()
        val rooms = (roomsState.value as? UiState.Success)?.data.orEmpty().filter { it.propertyId == prop.id }
        val bookings = (bookingsState.value as? UiState.Success)?.data.orEmpty().filter { it.propertyId == prop.id }
        val orders = (ordersState.value as? UiState.Success)?.data.orEmpty().filter { it.propertyId == prop.id }
        val expenses = (expensesState.value as? UiState.Success)?.data.orEmpty().filter { it.propertyId == prop.id }
        val menu = (menuState.value as? UiState.Success)?.data.orEmpty().filter { it.propertyId == prop.id }

        val occupied = rooms.count { it.status == RoomStatus.OCCUPIED.name }
        val available = rooms.count { it.status == RoomStatus.AVAILABLE.name }
        val activeBookings = bookings.filter { it.status == BookingStatus.CHECKED_IN.name || it.status == BookingStatus.RESERVED.name }
        val todaySales = orders.sumOf { it.total } + bookings.filter { it.status != BookingStatus.CANCELLED.name }.sumOf { it.paidAmount + it.advancePaid }
        val totalExpenses = expenses.sumOf { it.amount }

        return """
            Hotel: ${prop.nameEn} (${prop.nameUr}), Tax: ${prop.taxRatePercent}%
            Rooms: Total=${rooms.size}, Occupied=$occupied, Available=$available
            Active/Reserved Bookings: ${activeBookings.joinToString("; ") { "Room ${it.roomNumber}: ${it.guestName} (${it.status})" }}
            Running Kitchen Orders: ${orders.count { it.status != OrderStatus.BILLED.name && it.status != OrderStatus.CANCELLED.name }}
            Recorded Revenue (PKR): ${todaySales.toLong()}
            Total Expenses (PKR): ${totalExpenses.toLong()}
            Menu Items: ${menu.joinToString(", ") { "${it.nameEn} (Rs ${it.price.toLong()})" }}
        """.trimIndent()
    }

    private fun logAction(action: String, details: String) {
        val propId = activeProperty().id.ifBlank { "default" }
        val staff = _activeStaff.value
        viewModelScope.launch {
            repository.logActivity(propId, staff.name, staff.role, action, details)
        }
    }

    companion object {
        private const val TAG = "MehmaanVM"
        private const val STOP_TIMEOUT_MS = 5000L
    }
}
