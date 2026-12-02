package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.Guest
import com.example.data.model.PaymentMethod
import com.example.data.model.Property
import com.example.data.model.Room
import com.example.data.model.RoomStatus
import com.example.data.model.RoomType
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.LocalUseUrduDigits
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusAvailableBg
import com.example.ui.theme.StatusCleaning
import com.example.ui.theme.StatusCleaningBg
import com.example.ui.theme.StatusMaintenance
import com.example.ui.theme.StatusMaintenanceBg
import com.example.ui.theme.StatusOccupied
import com.example.ui.theme.StatusOccupiedBg
import com.example.ui.theme.StatusReserved
import com.example.ui.theme.StatusReservedBg
import com.example.util.BillingCalculator
import com.example.util.Formatters
import com.example.util.PrintDocumentType

@Composable
fun RoomsAndBookingsScreen(
    property: Property,
    rooms: List<Room>,
    bookings: List<Booking>,
    guests: List<Guest>,
    language: AppLanguage,
    externalOpenNewBooking: Boolean,
    onClearExternalNewBooking: () -> Unit,
    onSaveRoom: (Room) -> Unit,
    onUpdateRoomStatus: (String, String, RoomStatus) -> Unit,
    onCreateBooking: (Booking, String, () -> Unit) -> Unit,
    onCheckIn: (Booking) -> Unit,
    onCheckOut: (Booking) -> Unit,
    onExtendStay: (Booking) -> Unit,
    onChangeRoom: (Booking, Room, String) -> Unit,
    onCancelBooking: (Booking) -> Unit,
    onRecordBookingBilling: (Booking, Double, Double, Double, PaymentMethod, String) -> Unit,
    onAttachGuestPhoto: (Guest, String) -> Unit,
    onOpenPrintPreview: (PrintDocumentType) -> Unit
) {
    val strings = LocalAppStrings.current
    val useUrduDigits = LocalUseUrduDigits.current
    val isUrdu = language == AppLanguage.URDU

    var selectedTab by remember { mutableIntStateOf(0) }
    var statusFilter by remember { mutableStateOf<RoomStatus?>(null) }
    var editingRoom by remember { mutableStateOf<Room?>(null) }
    var showRoomDialog by remember { mutableStateOf(false) }
    var showBookingDialog by remember(externalOpenNewBooking) { mutableStateOf(externalOpenNewBooking) }
    var preselectedRoom by remember { mutableStateOf<Room?>(null) }
    var billBooking by remember { mutableStateOf<Booking?>(null) }
    var changeRoomTarget by remember { mutableStateOf<Booking?>(null) }
    var guestSearch by remember { mutableStateOf("") }

    var pendingPhotoGuest by remember { mutableStateOf<Guest?>(null) }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val guest = pendingPhotoGuest
        if (uri != null && guest != null) {
            onAttachGuestPhoto(guest, uri.toString())
        }
        pendingPhotoGuest = null
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (selectedTab == 0) {
                        editingRoom = null
                        showRoomDialog = true
                    } else {
                        preselectedRoom = rooms.firstOrNull { it.status == RoomStatus.AVAILABLE.name }
                        showBookingDialog = true
                    }
                },
                modifier = Modifier.testTag("rooms_bookings_fab"),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = {
                    Text(if (selectedTab == 0) strings["add_room"] else strings["action_new_booking"])
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(strings["tab_room_grid"]) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings["tab_bookings"]) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(strings["tab_guests"]) }
                )
            }

            when (selectedTab) {
                0 -> {
                    // Room Grid
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = statusFilter == null,
                                onClick = { statusFilter = null },
                                label = { Text("${strings["all_label"]} (${rooms.size})") }
                            )
                        }
                        items(RoomStatus.entries) { st ->
                            val count = rooms.count { it.status == st.name }
                            FilterChip(
                                selected = statusFilter == st,
                                onClick = { statusFilter = if (statusFilter == st) null else st },
                                label = { Text("${roomStatusLabel(st, strings)} ($count)") }
                            )
                        }
                    }

                    val filteredRooms = rooms.filter { statusFilter == null || it.status == statusFilter?.name }
                        .sortedBy { it.roomNumber }

                    if (filteredRooms.isEmpty()) {
                        EmptyStateBox(Icons.Default.Bed, strings["empty_rooms"])
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 164.dp),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filteredRooms, key = { it.id }) { room ->
                                val st = RoomStatus.safeValueOf(room.status)
                                val (fg, bg) = roomStatusColors(st)
                                var statusMenuOpen by remember { mutableStateOf(false) }

                                Card(
                                    onClick = {
                                        if (st == RoomStatus.AVAILABLE) {
                                            preselectedRoom = room
                                            showBookingDialog = true
                                        } else {
                                            val linkedBooking = bookings.firstOrNull {
                                                it.id == room.currentBookingId ||
                                                    (it.roomId == room.id && (it.status == BookingStatus.CHECKED_IN.name || it.status == BookingStatus.RESERVED.name))
                                            }
                                            if (linkedBooking != null) billBooking = linkedBooking
                                            else statusMenuOpen = true
                                        }
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(84.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(R.drawable.img_room_deluxe_1796220579469),
                                                contentDescription = room.roomNumber,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Surface(
                                                color = bg,
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(8.dp)
                                            ) {
                                                Text(
                                                    text = roomStatusLabel(st, strings),
                                                    color = fg,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    editingRoom = room
                                                    showRoomDialog = true
                                                },
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(2.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Edit,
                                                    contentDescription = strings["edit_room"],
                                                    tint = Color.White
                                                )
                                            }
                                        }

                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "${strings["room_number"]} ${Formatters.toDigits(room.roomNumber, useUrduDigits)}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = roomTypeLabel(RoomType.safeValueOf(room.type), strings),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = "${Formatters.formatPkr(room.pricePerNight, useUrduDigits, isUrdu)} ${strings["per_night_short"]}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Box {
                                                AssistChip(
                                                    onClick = { statusMenuOpen = true },
                                                    label = { Text(roomStatusLabel(st, strings), style = MaterialTheme.typography.labelSmall) }
                                                )
                                                DropdownMenu(
                                                    expanded = statusMenuOpen,
                                                    onDismissRequest = { statusMenuOpen = false }
                                                ) {
                                                    RoomStatus.entries.forEach { target ->
                                                        DropdownMenuItem(
                                                            text = { Text(roomStatusLabel(target, strings)) },
                                                            onClick = {
                                                                statusMenuOpen = false
                                                                onUpdateRoomStatus(room.id, room.roomNumber, target)
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Bookings List
                    if (bookings.isEmpty()) {
                        EmptyStateBox(Icons.Default.CalendarMonth, strings["empty_bookings"])
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 90.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(bookings.sortedByDescending { it.checkInMillis }, key = { it.id }) { bk ->
                                val st = BookingStatus.safeValueOf(bk.status)
                                val bill = BillingCalculator.calculateBookingBill(
                                    nights = bk.nights.toInt(),
                                    nightlyRate = bk.nightlyRate,
                                    weekendMultiplier = property.weekendMultiplier,
                                    extraCharges = bk.extraCharges,
                                    restaurantTotal = bk.restaurantTotal,
                                    discountAmount = bk.discountAmount,
                                    taxRatePercent = property.taxRatePercent,
                                    serviceChargePercent = property.serviceChargePercent,
                                    advancePaid = bk.advancePaid,
                                    paidAmount = bk.paidAmount
                                )
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(bk.guestName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                Text(
                                                    text = "${strings["room_number"]} ${bk.roomNumber} • ${Formatters.formatNumber(bk.nights, useUrduDigits)} ${strings["nights_label"]} • ${bk.guestPhone}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Surface(
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Text(
                                                    text = bookingStatusLabel(st, strings),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${Formatters.formatDate(bk.checkInMillis, useUrduDigits)} → ${Formatters.formatDate(bk.checkOutMillis, useUrduDigits)}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Text(
                                                text = "${strings["balance_due"]}: ${Formatters.formatPkr(bill.balanceDue, useUrduDigits, isUrdu)}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (bill.balanceDue > 0) StatusMaintenance else StatusAvailable
                                            )
                                        }

                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (st == BookingStatus.RESERVED) {
                                                item {
                                                    Button(onClick = { onCheckIn(bk) }) {
                                                        Text(strings["check_in_now"])
                                                    }
                                                }
                                            }
                                            if (st == BookingStatus.CHECKED_IN) {
                                                item {
                                                    Button(onClick = { onCheckOut(bk) }) {
                                                        Text(strings["check_out_now"])
                                                    }
                                                }
                                                item {
                                                    OutlinedButton(onClick = { onExtendStay(bk) }) {
                                                        Text(strings["extend_stay"])
                                                    }
                                                }
                                                item {
                                                    OutlinedButton(onClick = { changeRoomTarget = bk }) {
                                                        Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(strings["change_room"])
                                                    }
                                                }
                                            }
                                            item {
                                                OutlinedButton(onClick = { billBooking = bk }) {
                                                    Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(strings["view_bill"])
                                                }
                                            }
                                            if (st == BookingStatus.RESERVED) {
                                                item {
                                                    TextButton(onClick = { onCancelBooking(bk) }) {
                                                        Text(strings["cancel_booking"], color = MaterialTheme.colorScheme.error)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Guest Database with CNIC search & Photo Picker ID upload
                    Column(modifier = Modifier.fillMaxSize()) {
                        OutlinedTextField(
                            value = guestSearch,
                            onValueChange = { guestSearch = it },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            placeholder = { Text(strings["search_guests_hint"]) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                        val q = guestSearch.trim().lowercase()
                        val filteredGuests = guests.filter {
                            q.isBlank() || it.name.lowercase().contains(q) ||
                                it.phone.lowercase().contains(q) || it.cnic.lowercase().contains(q)
                        }
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredGuests, key = { it.id }) { g ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (g.idPhotoUri.isNotBlank()) {
                                            AsyncImage(
                                                model = g.idPhotoUri,
                                                contentDescription = g.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Person, contentDescription = null)
                                            }
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(g.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text("${g.phone} • ${g.cnic}", style = MaterialTheme.typography.bodySmall)
                                            Text(
                                                "${strings["visits_label"]}: ${Formatters.formatNumber(g.totalVisits, useUrduDigits)} • ${strings["spent_label"]}: ${Formatters.formatPkr(g.totalSpent, useUrduDigits, isUrdu)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }

                                        IconButton(onClick = {
                                            pendingPhotoGuest = g
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }) {
                                            Icon(
                                                Icons.Default.PhotoCamera,
                                                contentDescription = strings["attach_id_photo"],
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRoomDialog) {
        RoomEditorDialog(
            initial = editingRoom,
            onDismiss = { showRoomDialog = false },
            onSave = {
                onSaveRoom(it)
                showRoomDialog = false
            }
        )
    }

    if (showBookingDialog) {
        NewBookingDialog(
            rooms = rooms,
            preselectedRoom = preselectedRoom,
            onDismiss = {
                showBookingDialog = false
                onClearExternalNewBooking()
            },
            onConfirm = { bk ->
                onCreateBooking(bk, strings["double_booking_error"]) {
                    showBookingDialog = false
                    onClearExternalNewBooking()
                }
            }
        )
    }

    billBooking?.let { bk ->
        val freshBooking = bookings.firstOrNull { it.id == bk.id } ?: bk
        CombinedBillDialog(
            booking = freshBooking,
            property = property,
            isUrdu = isUrdu,
            onDismiss = { billBooking = null },
            onSaveBilling = { extra, discount, payAmt, method, ref ->
                onRecordBookingBilling(freshBooking, extra, discount, payAmt, method, ref)
            },
            onPrintA4 = {
                onOpenPrintPreview(PrintDocumentType.GuestInvoiceA4(freshBooking))
            },
            onPrintThermal = { widthMm ->
                onOpenPrintPreview(PrintDocumentType.GuestThermalReceipt(freshBooking, widthMm))
            }
        )
    }

    changeRoomTarget?.let { bk ->
        val availableRooms = rooms.filter { it.status == RoomStatus.AVAILABLE.name }
        AlertDialog(
            onDismissRequest = { changeRoomTarget = null },
            title = { Text(strings["change_room"]) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (availableRooms.isEmpty()) {
                        Text(strings["empty_rooms"])
                    } else {
                        availableRooms.forEach { rm ->
                            OutlinedButton(
                                onClick = {
                                    onChangeRoom(bk, rm, strings["double_booking_error"])
                                    changeRoomTarget = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${strings["room_number"]} ${rm.roomNumber} (${Formatters.formatPkr(rm.pricePerNight, useUrduDigits, isUrdu)})")
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { changeRoomTarget = null }) { Text(strings["close_btn"]) }
            }
        )
    }
}

@Composable
private fun RoomEditorDialog(
    initial: Room?,
    onDismiss: () -> Unit,
    onSave: (Room) -> Unit
) {
    val strings = LocalAppStrings.current
    var roomNumber by remember { mutableStateOf(initial?.roomNumber ?: "") }
    var floor by remember { mutableStateOf(initial?.floor ?: "1") }
    var type by remember { mutableStateOf(RoomType.safeValueOf(initial?.type ?: RoomType.DOUBLE.name)) }
    var price by remember { mutableStateOf(if (initial != null) initial.pricePerNight.toLong().toString() else "7500") }
    var capacity by remember { mutableStateOf(if (initial != null) initial.capacity.toString() else "2") }
    var amenities by remember { mutableStateOf(initial?.amenities ?: "WiFi, Heater, Breakfast") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings["add_room"] else strings["edit_room"]) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = roomNumber,
                        onValueChange = { roomNumber = it },
                        label = { Text(strings["room_number"]) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = floor,
                        onValueChange = { floor = it },
                        label = { Text(strings["floor_label"]) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(RoomType.entries) { rt ->
                        FilterChip(
                            selected = type == rt,
                            onClick = { type = rt },
                            label = { Text(roomTypeLabel(rt, strings)) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = { Text(strings["price_per_night"]) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = capacity,
                        onValueChange = { capacity = it },
                        label = { Text(strings["capacity_label"]) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = amenities,
                    onValueChange = { amenities = it },
                    label = { Text(strings["amenities_label"]) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (roomNumber.isNotBlank()) {
                        onSave(
                            (initial ?: Room()).copy(
                                roomNumber = roomNumber.trim(),
                                floor = floor.trim(),
                                type = type.name,
                                pricePerNight = price.toDoubleOrNull() ?: 5000.0,
                                capacity = capacity.toLongOrNull()?.coerceIn(1L, 20L) ?: 2L,
                                amenities = amenities
                            )
                        )
                    }
                }
            ) {
                Text(strings["save_btn"])
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings["cancel_btn"]) }
        }
    )
}

@Composable
private fun NewBookingDialog(
    rooms: List<Room>,
    preselectedRoom: Room?,
    onDismiss: () -> Unit,
    onConfirm: (Booking) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedRoom by remember { mutableStateOf(preselectedRoom ?: rooms.firstOrNull()) }
    var guestName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var cnic by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var numGuests by remember { mutableStateOf("2") }
    var nights by remember { mutableStateOf("1") }
    var advance by remember { mutableStateOf("0") }
    var payMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var checkInNow by remember { mutableStateOf(true) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings["action_new_booking"]) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(rooms) { rm ->
                        FilterChip(
                            selected = selectedRoom?.id == rm.id,
                            onClick = { selectedRoom = rm },
                            label = { Text("${rm.roomNumber} (${rm.pricePerNight.toLong()})") }
                        )
                    }
                }
                OutlinedTextField(
                    value = guestName,
                    onValueChange = { guestName = it },
                    label = { Text(strings["guest_name"]) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(strings["guest_phone"]) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cnic,
                        onValueChange = { cnic = it },
                        label = { Text(strings["guest_cnic"]) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(strings["guest_address"]) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nights,
                        onValueChange = { nights = it },
                        label = { Text(strings["nights_label"]) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = numGuests,
                        onValueChange = { numGuests = it },
                        label = { Text(strings["num_guests"]) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = advance,
                    onValueChange = { advance = it },
                    label = { Text(strings["advance_paid"]) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(PaymentMethod.CASH, PaymentMethod.JAZZCASH, PaymentMethod.EASYPAISA, PaymentMethod.BANK, PaymentMethod.CARD)) { pm ->
                        FilterChip(
                            selected = payMethod == pm,
                            onClick = { payMethod = pm },
                            label = { Text(paymentMethodLabel(pm, strings)) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = checkInNow,
                        onClick = { checkInNow = true },
                        label = { Text(strings["check_in_now"]) }
                    )
                    FilterChip(
                        selected = !checkInNow,
                        onClick = { checkInNow = false },
                        label = { Text(strings["booking_status_reserved"]) }
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings["notes_label"]) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val rm = selectedRoom ?: return@Button
                    if (guestName.isBlank()) return@Button
                    val n = (nights.toLongOrNull() ?: 1L).coerceIn(1L, 365L)
                    val now = System.currentTimeMillis()
                    onConfirm(
                        Booking(
                            roomId = rm.id,
                            roomNumber = rm.roomNumber,
                            guestName = guestName.trim(),
                            guestPhone = phone.trim(),
                            guestCnic = cnic.trim(),
                            guestAddress = address.trim(),
                            numGuests = (numGuests.toLongOrNull() ?: 1L).coerceIn(1L, 20L),
                            checkInMillis = now,
                            checkOutMillis = now + n * 86_400_000L,
                            nights = n,
                            nightlyRate = rm.pricePerNight,
                            advancePaid = advance.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            paymentMethod = payMethod.name,
                            status = if (checkInNow) BookingStatus.CHECKED_IN.name else BookingStatus.RESERVED.name,
                            notes = notes.trim()
                        )
                    )
                }
            ) {
                Text(strings["create_booking"])
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings["cancel_btn"]) }
        }
    )
}

@Composable
private fun CombinedBillDialog(
    booking: Booking,
    property: Property,
    isUrdu: Boolean,
    onDismiss: () -> Unit,
    onSaveBilling: (Double, Double, Double, PaymentMethod, String) -> Unit,
    onPrintA4: () -> Unit,
    onPrintThermal: (Int) -> Unit
) {
    val strings = LocalAppStrings.current
    val useUrduDigits = LocalUseUrduDigits.current
    var extraStr by remember { mutableStateOf(booking.extraCharges.toLong().toString()) }
    var discountStr by remember { mutableStateOf(booking.discountAmount.toLong().toString()) }
    var payNowStr by remember { mutableStateOf("0") }
    var payMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var payRef by remember { mutableStateOf(booking.paymentRef) }

    val extra = extraStr.toDoubleOrNull() ?: 0.0
    val discount = discountStr.toDoubleOrNull() ?: 0.0
    val payNow = payNowStr.toDoubleOrNull() ?: 0.0

    val bill = BillingCalculator.calculateBookingBill(
        nights = booking.nights.toInt(),
        nightlyRate = booking.nightlyRate,
        weekendMultiplier = property.weekendMultiplier,
        extraCharges = extra,
        restaurantTotal = booking.restaurantTotal,
        discountAmount = discount,
        taxRatePercent = property.taxRatePercent,
        serviceChargePercent = property.serviceChargePercent,
        advancePaid = booking.advancePaid,
        paidAmount = booking.paidAmount + payNow
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings["combined_bill_title"]} • ${strings["room_number"]} ${booking.roomNumber}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(booking.guestName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                BillLine(strings["room_charges"], Formatters.formatPkr(bill.roomSubtotal, useUrduDigits, isUrdu))
                BillLine(strings["restaurant_charges"], Formatters.formatPkr(bill.restaurantTotal, useUrduDigits, isUrdu))
                BillLine("${strings["service_charge_amt"]} (${property.serviceChargePercent}%)", Formatters.formatPkr(bill.serviceChargeAmount, useUrduDigits, isUrdu))
                BillLine("${strings["tax_amt"]} (${property.taxRatePercent}%)", Formatters.formatPkr(bill.taxAmount, useUrduDigits, isUrdu))
                BillLine(strings["advance_deducted"], "-${Formatters.formatPkr(bill.totalPaid, useUrduDigits, isUrdu)}")
                BillLine(strings["balance_due"], Formatters.formatPkr(bill.balanceDue, useUrduDigits, isUrdu), bold = true)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = extraStr,
                        onValueChange = { extraStr = it },
                        label = { Text(strings["extra_charges"]) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = discountStr,
                        onValueChange = { discountStr = it },
                        label = { Text(strings["discount_label"]) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = payNowStr,
                    onValueChange = { payNowStr = it },
                    label = { Text(strings["payment_amount"]) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(PaymentMethod.CASH, PaymentMethod.JAZZCASH, PaymentMethod.EASYPAISA, PaymentMethod.BANK, PaymentMethod.CARD)) { pm ->
                        FilterChip(
                            selected = payMethod == pm,
                            onClick = { payMethod = pm },
                            label = { Text(paymentMethodLabel(pm, strings)) }
                        )
                    }
                }

                OutlinedTextField(
                    value = payRef,
                    onValueChange = { payRef = it },
                    label = { Text(strings["payment_ref"]) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onPrintA4, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings["print_a4_pdf"], style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(onClick = { onPrintThermal(80) }, modifier = Modifier.weight(1f)) {
                        Text(strings["print_thermal_80"], style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(onClick = { onPrintThermal(58) }, modifier = Modifier.weight(1f)) {
                        Text(strings["print_thermal_58"], style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSaveBilling(extra, discount, payNow, payMethod, payRef)
            }) {
                Text(strings["record_payment"])
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings["close_btn"]) }
        }
    )
}

@Composable
private fun BillLine(label: String, value: String, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall)
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = if (bold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun EmptyStateBox(icon: androidx.compose.ui.graphics.vector.ImageVector, message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

fun roomStatusColors(status: RoomStatus): Pair<Color, Color> = when (status) {
    RoomStatus.AVAILABLE -> StatusAvailable to StatusAvailableBg
    RoomStatus.OCCUPIED -> StatusOccupied to StatusOccupiedBg
    RoomStatus.RESERVED -> StatusReserved to StatusReservedBg
    RoomStatus.CLEANING -> StatusCleaning to StatusCleaningBg
    RoomStatus.MAINTENANCE -> StatusMaintenance to StatusMaintenanceBg
}

fun roomStatusLabel(status: RoomStatus, strings: com.example.i18n.AppStrings): String = when (status) {
    RoomStatus.AVAILABLE -> strings["status_available"]
    RoomStatus.OCCUPIED -> strings["status_occupied"]
    RoomStatus.RESERVED -> strings["status_reserved"]
    RoomStatus.CLEANING -> strings["status_cleaning"]
    RoomStatus.MAINTENANCE -> strings["status_maintenance"]
}

fun roomTypeLabel(type: RoomType, strings: com.example.i18n.AppStrings): String = when (type) {
    RoomType.SINGLE -> strings["type_single"]
    RoomType.DOUBLE -> strings["type_double"]
    RoomType.FAMILY -> strings["type_family"]
    RoomType.SUITE -> strings["type_suite"]
}

fun bookingStatusLabel(status: BookingStatus, strings: com.example.i18n.AppStrings): String = when (status) {
    BookingStatus.RESERVED -> strings["booking_status_reserved"]
    BookingStatus.CHECKED_IN -> strings["booking_status_checked_in"]
    BookingStatus.CHECKED_OUT -> strings["booking_status_checked_out"]
    BookingStatus.CANCELLED -> strings["booking_status_cancelled"]
}

fun paymentMethodLabel(method: PaymentMethod, strings: com.example.i18n.AppStrings): String = when (method) {
    PaymentMethod.NONE -> "-"
    PaymentMethod.CASH -> strings["pay_cash"]
    PaymentMethod.CARD -> strings["pay_card"]
    PaymentMethod.BANK -> strings["pay_bank"]
    PaymentMethod.JAZZCASH -> strings["pay_jazzcash"]
    PaymentMethod.EASYPAISA -> strings["pay_easypaisa"]
}
