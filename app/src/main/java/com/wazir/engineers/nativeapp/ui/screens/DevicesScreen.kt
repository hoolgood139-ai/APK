@file:OptIn(ExperimentalMaterial3Api::class)

package com.wazir.engineers.nativeapp.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wazir.engineers.nativeapp.model.DeviceRecord
import com.wazir.engineers.nativeapp.model.DeviceStatus
import com.wazir.engineers.nativeapp.model.InspectionMode
import com.wazir.engineers.nativeapp.model.NotificationLogEntry
import com.wazir.engineers.nativeapp.ui.WazirUiState
import com.wazir.engineers.nativeapp.ui.WazirViewModel
import com.wazir.engineers.nativeapp.ui.theme.AlertRed
import com.wazir.engineers.nativeapp.ui.theme.GoldAccent
import com.wazir.engineers.nativeapp.ui.theme.NavyPrimary
import com.wazir.engineers.nativeapp.ui.theme.SuccessGreen
import com.wazir.engineers.nativeapp.ui.theme.TealStaff
import com.wazir.engineers.nativeapp.util.ArabicNormalizer

@Composable
fun DevicesScreen(
    state: WazirUiState,
    viewModel: WazirViewModel
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf<DeviceStatus?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingDevice by remember { mutableStateOf<DeviceRecord?>(null) }
    var deletingDevice by remember { mutableStateOf<DeviceRecord?>(null) }

    val filtered = remember(state.devices, searchQuery, selectedStatus) {
        val q = ArabicNormalizer.normalizeArabicText(searchQuery)
        state.devices.filter { dev ->
            val matchStatus = selectedStatus == null || dev.status == selectedStatus
            val matchText = q.isBlank() ||
                dev.customerNameNormalized.contains(q) ||
                dev.phoneNormalized.contains(ArabicNormalizer.normalizePhone(searchQuery).ifBlank { q }) ||
                dev.deviceType.lowercase().contains(q)
            matchStatus && matchText
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = if (state.isOwnerFlavor) GoldAccent else TealStaff,
                contentColor = if (state.isOwnerFlavor) NavyPrimary else Color.White
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "استلام جهاز")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("ابحث بالاسم أو رقم الجوال أو نوع الجهاز...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedStatus == null,
                        onClick = { selectedStatus = null },
                        label = { Text("الكل (${state.devices.size})") }
                    )
                }
                items(DeviceStatus.entries) { st ->
                    val count = state.devices.count { it.status == st }
                    FilterChip(
                        selected = selectedStatus == st,
                        onClick = { selectedStatus = if (selectedStatus == st) null else st },
                        label = { Text("${st.label} ($count)") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "لا توجد أجهزة مطابقة حالياً. اضغط + لاستلام جهاز جديد.",
                        color = Color.Gray
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { device ->
                        DeviceCard(
                            device = device,
                            isOwnerAccount = state.isOwnerAccount,
                            canSendNotifs = state.isOwnerAccount || state.permissions.canSendNotifications,
                            onEdit = { editingDevice = device },
                            onDelete = { deletingDevice = device },
                            onCall = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${device.phoneNormalized}"))
                                context.startActivity(intent)
                            },
                            onWhatsApp = {
                                val msgType = when {
                                    device.hasExceptionalAddendum -> "addendum"
                                    device.status == DeviceStatus.READY -> "ready"
                                    else -> "status"
                                }
                                val msg = ArabicNormalizer.buildCustomerNotificationMessage(device, state.settings, msgType)
                                val uri = ArabicNormalizer.buildWhatsAppUri(device.phoneNormalized, msg)
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
                                viewModel.updateDevice(
                                    current = device,
                                    nextStatus = device.status,
                                    timelineNote = "",
                                    internalNotes = device.internalNotes,
                                    costSAR = device.costSAR,
                                    costUSD = device.costUSD,
                                    costYER = device.costYER,
                                    hideCostFromCustomer = device.hideCostFromCustomer,
                                    hasExceptionalAddendum = device.hasExceptionalAddendum,
                                    addendumDescription = device.addendumDescription,
                                    addendumCostImpact = device.addendumCostImpact,
                                    inspectionMode = device.inspectionMode,
                                    deviceType = device.deviceType,
                                    faultDescription = device.faultDescription,
                                    newNotificationLog = NotificationLogEntry(
                                        channel = "whatsapp",
                                        deliveryStatus = "sent_whatsapp",
                                        message = msg,
                                        sentAtIso = ArabicNormalizer.nowIsoUtc(),
                                        sentByEmail = state.user?.email ?: ""
                                    )
                                )
                            },
                            onSms = {
                                val msg = ArabicNormalizer.buildCustomerNotificationMessage(device, state.settings, "status")
                                val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${device.phoneNormalized}"))
                                smsIntent.putExtra("sms_body", msg)
                                context.startActivity(smsIntent)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateDeviceDialog(
            state = state,
            onDismiss = { showCreateDialog = false },
            onSubmit = { name, phone, type, fault, mode, notes, assignEmail, assignName ->
                viewModel.createDevice(name, phone, type, fault, mode, notes, assignEmail, assignName)
                showCreateDialog = false
            }
        )
    }

    editingDevice?.let { current ->
        EditDeviceSheet(
            device = current,
            state = state,
            onDismiss = { editingDevice = null },
            onSave = { nextStatus, note, notes, sar, usd, yer, hideCost, addOn, addDesc, addCost, mode, type, fault, assignEmail, assignName ->
                viewModel.updateDevice(
                    current = current,
                    nextStatus = nextStatus,
                    timelineNote = note,
                    internalNotes = notes,
                    costSAR = sar,
                    costUSD = usd,
                    costYER = yer,
                    hideCostFromCustomer = hideCost,
                    hasExceptionalAddendum = addOn,
                    addendumDescription = addDesc,
                    addendumCostImpact = addCost,
                    inspectionMode = mode,
                    deviceType = type,
                    faultDescription = fault,
                    assignedStaffEmail = assignEmail,
                    assignedStaffName = assignName
                )
                editingDevice = null
            }
        )
    }

    deletingDevice?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingDevice = null },
            title = { Text("تأكيد حذف السجل") },
            text = { Text("سيتم حذف جهاز ${target.customerName} (${target.deviceType}) نهائياً.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteDevice(target)
                        deletingDevice = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertRed)
                ) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { deletingDevice = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun DeviceCard(
    device: DeviceRecord,
    isOwnerAccount: Boolean,
    canSendNotifs: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onSms: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(device.customerName, fontWeight = FontWeight.Bold, color = NavyPrimary)
                    Text(
                        "${device.deviceType} · ${device.phone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = device.status.badgeColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = device.status.label,
                        color = device.status.badgeColor,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Text(
                text = "العطل: ${device.faultDescription}",
                style = MaterialTheme.typography.bodySmall,
                color = NavyPrimary.copy(alpha = 0.85f)
            )

            if (device.hasExceptionalAddendum) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AlertRed.copy(alpha = 0.10f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = AlertRed)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ملحق استثنائي: ${device.addendumDescription}",
                            color = AlertRed,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (device.costSAR > 0 || device.costUSD > 0 || device.costYER > 0) {
                Text(
                    text = "التكلفة: ${device.costSAR.toInt()} ر.س | ${device.costUSD.toInt()}$ | ${device.costYER.toInt()} ر.ي",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = SuccessGreen
                )
            }

            if (device.assignedStaffName.isNotBlank()) {
                Text(
                    text = "الفني المسؤول: ${device.assignedStaffName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TealStaff
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تحديث")
                }
                IconButton(onClick = onCall) {
                    Icon(Icons.Rounded.Phone, contentDescription = "اتصال", tint = NavyPrimary)
                }
                if (canSendNotifs) {
                    IconButton(onClick = onWhatsApp) {
                        Icon(Icons.Rounded.Chat, contentDescription = "واتساب", tint = SuccessGreen)
                    }
                    IconButton(onClick = onSms) {
                        Icon(Icons.Rounded.Sms, contentDescription = "SMS", tint = TealStaff)
                    }
                }
                if (isOwnerAccount) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = AlertRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateDeviceDialog(
    state: WazirUiState,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, InspectionMode, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("") }
    var fault by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var delayed by remember { mutableStateOf(false) }
    var assignedEmail by remember { mutableStateOf("") }
    var assignedName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("استلام جهاز جديد", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم العميل") }, singleLine = true)
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الجوال") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true
                )
                OutlinedTextField(value = type, onValueChange = { type = it }, label = { Text("نوع وموديل الجهاز") }, singleLine = true)
                OutlinedTextField(value = fault, onValueChange = { fault = it }, label = { Text("وصف العطل") })
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات داخلية للفريق") })
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("قد يتأخر الفحص")
                    Switch(checked = delayed, onCheckedChange = { delayed = it })
                }
                if (state.isOwnerAccount && state.staffList.isNotEmpty()) {
                    var expanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                        OutlinedTextField(
                            value = assignedName.ifBlank { "بدون إسناد محدد" },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("إسناد إلى فني") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            DropdownMenuItem(
                                text = { Text("بدون إسناد") },
                                onClick = {
                                    assignedEmail = ""
                                    assignedName = ""
                                    expanded = false
                                }
                            )
                            state.staffList.filter { it.active }.forEach { member ->
                                DropdownMenuItem(
                                    text = { Text(member.displayName) },
                                    onClick = {
                                        assignedEmail = member.email
                                        assignedName = member.displayName
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSubmit(
                    name,
                    phone,
                    type,
                    fault,
                    if (delayed) InspectionMode.DELAYED else InspectionMode.AT_DELIVERY,
                    notes,
                    assignedEmail,
                    assignedName
                )
            }) { Text("حفظ ومزامنة") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun EditDeviceSheet(
    device: DeviceRecord,
    state: WazirUiState,
    onDismiss: () -> Unit,
    onSave: (
        DeviceStatus, String, String, Double, Double, Double, Boolean,
        Boolean, String, String, InspectionMode, String, String, String?, String?
    ) -> Unit
) {
    var selectedStatus by remember { mutableStateOf(device.status) }
    var timelineNote by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf(device.internalNotes) }
    var sarText by remember { mutableStateOf(if (device.costSAR > 0) device.costSAR.toString() else "") }
    var usdText by remember { mutableStateOf(if (device.costUSD > 0) device.costUSD.toString() else "") }
    var yerText by remember { mutableStateOf(if (device.costYER > 0) device.costYER.toString() else "") }
    var hideCost by remember { mutableStateOf(device.hideCostFromCustomer) }
    var addOn by remember { mutableStateOf(device.hasExceptionalAddendum) }
    var addDesc by remember { mutableStateOf(device.addendumDescription) }
    var addCost by remember { mutableStateOf(device.addendumCostImpact) }
    var type by remember { mutableStateOf(device.deviceType) }
    var fault by remember { mutableStateOf(device.faultDescription) }
    var assignedEmail by remember { mutableStateOf(device.assignedStaffEmail) }
    var assignedName by remember { mutableStateOf(device.assignedStaffName) }

    val allowCost = state.isOwnerAccount || state.permissions.canEnterCost
    val allowAddendum = state.isOwnerAccount || state.permissions.canTriggerAddendum

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("تحديث: ${device.customerName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            Text("مرحلة الصيانة:", fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(DeviceStatus.entries) { st ->
                    FilterChip(
                        selected = selectedStatus == st,
                        onClick = { selectedStatus = st },
                        label = { Text(st.label) }
                    )
                }
            }

            OutlinedTextField(value = timelineNote, onValueChange = { timelineNote = it }, label = { Text("ملاحظة للمرحلة (اختياري)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات داخلية") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = type, onValueChange = { type = it }, label = { Text("نوع الجهاز") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = fault, onValueChange = { fault = it }, label = { Text("وصف العطل") }, modifier = Modifier.fillMaxWidth())

            if (allowCost) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = sarText,
                        onValueChange = { sarText = it },
                        label = { Text("ر.س") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = usdText,
                        onValueChange = { usdText = it },
                        label = { Text("دولار") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = yerText,
                        onValueChange = { yerText = it },
                        label = { Text("ر.ي") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("إخفاء التكلفة عن العميل")
                    Switch(checked = hideCost, onCheckedChange = { hideCost = it })
                }
            }

            if (allowAddendum) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("تنبيه ملحق استثنائي")
                    Switch(checked = addOn, onCheckedChange = { addOn = it })
                }
                if (addOn) {
                    OutlinedTextField(value = addDesc, onValueChange = { addDesc = it }, label = { Text("وصف الملحق الاستثنائي") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = addCost, onValueChange = { addCost = it }, label = { Text("أثر الملحق على التكلفة") }, modifier = Modifier.fillMaxWidth())
                }
            }

            Button(
                onClick = {
                    onSave(
                        selectedStatus,
                        timelineNote,
                        notes,
                        sarText.toDoubleOrNull() ?: 0.0,
                        usdText.toDoubleOrNull() ?: 0.0,
                        yerText.toDoubleOrNull() ?: 0.0,
                        hideCost,
                        addOn,
                        addDesc,
                        addCost,
                        device.inspectionMode,
                        type,
                        fault,
                        if (state.isOwnerAccount) assignedEmail else null,
                        if (state.isOwnerAccount) assignedName else null
                    )
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("حفظ التعديلات ومزامنتها", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
