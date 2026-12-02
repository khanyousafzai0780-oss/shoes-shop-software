package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Booking
import com.example.data.model.Expense
import com.example.data.model.InventoryItem
import com.example.data.model.Property
import com.example.data.model.RestaurantOrder
import com.example.data.model.Room
import com.example.i18n.LocalAppStrings
import com.example.i18n.LocalUseUrduDigits
import com.example.util.PrintAndShareHelper

@Composable
fun SettingsScreen(
    property: Property,
    allProperties: List<Property>,
    rooms: List<Room>,
    bookings: List<Booking>,
    orders: List<RestaurantOrder>,
    expenses: List<Expense>,
    inventory: List<InventoryItem>,
    onSelectProperty: (Property) -> Unit,
    onSaveProperty: (Property) -> Unit,
    onCreateBranch: (Property) -> Unit,
    onToggleUrduDigits: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val useUrduDigits = LocalUseUrduDigits.current

    var nameEn by remember(property.id) { mutableStateOf(property.nameEn) }
    var nameUr by remember(property.id) { mutableStateOf(property.nameUr) }
    var city by remember(property.id) { mutableStateOf(property.city) }
    var address by remember(property.id) { mutableStateOf(property.address) }
    var phone by remember(property.id) { mutableStateOf(property.phone) }
    var ntn by remember(property.id) { mutableStateOf(property.ntnNumber) }
    var strn by remember(property.id) { mutableStateOf(property.strnNumber) }
    var taxRate by remember(property.id) { mutableStateOf(property.taxRatePercent.toString()) }
    var serviceCharge by remember(property.id) { mutableStateOf(property.serviceChargePercent.toString()) }
    var weekendMult by remember(property.id) { mutableStateOf(property.weekendMultiplier.toString()) }
    var header by remember(property.id) { mutableStateOf(property.invoiceHeader) }
    var footer by remember(property.id) { mutableStateOf(property.invoiceFooter) }
    var invLang by remember(property.id) { mutableStateOf(property.invoiceLangMode) }

    var showAddBranch by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Multi-property Branch Switcher
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings["settings_property"], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedButton(onClick = { showAddBranch = true }) {
                            Icon(Icons.Default.AddBusiness, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(strings["add_branch"])
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(allProperties, key = { it.id }) { p ->
                            FilterChip(
                                selected = p.id == property.id,
                                onClick = { onSelectProperty(p) },
                                label = { Text("${p.nameEn} (${p.city})") }
                            )
                        }
                    }
                    OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text(strings["hotel_name_en"]) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nameUr, onValueChange = { nameUr = it }, label = { Text(strings["hotel_name_ur"]) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text(strings["city_label"]) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(strings["phone_label"]) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(strings["address_label"]) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        // Tax & Pricing Rules
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings["settings_tax"], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = taxRate, onValueChange = { taxRate = it }, label = { Text(strings["tax_rate_label"]) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = serviceCharge, onValueChange = { serviceCharge = it }, label = { Text(strings["service_charge_label"]) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = weekendMult, onValueChange = { weekendMult = it }, label = { Text(strings["weekend_mult_label"]) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = ntn, onValueChange = { ntn = it }, label = { Text(strings["ntn_label"]) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = strn, onValueChange = { strn = it }, label = { Text(strings["strn_label"]) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Invoice Template & Urdu Digits
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings["settings_invoice"], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = header, onValueChange = { header = it }, label = { Text(strings["invoice_header"]) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = footer, onValueChange = { footer = it }, label = { Text(strings["invoice_footer"]) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text(strings["invoice_lang"], style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("en" to strings["lang_en_only"], "ur" to strings["lang_ur_only"], "both" to strings["lang_both"]).forEach { (k, lbl) ->
                            FilterChip(selected = invLang == k, onClick = { invLang = k }, label = { Text(lbl) })
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings["urdu_digits_toggle"], style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = useUrduDigits,
                            onCheckedChange = onToggleUrduDigits,
                            modifier = Modifier.testTag("urdu_digits_switch")
                        )
                    }
                }
            }
        }

        // Save, Backup Export, and Sign Out
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        onSaveProperty(
                            property.copy(
                                nameEn = nameEn.trim(),
                                nameUr = nameUr.trim(),
                                city = city.trim(),
                                address = address.trim(),
                                phone = phone.trim(),
                                ntnNumber = ntn.trim(),
                                strnNumber = strn.trim(),
                                taxRatePercent = (taxRate.toDoubleOrNull() ?: 15.0).coerceIn(0.0, 50.0),
                                serviceChargePercent = (serviceCharge.toDoubleOrNull() ?: 5.0).coerceIn(0.0, 30.0),
                                weekendMultiplier = (weekendMult.toDoubleOrNull() ?: 1.0).coerceIn(0.5, 5.0),
                                invoiceHeader = header.trim(),
                                invoiceFooter = footer.trim(),
                                invoiceLangMode = invLang,
                                useUrduDigits = useUrduDigits
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_settings_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings["save_changes"])
                }

                OutlinedButton(
                    onClick = {
                        PrintAndShareHelper.exportAllDataCsv(context, property, rooms, bookings, orders, expenses, inventory)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings["export_csv"])
                }

                OutlinedButton(
                    onClick = onSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings["sign_out"])
                }
            }
        }
    }

    if (showAddBranch) {
        var bNameEn by remember { mutableStateOf("") }
        var bNameUr by remember { mutableStateOf("") }
        var bCity by remember { mutableStateOf("Murree") }
        AlertDialog(
            onDismissRequest = { showAddBranch = false },
            title = { Text(strings["add_branch"]) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = bNameEn, onValueChange = { bNameEn = it }, label = { Text(strings["hotel_name_en"]) }, singleLine = true)
                    OutlinedTextField(value = bNameUr, onValueChange = { bNameUr = it }, label = { Text(strings["hotel_name_ur"]) }, singleLine = true)
                    OutlinedTextField(value = bCity, onValueChange = { bCity = it }, label = { Text(strings["city_label"]) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (bNameEn.isNotBlank()) {
                        onCreateBranch(
                            Property(
                                nameEn = bNameEn.trim(),
                                nameUr = bNameUr.trim(),
                                city = bCity.trim(),
                                onboardingCompleted = true
                            )
                        )
                        showAddBranch = false
                    }
                }) { Text(strings["save_btn"]) }
            },
            dismissButton = { TextButton(onClick = { showAddBranch = false }) { Text(strings["cancel_btn"]) } }
        )
    }
}
