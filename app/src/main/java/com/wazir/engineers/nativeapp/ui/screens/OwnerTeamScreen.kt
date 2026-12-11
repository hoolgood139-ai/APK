package com.wazir.engineers.nativeapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wazir.engineers.nativeapp.model.StaffInvite
import com.wazir.engineers.nativeapp.ui.WazirUiState
import com.wazir.engineers.nativeapp.ui.WazirViewModel
import com.wazir.engineers.nativeapp.ui.theme.AlertRed
import com.wazir.engineers.nativeapp.ui.theme.NavyPrimary

@Composable
fun OwnerTeamScreen(
    state: WazirUiState,
    viewModel: WazirViewModel
) {
    var email by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var canCost by remember { mutableStateOf(true) }
    var canAddendum by remember { mutableStateOf(true) }
    var canReply by remember { mutableStateOf(true) }
    var canNotif by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("إضافة / تعديل صلاحيات موظف", fontWeight = FontWeight.Bold, color = NavyPrimary)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("بريد الموظف (Google Email)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم الظاهر للموظف") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    PermRow("إدخال التكلفة المالية", canCost) { canCost = it }
                    PermRow("تفعيل ملحق استثنائي", canAddendum) { canAddendum = it }
                    PermRow("الرد على استفسارات العملاء", canReply) { canReply = it }
                    PermRow("إرسال إشعارات للعملاء", canNotif) { canNotif = it }
                    Button(
                        onClick = {
                            if (email.contains("@") && name.trim().length >= 2) {
                                viewModel.saveStaffInvite(
                                    StaffInvite(
                                        id = "",
                                        email = email.trim(),
                                        displayName = name.trim(),
                                        role = "staff",
                                        active = true,
                                        canEnterCost = canCost,
                                        canTriggerAddendum = canAddendum,
                                        canReplyInquiries = canReply,
                                        canSendNotifications = canNotif
                                    )
                                )
                                email = ""
                                name = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("حفظ ومزامنة صلاحيات الموظف") }
                }
            }
        }

        items(state.staffList, key = { it.id }) { member ->
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(member.displayName, fontWeight = FontWeight.Bold, color = NavyPrimary)
                        Text("${member.email} · ${member.role}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    }
                    Switch(
                        checked = member.active,
                        onCheckedChange = { active -> viewModel.saveStaffInvite(member.copy(active = active)) }
                    )
                    IconButton(onClick = { viewModel.deleteStaffInvite(member.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = AlertRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun PermRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Checkbox(checked = checked, onCheckedChange = onChange)
    }
}
