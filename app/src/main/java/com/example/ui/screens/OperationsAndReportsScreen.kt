package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.Expense
import com.example.data.model.InventoryItem
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.Property
import com.example.data.model.RestaurantOrder
import com.example.data.model.Room
import com.example.data.model.RoomStatus
import com.example.data.model.StaffMember
import com.example.data.model.StaffRole
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.LocalUseUrduDigits
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusMaintenance
import com.example.ui.theme.StatusMaintenanceBg
import com.example.util.BillingCalculator
import com.example.util.Formatters
import com.example.util.PrintAndShareHelper
import com.example.util.PrintDocumentType

@Composable
fun OperationsAndReportsScreen(
    property: Property,
    rooms: List<Room>,
    bookings: List<Booking>,
    orders: List<RestaurantOrder>,
    inventory: List<InventoryItem>,
    expenses: List<Expense>,
    staff: List<StaffMember>,
    language: AppLanguage,
    onSaveInventory: (InventoryItem) -> Unit,
    onSaveExpense: (Expense) -> Unit,
    onSaveStaff: (StaffMember) -> Unit,
    onToggleAttendance: (StaffMember) -> Unit,
    onOpenPrintPreview: (PrintDocumentType) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val useUrduDigits = LocalUseUrduDigits.current
    val isUrdu = language == AppLanguage.URDU

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddInventory by remember { mutableStateOf(false) }
    var showAddExpense by remember { mutableStateOf(false) }
    var showAddStaff by remember { mutableStateOf(false) }
    var reportPeriod by remember { mutableStateOf("all") }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(strings["tab_inventory"]) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(strings["tab_expenses"]) })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(strings["tab_staff"]) })
            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text(strings["tab_reports"]) })
        }

        when (selectedTab) {
            0 -> {
                // Inventory
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Button(onClick = { showAddInventory = true }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(strings["add_stock_item"])
                        }
                    }
                    if (inventory.isEmpty()) {
                        item { EmptyStateBox(Icons.Default.Inventory2, strings["empty_inventory"]) }
                    } else {
                        items(inventory, key = { it.id }) { item ->
                            val isLow = item.quantity <= item.minThreshold
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = if (isUrdu && item.nameUr.isNotBlank()) item.nameUr else item.nameEn,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (isLow) {
                                                Surface(color = StatusMaintenanceBg, shape = RoundedCornerShape(50)) {
                                                    Text(
                                                        text = strings["low_stock_badge"],
                                                        color = StatusMaintenance,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "${item.category} • ${item.supplierName} • ${Formatters.formatPkr(item.unitCost, useUrduDigits, isUrdu)}/${item.unit}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = {
                                            onSaveInventory(item.copy(quantity = (item.quantity - 1.0).coerceAtLeast(0.0)))
                                        }) {
                                            Icon(Icons.Default.Remove, contentDescription = null)
                                        }
                                        Text(
                                            text = "${Formatters.formatNumber(item.quantity, useUrduDigits)} ${item.unit}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        IconButton(onClick = {
                                            onSaveInventory(item.copy(quantity = item.quantity + 1.0))
                                        }) {
                                            Icon(Icons.Default.Add, contentDescription = null)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Expenses
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Button(onClick = { showAddExpense = true }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(strings["add_expense"])
                        }
                    }
                    if (expenses.isEmpty()) {
                        item { EmptyStateBox(Icons.Default.ReceiptLong, strings["empty_expenses"]) }
                    } else {
                        items(expenses.sortedByDescending { it.expenseDateMillis }, key = { it.id }) { exp ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(exp.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${exp.category} • ${exp.paymentMethod} • ${Formatters.formatDate(exp.expenseDateMillis, useUrduDigits)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = Formatters.formatPkr(exp.amount, useUrduDigits, isUrdu),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = StatusMaintenance,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Staff & Attendance & Payroll
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Button(onClick = { showAddStaff = true }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(strings["add_staff"])
                        }
                    }
                    if (staff.isEmpty()) {
                        item { EmptyStateBox(Icons.Default.People, strings["empty_staff"]) }
                    } else {
                        items(staff, key = { it.id }) { member ->
                            val netPay = (member.monthlySalary - member.advanceTaken).coerceAtLeast(0.0)
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(member.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${roleLabel(StaffRole.safeValueOf(member.role), strings)} • ${member.phone}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (member.monthlySalary > 0) {
                                            Text(
                                                "${strings["net_payable"]}: ${Formatters.formatPkr(netPay, useUrduDigits, isUrdu)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = if (member.presentToday) strings["present_today"] else strings["absent_today"],
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (member.presentToday) StatusAvailable else StatusMaintenance
                                        )
                                        Switch(
                                            checked = member.presentToday,
                                            onCheckedChange = { onToggleAttendance(member) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                // Reports & P&L
                val cutoff = when (reportPeriod) {
                    "daily" -> System.currentTimeMillis() - 86_400_000L
                    "weekly" -> System.currentTimeMillis() - 7 * 86_400_000L
                    "monthly" -> System.currentTimeMillis() - 30 * 86_400_000L
                    else -> 0L
                }
                val filteredBookings = bookings.filter {
                    it.status != BookingStatus.CANCELLED.name && (cutoff == 0L || it.checkInMillis >= cutoff)
                }
                val filteredOrders = orders.filter {
                    it.status != OrderStatus.CANCELLED.name && (cutoff == 0L || (it.createdAt?.toDate()?.time ?: System.currentTimeMillis()) >= cutoff)
                }
                val filteredExpenses = expenses.filter { cutoff == 0L || it.expenseDateMillis >= cutoff }

                val roomRevenue = filteredBookings.sumOf { it.advancePaid + it.paidAmount }
                val restRevenue = filteredOrders.sumOf { it.total }
                val totalExp = filteredExpenses.sumOf { it.amount }
                val netProfit = (roomRevenue + restRevenue) - totalExp
                val occupancyPct = if (rooms.isEmpty()) 0 else (rooms.count { it.status == RoomStatus.OCCUPIED.name } * 100 / rooms.size)
                val outstanding = filteredBookings.sumOf { b ->
                    BillingCalculator.calculateBookingBill(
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
                    ).balanceDue
                }

                val topItems = remember(filteredOrders) {
                    val counts = HashMap<String, Int>()
                    filteredOrders.forEach { o ->
                        o.items.mapNotNull { OrderLineItem.decode(it) }.forEach { line ->
                            counts[line.nameEn] = (counts[line.nameEn] ?: 0) + line.qty
                        }
                    }
                    counts.entries.sortedByDescending { it.value }.take(5).map { it.key to it.value }
                }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(
                                listOf(
                                    "daily" to strings["period_daily"],
                                    "weekly" to strings["period_weekly"],
                                    "monthly" to strings["period_monthly"],
                                    "all" to strings["period_all"]
                                )
                            ) { (key, label) ->
                                FilterChip(
                                    selected = reportPeriod == key,
                                    onClick = { reportPeriod = key },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReportMetricRow(strings["report_room_rev"], Formatters.formatPkr(roomRevenue, useUrduDigits, isUrdu))
                                ReportMetricRow(strings["report_rest_rev"], Formatters.formatPkr(restRevenue, useUrduDigits, isUrdu))
                                ReportMetricRow(strings["report_total_exp"], Formatters.formatPkr(totalExp, useUrduDigits, isUrdu))
                                ReportMetricRow(
                                    strings["report_net_profit"],
                                    Formatters.formatPkr(netProfit, useUrduDigits, isUrdu),
                                    highlight = true
                                )
                                ReportMetricRow(strings["report_occupancy"], "${Formatters.formatNumber(occupancyPct, useUrduDigits)}%")
                                ReportMetricRow(strings["kpi_pending_dues"], Formatters.formatPkr(outstanding, useUrduDigits, isUrdu))
                            }
                        }
                    }

                    if (topItems.isNotEmpty()) {
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(strings["report_best_sellers"], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    topItems.forEachIndexed { idx, (name, qty) ->
                                        ReportMetricRow("${idx + 1}. $name", Formatters.formatNumber(qty, useUrduDigits))
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    onOpenPrintPreview(
                                        PrintDocumentType.FinancialReportA4(
                                            periodLabel = reportPeriod.uppercase(),
                                            roomRevenue = roomRevenue,
                                            restaurantRevenue = restRevenue,
                                            totalExpenses = totalExp,
                                            netProfit = netProfit,
                                            occupancyPercent = occupancyPct,
                                            outstandingBalance = outstanding,
                                            topItems = topItems
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Print, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings["export_report_pdf"])
                            }
                            OutlinedButton(
                                onClick = {
                                    PrintAndShareHelper.exportAllDataCsv(context, property, rooms, bookings, orders, expenses, inventory)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings["export_csv"])
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddInventory) {
        AddInventoryDialog(
            onDismiss = { showAddInventory = false },
            onSave = {
                onSaveInventory(it)
                showAddInventory = false
            }
        )
    }

    if (showAddExpense) {
        AddExpenseDialog(
            onDismiss = { showAddExpense = false },
            onSave = {
                onSaveExpense(it)
                showAddExpense = false
            }
        )
    }

    if (showAddStaff) {
        AddStaffDialog(
            onDismiss = { showAddStaff = false },
            onSave = {
                onSaveStaff(it)
                showAddStaff = false
            }
        )
    }
}

@Composable
private fun ReportMetricRow(label: String, value: String, highlight: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = value,
            style = if (highlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun AddInventoryDialog(onDismiss: () -> Unit, onSave: (InventoryItem) -> Unit) {
    val strings = LocalAppStrings.current
    var nameEn by remember { mutableStateOf("") }
    var nameUr by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("kg") }
    var qty by remember { mutableStateOf("10") }
    var minThresh by remember { mutableStateOf("5") }
    var unitCost by remember { mutableStateOf("0") }
    var supplier by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings["add_stock_item"]) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text(strings["item_name_en"]) }, singleLine = true)
                OutlinedTextField(value = nameUr, onValueChange = { nameUr = it }, label = { Text(strings["item_name_ur"]) }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text(strings["qty_label"]) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text(strings["unit_label"]) }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = minThresh, onValueChange = { minThresh = it }, label = { Text(strings["min_threshold"]) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = unitCost, onValueChange = { unitCost = it }, label = { Text(strings["unit_cost"]) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(value = supplier, onValueChange = { supplier = it }, label = { Text(strings["supplier_label"]) }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (nameEn.isNotBlank()) {
                    onSave(
                        InventoryItem(
                            nameEn = nameEn.trim(),
                            nameUr = nameUr.trim(),
                            unit = unit.trim().ifBlank { "kg" },
                            quantity = qty.toDoubleOrNull() ?: 0.0,
                            minThreshold = minThresh.toDoubleOrNull() ?: 5.0,
                            unitCost = unitCost.toDoubleOrNull() ?: 0.0,
                            supplierName = supplier.trim()
                        )
                    )
                }
            }) { Text(strings["save_btn"]) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings["cancel_btn"]) } }
    )
}

@Composable
private fun AddExpenseDialog(onDismiss: () -> Unit, onSave: (Expense) -> Unit) {
    val strings = LocalAppStrings.current
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Groceries") }
    var amount by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings["add_expense"]) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(strings["expense_title"]) }, singleLine = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Groceries", "Utilities", "Salaries", "Maintenance", "Supplies")) { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(strings["expense_amount"]) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(PaymentMethod.CASH, PaymentMethod.BANK, PaymentMethod.JAZZCASH, PaymentMethod.EASYPAISA)) { pm ->
                        FilterChip(selected = method == pm, onClick = { method = pm }, label = { Text(paymentMethodLabel(pm, strings)) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) {
                    onSave(Expense(title = title.trim(), category = category, amount = amount.toDoubleOrNull() ?: 0.0, paymentMethod = method.name))
                }
            }) { Text(strings["save_btn"]) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings["cancel_btn"]) } }
    )
}

@Composable
private fun AddStaffDialog(onDismiss: () -> Unit, onSave: (StaffMember) -> Unit) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(StaffRole.RECEPTIONIST) }
    var salary by remember { mutableStateOf("30000") }
    var pin by remember { mutableStateOf("0000") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings["add_staff"]) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings["staff_name"]) }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(strings["phone_label"]) }, singleLine = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(StaffRole.entries) { r ->
                        FilterChip(selected = role == r, onClick = { role = r }, label = { Text(roleLabel(r, strings)) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = salary, onValueChange = { salary = it }, label = { Text(strings["salary_label"]) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = pin, onValueChange = { pin = it.take(6) }, label = { Text("PIN") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), modifier = Modifier.weight(1f), singleLine = true)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank()) {
                    onSave(
                        StaffMember(
                            name = name.trim(),
                            phone = phone.trim(),
                            role = role.name,
                            pinCode = pin.ifBlank { "0000" },
                            monthlySalary = salary.toDoubleOrNull() ?: 0.0
                        )
                    )
                }
            }) { Text(strings["save_btn"]) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings["cancel_btn"]) } }
    )
}
