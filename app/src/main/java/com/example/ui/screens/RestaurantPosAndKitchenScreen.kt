package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.MenuItem
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.Property
import com.example.data.model.RestaurantOrder
import com.example.data.model.StaffRole
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.LocalUseUrduDigits
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusAvailableBg
import com.example.ui.theme.StatusCleaning
import com.example.ui.theme.StatusCleaningBg
import com.example.ui.theme.StatusOccupied
import com.example.ui.theme.StatusOccupiedBg
import com.example.ui.theme.StatusReserved
import com.example.ui.theme.StatusReservedBg
import com.example.util.BillingCalculator
import com.example.util.Formatters
import com.example.util.PrintDocumentType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantPosAndKitchenScreen(
    property: Property,
    menuItems: List<MenuItem>,
    orders: List<RestaurantOrder>,
    bookings: List<Booking>,
    cartItems: List<OrderLineItem>,
    activeRole: StaffRole,
    language: AppLanguage,
    onAddToCart: (MenuItem, Boolean) -> Unit,
    onDecrementCart: (OrderLineItem) -> Unit,
    onClearCart: () -> Unit,
    onSubmitOrder: (OrderType, String, Booking?, Double, String, (RestaurantOrder) -> Unit) -> Unit,
    onUpdateOrderStatus: (RestaurantOrder, OrderStatus) -> Unit,
    onSettleOrder: (RestaurantOrder, PaymentMethod, String) -> Unit,
    onSaveMenuItem: (MenuItem) -> Unit,
    onToggleMenuAvailability: (MenuItem) -> Unit,
    onOpenPrintPreview: (PrintDocumentType) -> Unit
) {
    val strings = LocalAppStrings.current
    val useUrduDigits = LocalUseUrduDigits.current
    val isUrdu = language == AppLanguage.URDU

    val initialTab = if (activeRole == StaffRole.KITCHEN) 1 else 0
    var selectedTab by remember(activeRole) { mutableIntStateOf(initialTab) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var orderType by remember { mutableStateOf(OrderType.DINE_IN) }
    var tableNo by remember { mutableStateOf("1") }
    var selectedRoomBooking by remember { mutableStateOf<Booking?>(null) }
    var discountStr by remember { mutableStateOf("0") }
    var orderNotes by remember { mutableStateOf("") }
    var showAddMenuDialog by remember { mutableStateOf(false) }
    var settleTarget by remember { mutableStateOf<RestaurantOrder?>(null) }
    var splitTarget by remember { mutableStateOf<RestaurantOrder?>(null) }

    val checkedInBookings = bookings.filter { it.status == BookingStatus.CHECKED_IN.name }
    val categories = remember(menuItems) { menuItems.map { it.category }.distinct() }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(strings["tab_pos"]) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(strings["tab_kitchen"]) })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(strings["tab_menu"]) })
        }

        when (selectedTab) {
            0 -> {
                // POS Screen
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .clip(RoundedCornerShape(18.dp))
                        ) {
                            Image(
                                painter = painterResource(R.drawable.img_restaurant_banner_1796220555060),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)))
                            )
                            Text(
                                text = strings["tab_pos"],
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(14.dp)
                            )
                        }
                    }

                    // Order Type Chips
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(OrderType.entries) { ot ->
                                FilterChip(
                                    selected = orderType == ot,
                                    onClick = { orderType = ot },
                                    label = { Text(orderTypeLabel(ot, strings)) }
                                )
                            }
                        }
                    }

                    if (orderType == OrderType.DINE_IN) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(strings["table_number"], style = MaterialTheme.typography.labelLarge)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items((1..10).map { it.toString() }) { t ->
                                        FilterChip(
                                            selected = tableNo == t,
                                            onClick = { tableNo = t },
                                            label = { Text(Formatters.toDigits(t, useUrduDigits)) }
                                        )
                                    }
                                }
                            }
                        }
                    } else if (orderType == OrderType.ROOM_SERVICE) {
                        item {
                            if (checkedInBookings.isEmpty()) {
                                Text(strings["empty_bookings"], style = MaterialTheme.typography.bodySmall)
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(checkedInBookings) { bk ->
                                        FilterChip(
                                            selected = selectedRoomBooking?.id == bk.id,
                                            onClick = { selectedRoomBooking = bk },
                                            label = { Text("${strings["room_number"]} ${bk.roomNumber} • ${bk.guestName}") }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Category filter
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedCategory == null,
                                    onClick = { selectedCategory = null },
                                    label = { Text(strings["all_label"]) }
                                )
                            }
                            items(categories) { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                    }

                    // Active Cart Summary Card
                    if (cartItems.isNotEmpty()) {
                        item {
                            val subtotal = cartItems.sumOf { it.qty * it.unitPrice }
                            val discount = discountStr.toDoubleOrNull() ?: 0.0
                            val (_, tax, total) = BillingCalculator.calculateOrderTotals(subtotal, discount, property.taxRatePercent)

                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                shape = RoundedCornerShape(18.dp)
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
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.ShoppingCart, contentDescription = null)
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = Formatters.formatPkr(total, useUrduDigits, isUrdu),
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        IconButton(onClick = onClearCart) {
                                            Icon(Icons.Default.Delete, contentDescription = strings["cancel_btn"])
                                        }
                                    }

                                    cartItems.forEach { line ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val title = if (isUrdu && line.nameUr.isNotBlank()) line.nameUr else line.nameEn
                                            Text(
                                                text = "$title (${line.portion})",
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(onClick = { onDecrementCart(line) }, modifier = Modifier.size(36.dp)) {
                                                    Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                                                }
                                                Text(
                                                    text = Formatters.formatNumber(line.qty, useUrduDigits),
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                IconButton(
                                                    onClick = {
                                                        menuItems.firstOrNull { it.id == line.menuItemId }?.let {
                                                            onAddToCart(it, line.portion == "HALF")
                                                        }
                                                    },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = discountStr,
                                            onValueChange = { discountStr = it },
                                            label = { Text(strings["discount_label"]) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = orderNotes,
                                            onValueChange = { orderNotes = it },
                                            label = { Text(strings["notes_label"]) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Text(
                                        text = "${strings["tax_amt"]} (${property.taxRatePercent}%): ${Formatters.formatPkr(tax, useUrduDigits, isUrdu)}",
                                        style = MaterialTheme.typography.labelMedium
                                    )

                                    Button(
                                        onClick = {
                                            onSubmitOrder(orderType, tableNo, selectedRoomBooking, discount, orderNotes) { created ->
                                                orderNotes = ""
                                                discountStr = "0"
                                                onOpenPrintPreview(PrintDocumentType.KitchenOrderTicket(created))
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("place_kot_button")
                                    ) {
                                        Text(strings["place_order_kot"])
                                    }
                                }
                            }
                        }
                    }

                    // Menu Grid Items
                    val visibleMenu = menuItems.filter {
                        it.available && (selectedCategory == null || it.category == selectedCategory)
                    }
                    items(visibleMenu, key = { it.id }) { item ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isUrdu && item.nameUr.isNotBlank()) item.nameUr else item.nameEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (item.nameUr.isNotBlank()) {
                                        Text(
                                            text = if (isUrdu) item.nameEn else item.nameUr,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = Formatters.formatPkr(item.price, useUrduDigits, isUrdu),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (item.halfPrice > 0) {
                                        OutlinedButton(onClick = { onAddToCart(item, true) }) {
                                            Text("${strings["half_plate"]} (${item.halfPrice.toLong()})")
                                        }
                                    }
                                    Button(onClick = { onAddToCart(item, false) }) {
                                        Text(if (item.halfPrice > 0) strings["full_plate"] else strings["add_to_order"])
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Kitchen Display Screen (KDS)
                val activeOrders = orders.filter { it.status != OrderStatus.CANCELLED.name }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                if (activeOrders.isEmpty()) {
                    EmptyStateBox(Icons.Default.RestaurantMenu, strings["empty_orders"])
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(activeOrders, key = { it.id }) { order ->
                            val st = OrderStatus.safeValueOf(order.status)
                            val (fg, bg) = orderStatusColors(st)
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
                                        Column {
                                            Text(
                                                text = "${order.orderNumber} • ${orderTypeLabel(OrderType.safeValueOf(order.orderType), strings)}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            val loc = when {
                                                order.tableNumber.isNotBlank() -> "${strings["table_number"]} ${order.tableNumber}"
                                                order.roomNumber.isNotBlank() -> "${strings["room_number"]} ${order.roomNumber}"
                                                else -> order.guestName
                                            }
                                            Text(loc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Surface(color = bg, shape = RoundedCornerShape(50)) {
                                            Text(
                                                text = orderStatusLabel(st, strings),
                                                color = fg,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Text(order.itemsSummary, style = MaterialTheme.typography.bodyMedium)
                                    if (order.notes.isNotBlank()) {
                                        Text("${strings["notes_label"]}: ${order.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = Formatters.formatPkr(order.total, useUrduDigits, isUrdu),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = if (order.paid) "${strings["order_billed"]} (${order.paymentMethod})" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusAvailable
                                        )
                                    }

                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        when (st) {
                                            OrderStatus.NEW -> item {
                                                Button(onClick = { onUpdateOrderStatus(order, OrderStatus.PREPARING) }) {
                                                    Text(strings["mark_preparing"])
                                                }
                                            }
                                            OrderStatus.PREPARING -> item {
                                                Button(onClick = { onUpdateOrderStatus(order, OrderStatus.READY) }) {
                                                    Text(strings["mark_ready"])
                                                }
                                            }
                                            OrderStatus.READY -> item {
                                                Button(onClick = { onUpdateOrderStatus(order, OrderStatus.SERVED) }) {
                                                    Text(strings["mark_served"])
                                                }
                                            }
                                            else -> {}
                                        }
                                        if (!order.paid && order.orderType != OrderType.ROOM_SERVICE.name) {
                                            item {
                                                OutlinedButton(onClick = { settleTarget = order }) {
                                                    Text(strings["settle_pay"])
                                                }
                                            }
                                        }
                                        item {
                                            OutlinedButton(onClick = { splitTarget = order }) {
                                                Icon(Icons.Default.CallSplit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(strings["split_bill"])
                                            }
                                        }
                                        item {
                                            OutlinedButton(onClick = { onOpenPrintPreview(PrintDocumentType.KitchenOrderTicket(order)) }) {
                                                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(strings["kot_print"])
                                            }
                                        }
                                        item {
                                            OutlinedButton(onClick = { onOpenPrintPreview(PrintDocumentType.OrderThermalReceipt(order)) }) {
                                                Text(strings["print_thermal_80"])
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
                // Menu Management + Print Menu
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { showAddMenuDialog = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings["add_menu_item"])
                            }
                            OutlinedButton(
                                onClick = { onOpenPrintPreview(PrintDocumentType.MenuPriceList(menuItems, property.invoiceLangMode)) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Print, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings["action_print_menu"])
                            }
                        }
                    }

                    items(menuItems, key = { it.id }) { item ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${item.nameEn} / ${item.nameUr}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${item.category} • ${Formatters.formatPkr(item.price, useUrduDigits, isUrdu)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = item.available,
                                    onCheckedChange = { onToggleMenuAvailability(item) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddMenuDialog) {
        AddMenuItemDialog(
            onDismiss = { showAddMenuDialog = false },
            onSave = {
                onSaveMenuItem(it)
                showAddMenuDialog = false
            }
        )
    }

    settleTarget?.let { order ->
        SettleOrderDialog(
            order = order,
            isUrdu = isUrdu,
            onDismiss = { settleTarget = null },
            onConfirm = { method, ref ->
                onSettleOrder(order, method, ref)
                settleTarget = null
            }
        )
    }

    splitTarget?.let { order ->
        var ways by remember { mutableIntStateOf(2) }
        AlertDialog(
            onDismissRequest = { splitTarget = null },
            title = { Text("${strings["split_bill"]} • ${order.orderNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 3, 4).forEach { w ->
                            FilterChip(selected = ways == w, onClick = { ways = w }, label = { Text("${w}x") })
                        }
                    }
                    val share = order.total / ways
                    Text(
                        text = "${Formatters.formatPkr(share, useUrduDigits, isUrdu)} / person",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { splitTarget = null }) { Text(strings["close_btn"]) }
            }
        )
    }
}

@Composable
private fun AddMenuItemDialog(
    onDismiss: () -> Unit,
    onSave: (MenuItem) -> Unit
) {
    val strings = LocalAppStrings.current
    var nameEn by remember { mutableStateOf("") }
    var nameUr by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Karahi & BBQ") }
    var price by remember { mutableStateOf("") }
    var halfPrice by remember { mutableStateOf("0") }
    var prepMins by remember { mutableStateOf("15") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings["add_menu_item"]) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text(strings["item_name_en"]) }, singleLine = true)
                OutlinedTextField(value = nameUr, onValueChange = { nameUr = it }, label = { Text(strings["item_name_ur"]) }, singleLine = true)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text(strings["category_label"]) }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = { Text(strings["full_price"]) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = halfPrice,
                        onValueChange = { halfPrice = it },
                        label = { Text(strings["half_price"]) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = prepMins,
                    onValueChange = { prepMins = it },
                    label = { Text(strings["prep_mins"]) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                if (nameEn.isNotBlank()) {
                    onSave(
                        MenuItem(
                            nameEn = nameEn.trim(),
                            nameUr = nameUr.trim(),
                            category = category.trim().ifBlank { "Main" },
                            price = price.toDoubleOrNull() ?: 0.0,
                            halfPrice = halfPrice.toDoubleOrNull() ?: 0.0,
                            prepMinutes = prepMins.toLongOrNull() ?: 15L
                        )
                    )
                }
            }) { Text(strings["save_btn"]) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings["cancel_btn"]) } }
    )
}

@Composable
private fun SettleOrderDialog(
    order: RestaurantOrder,
    isUrdu: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (PaymentMethod, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val useUrduDigits = LocalUseUrduDigits.current
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var ref by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings["settle_pay"]} • ${order.orderNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = Formatters.formatPkr(order.total, useUrduDigits, isUrdu),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(PaymentMethod.CASH, PaymentMethod.JAZZCASH, PaymentMethod.EASYPAISA, PaymentMethod.BANK, PaymentMethod.CARD)) { pm ->
                        FilterChip(
                            selected = method == pm,
                            onClick = { method = pm },
                            label = { Text(paymentMethodLabel(pm, strings)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = ref,
                    onValueChange = { ref = it },
                    label = { Text(strings["payment_ref"]) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(method, ref) }) { Text(strings["record_payment"]) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings["cancel_btn"]) } }
    )
}

fun orderTypeLabel(type: OrderType, strings: com.example.i18n.AppStrings): String = when (type) {
    OrderType.DINE_IN -> strings["order_dine_in"]
    OrderType.TAKEAWAY -> strings["order_takeaway"]
    OrderType.DELIVERY -> strings["order_delivery"]
    OrderType.ROOM_SERVICE -> strings["order_room_service"]
}

fun orderStatusLabel(status: OrderStatus, strings: com.example.i18n.AppStrings): String = when (status) {
    OrderStatus.NEW -> strings["order_new"]
    OrderStatus.PREPARING -> strings["order_preparing"]
    OrderStatus.READY -> strings["order_ready"]
    OrderStatus.SERVED -> strings["order_served"]
    OrderStatus.BILLED -> strings["order_billed"]
    OrderStatus.CANCELLED -> strings["order_cancelled"]
}

fun orderStatusColors(status: OrderStatus): Pair<Color, Color> = when (status) {
    OrderStatus.NEW -> StatusReserved to StatusReservedBg
    OrderStatus.PREPARING -> StatusOccupied to StatusOccupiedBg
    OrderStatus.READY -> StatusAvailable to StatusAvailableBg
    OrderStatus.SERVED -> StatusCleaning to StatusCleaningBg
    OrderStatus.BILLED -> StatusAvailable to StatusAvailableBg
    OrderStatus.CANCELLED -> Color.Gray to Color.LightGray
}
