package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Property
import com.example.data.model.StaffMember
import com.example.data.model.StaffRole
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.LocalUseUrduDigits
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusAvailable
import com.example.util.PrintAndShareHelper
import com.example.util.PrintDocumentType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MehmaanTopBar(
    property: Property,
    activeStaff: StaffMember,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onOpenRoleSwitcher: () -> Unit,
    onOpenVoice: () -> Unit
) {
    val strings = LocalAppStrings.current
    val title = if (language == AppLanguage.URDU && property.nameUr.isNotBlank()) {
        property.nameUr
    } else {
        property.nameEn.ifBlank { strings["app_name"] }
    }

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface
        ),
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudDone,
                        contentDescription = strings["offline_ready"],
                        tint = StatusAvailable,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "${activeStaff.name} • ${roleLabel(StaffRole.safeValueOf(activeStaff.role), strings)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable(onClick = onOpenRoleSwitcher)
                    )
                }
            }
        },
        actions = {
            IconButton(
                onClick = onOpenRoleSwitcher,
                modifier = Modifier.testTag("role_switch_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Badge,
                    contentDescription = strings["switch_role"],
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            FilledTonalButton(
                onClick = onToggleLanguage,
                modifier = Modifier
                    .padding(end = 4.dp)
                    .testTag("language_switch_button"),
                shape = RoundedCornerShape(50)
            ) {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = strings["lang_switch_label"],
                    style = MaterialTheme.typography.labelMedium
                )
            }
            IconButton(
                onClick = onOpenVoice,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .testTag("topbar_voice_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = strings["voice_assistant_title"],
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    )
}

fun roleLabel(role: StaffRole, strings: com.example.i18n.AppStrings): String = when (role) {
    StaffRole.OWNER -> strings["role_owner"]
    StaffRole.MANAGER -> strings["role_manager"]
    StaffRole.RECEPTIONIST -> strings["role_receptionist"]
    StaffRole.CASHIER -> strings["role_cashier"]
    StaffRole.WAITER -> strings["role_waiter"]
    StaffRole.KITCHEN -> strings["role_kitchen"]
    StaffRole.HOUSEKEEPING -> strings["role_housekeeping"]
}

@Composable
fun StaffRoleSwitcherDialog(
    staffList: List<StaffMember>,
    activeStaff: StaffMember,
    onDismiss: () -> Unit,
    onSelectStaff: (StaffMember) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedCandidate by remember { mutableStateOf<StaffMember?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    val list = remember(staffList) {
        if (staffList.isNotEmpty()) staffList
        else listOf(
            StaffMember(id = "owner", name = "Owner", role = StaffRole.OWNER.name, pinCode = "0000"),
            StaffMember(id = "rec", name = "Reception", role = StaffRole.RECEPTIONIST.name, pinCode = "0000"),
            StaffMember(id = "kit", name = "Kitchen", role = StaffRole.KITCHEN.name, pinCode = "0000"),
            StaffMember(id = "wait", name = "Waiter", role = StaffRole.WAITER.name, pinCode = "0000")
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings["switch_role"]) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selectedCandidate == null) {
                    list.filter { it.active }.forEach { member ->
                        val isCurrent = member.name == activeStaff.name && member.role == activeStaff.role
                        Card(
                            onClick = {
                                if (member.pinCode.isBlank()) {
                                    onSelectStaff(member)
                                    onDismiss()
                                } else {
                                    selectedCandidate = member
                                    pinInput = ""
                                    pinError = false
                                }
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(member.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        roleLabel(StaffRole.safeValueOf(member.role), strings),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isCurrent) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val cand = selectedCandidate!!
                    Text("${cand.name} (${roleLabel(StaffRole.safeValueOf(cand.role), strings)})")
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.take(6); pinError = false },
                        label = { Text(strings["enter_pin"]) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        isError = pinError,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (pinError) {
                        Text(
                            text = strings["wrong_pin"],
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (selectedCandidate != null) {
                Button(onClick = {
                    val cand = selectedCandidate!!
                    if (pinInput == cand.pinCode || cand.pinCode.isBlank()) {
                        onSelectStaff(cand)
                        onDismiss()
                    } else {
                        pinError = true
                    }
                }) {
                    Text(strings["save_btn"])
                }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (selectedCandidate != null) selectedCandidate = null else onDismiss()
            }) {
                Text(strings["cancel_btn"])
            }
        }
    )
}

@Composable
fun PrintPreviewDialog(
    docType: PrintDocumentType,
    property: Property,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val useUrduDigits = LocalUseUrduDigits.current
    var isDuplicate by remember(docType) { mutableStateOf(false) }

    val effectiveDoc = remember(docType, isDuplicate) {
        when (docType) {
            is PrintDocumentType.GuestInvoiceA4 -> docType.copy(isDuplicate = isDuplicate)
            is PrintDocumentType.GuestThermalReceipt -> docType.copy(isDuplicate = isDuplicate)
            is PrintDocumentType.OrderThermalReceipt -> docType.copy(isDuplicate = isDuplicate)
            is PrintDocumentType.KitchenOrderTicket -> docType.copy(isDuplicate = isDuplicate)
            else -> docType
        }
    }

    val previewText = remember(effectiveDoc, property, useUrduDigits) {
        PrintAndShareHelper.buildPreviewText(effectiveDoc, property, useUrduDigits)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings["print_preview_title"],
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = strings["close_btn"])
                    }
                }

                if (docType !is PrintDocumentType.MenuPriceList && docType !is PrintDocumentType.FinancialReportA4) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings["reprint_duplicate"], style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(checked = isDuplicate, onCheckedChange = { isDuplicate = it })
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .padding(vertical = 10.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Normal
                        ),
                        modifier = Modifier
                            .padding(14.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val pdf = PrintAndShareHelper.generatePdf(context, effectiveDoc, property, useUrduDigits)
                            PrintAndShareHelper.printPdfFile(context, pdf, "Mehmaan_${System.currentTimeMillis()}")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("print_pdf_action_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings["print_a4_pdf"], maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            val pdf = PrintAndShareHelper.generatePdf(context, effectiveDoc, property, useUrduDigits)
                            PrintAndShareHelper.sharePdf(context, pdf, "${property.nameEn} - Invoice")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("share_whatsapp_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings["share_whatsapp"], maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
