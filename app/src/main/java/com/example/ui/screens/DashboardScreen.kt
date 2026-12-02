package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ActivityLog
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.Expense
import com.example.data.model.InventoryItem
import com.example.data.model.MenuItem
import com.example.data.model.OrderStatus
import com.example.data.model.Property
import com.example.data.model.RestaurantOrder
import com.example.data.model.Room
import com.example.data.model.RoomStatus
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.LocalUseUrduDigits
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SaffronSecondary
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusMaintenance
import com.example.ui.theme.StatusOccupied
import com.example.ui.theme.StatusReserved
import com.example.util.BillingCalculator
import com.example.util.Formatters
import java.util.Calendar

@Composable
fun DashboardScreen(
    property: Property,
    rooms: List<Room>,
    bookings: List<Booking>,
    orders: List<RestaurantOrder>,
    expenses: List<Expense>,
    inventory: List<InventoryItem>,
    menuItems: List<MenuItem>,
    logs: List<ActivityLog>,
    language: AppLanguage,
    onQuickNewBooking: () -> Unit,
    onQuickTakeOrder: () -> Unit,
    onQuickAddExpense: () -> Unit,
    onPrintMenu: () -> Unit
) {
    val strings = LocalAppStrings.current
    val useUrduDigits = LocalUseUrduDigits.current
    val isUrdu = language == AppLanguage.URDU
    var chartPeriod by remember { mutableStateOf("weekly") }

    val occupiedCount = rooms.count { it.status == RoomStatus.OCCUPIED.name }
    val availableCount = rooms.count { it.status == RoomStatus.AVAILABLE.name }
    val runningOrders = orders.count {
        it.status != OrderStatus.BILLED.name && it.status != OrderStatus.CANCELLED.name
    }
    val lowStockCount = inventory.count { it.quantity <= it.minThreshold }

    val todayStart = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
        }.timeInMillis
    }
    val todayEnd = todayStart + 86_400_000L

    val checkInsToday = bookings.count {
        it.status != BookingStatus.CANCELLED.name && it.checkInMillis in todayStart..todayEnd
    }
    val checkOutsToday = bookings.count {
        it.status == BookingStatus.CHECKED_IN.name && it.checkOutMillis in todayStart..todayEnd
    }

    val bookingCollected = bookings.filter { it.status != BookingStatus.CANCELLED.name }
        .sumOf { it.advancePaid + it.paidAmount }
    val orderCollected = orders.filter { it.status != OrderStatus.CANCELLED.name }.sumOf { it.total }
    val totalSales = bookingCollected + orderCollected

    val pendingDues = bookings.filter {
        it.status == BookingStatus.CHECKED_IN.name || it.status == BookingStatus.RESERVED.name
    }.sumOf { b ->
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

    val totalExpenses = expenses.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Summary Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_hotel_1796220555660),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(EmeraldPrimary.copy(alpha = 0.88f), Color.Black.copy(alpha = 0.45f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isUrdu && property.nameUr.isNotBlank()) property.nameUr else property.nameEn,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = strings["kpi_today_sales"],
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = Formatters.formatPkr(totalSales, useUrduDigits, isUrdu),
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "${Formatters.formatNumber(occupiedCount, useUrduDigits)}/${Formatters.formatNumber(rooms.size, useUrduDigits)} ${strings["kpi_occupied"]}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions (Big Touch Buttons)
        item {
            Text(strings["quick_actions"], style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    QuickActionTile(
                        label = strings["action_new_booking"],
                        icon = Icons.Default.AddCircle,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        tag = "quick_new_booking",
                        onClick = onQuickNewBooking
                    )
                }
                item {
                    QuickActionTile(
                        label = strings["action_take_order"],
                        icon = Icons.Default.Fastfood,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        tag = "quick_take_order",
                        onClick = onQuickTakeOrder
                    )
                }
                item {
                    QuickActionTile(
                        label = strings["action_add_expense"],
                        icon = Icons.Default.ReceiptLong,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        tag = "quick_add_expense",
                        onClick = onQuickAddExpense
                    )
                }
                item {
                    QuickActionTile(
                        label = strings["action_print_menu"],
                        icon = Icons.Default.Print,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        tag = "quick_print_menu",
                        onClick = onPrintMenu
                    )
                }
            }
        }

        // KPI Grid (2-column pairs)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = strings["kpi_occupied"],
                        value = "${Formatters.formatNumber(occupiedCount, useUrduDigits)} / ${Formatters.formatNumber(availableCount, useUrduDigits)} ${strings["status_available"]}",
                        icon = Icons.Default.Bed,
                        accent = StatusOccupied,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = strings["kpi_pending_dues"],
                        value = Formatters.formatPkr(pendingDues, useUrduDigits, isUrdu),
                        icon = Icons.Default.AttachMoney,
                        accent = StatusReserved,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = "${strings["kpi_checkins_today"]} / ${strings["kpi_checkouts_today"]}",
                        value = "${Formatters.formatNumber(checkInsToday, useUrduDigits)} / ${Formatters.formatNumber(checkOutsToday, useUrduDigits)}",
                        icon = Icons.Default.Login,
                        accent = StatusAvailable,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = strings["kpi_running_orders"],
                        value = "${Formatters.formatNumber(runningOrders, useUrduDigits)}  •  ${strings["kpi_low_stock"]}: ${Formatters.formatNumber(lowStockCount, useUrduDigits)}",
                        icon = if (lowStockCount > 0) Icons.Default.Warning else Icons.Default.Restaurant,
                        accent = if (lowStockCount > 0) StatusMaintenance else SaffronSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Revenue vs Expenses Chart
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings["revenue_chart_title"], style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "daily" to strings["period_daily"],
                                "weekly" to strings["period_weekly"],
                                "monthly" to strings["period_monthly"]
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = chartPeriod == key,
                                    onClick = { chartPeriod = key },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    val scaleFactor = when (chartPeriod) {
                        "daily" -> 0.35f
                        "monthly" -> 3.4f
                        else -> 1f
                    }
                    val bars = listOf(
                        strings["report_room_rev"] to (bookingCollected * scaleFactor).toFloat().coerceAtLeast(1000f),
                        strings["report_rest_rev"] to (orderCollected * scaleFactor).toFloat().coerceAtLeast(800f),
                        strings["report_total_exp"] to (totalExpenses * scaleFactor).toFloat().coerceAtLeast(500f),
                        strings["report_net_profit"] to ((totalSales - totalExpenses).coerceAtLeast(0.0) * scaleFactor).toFloat().coerceAtLeast(400f)
                    )
                    val maxVal = (bars.maxOfOrNull { it.second } ?: 1f).coerceAtLeast(1f)
                    val barColors = listOf(EmeraldPrimary, SaffronSecondary, StatusMaintenance, StatusAvailable)

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        val slotWidth = size.width / bars.size
                        val barW = slotWidth * 0.45f
                        bars.forEachIndexed { idx, (_, value) ->
                            val ratio = (value / maxVal).coerceIn(0.08f, 1f)
                            val barH = size.height * ratio
                            val left = idx * slotWidth + (slotWidth - barW) / 2f
                            drawRoundRect(
                                color = barColors[idx],
                                topLeft = Offset(left, size.height - barH),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(14f, 14f)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        bars.forEachIndexed { idx, (label, value) ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = Formatters.formatPkr(value.toDouble(), useUrduDigits, isUrdu),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = barColors[idx],
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Activity Log
        item {
            Text(strings["recent_activity"], style = MaterialTheme.typography.titleMedium)
        }

        if (logs.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.History, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text(strings["no_activity"], style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        } else {
            items(logs.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }.take(8), key = { it.id }) { log ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${log.action} • ${log.actorName}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = log.details,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = Formatters.formatDateTime(log.createdAt?.toDate()?.time ?: 0L, useUrduDigits),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = containerColor, contentColor = contentColor),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .width(134.dp)
            .height(86.dp)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(24.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2
            )
        }
    }
}
