package com.wazir.engineers.nativeapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wazir.engineers.nativeapp.ui.WazirUiState
import com.wazir.engineers.nativeapp.ui.WazirViewModel
import com.wazir.engineers.nativeapp.ui.theme.NavyPrimary
import com.wazir.engineers.nativeapp.ui.theme.TealStaff

@Composable
fun MonitorAndInquiriesScreen(
    state: WazirUiState,
    viewModel: WazirViewModel
) {
    var tab by remember { mutableStateOf("inquiries") }
    var draftReplies by remember { mutableStateOf(mapOf<String, String>()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = tab == "inquiries",
                onClick = { tab = "inquiries" },
                label = { Text("الاستفسارات (${state.inquiries.size})") }
            )
            FilterChip(
                selected = tab == "notifications",
                onClick = { tab = "notifications" },
                label = { Text("الإشعارات (${state.notifications.count { !it.isRead }})") }
            )
            val pendingCount = state.notificationRequests.count { it.status == "pending" }
            FilterChip(
                selected = tab == "requests",
                onClick = { tab = "requests" },
                label = { Text("طلبات الإشعار ($pendingCount)") }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (tab) {
                "inquiries" -> {
                    items(state.inquiries, key = { it.id }) { inq ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${inq.customerName} — ${inq.phone}", fontWeight = FontWeight.Bold, color = NavyPrimary)
                                if (inq.deviceType.isNotBlank()) {
                                    Text("الجهاز: ${inq.deviceType}", style = MaterialTheme.typography.bodySmall, color = TealStaff)
                                }
                                Text(inq.message, style = MaterialTheme.typography.bodyMedium)
                                if (inq.replyText.isNotBlank()) {
                                    Text("الرد المحفوظ: ${inq.replyText}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF1F7A43))
                                }
                                if (state.isOwnerAccount || state.permissions.canReplyInquiries) {
                                    val draft = draftReplies[inq.id] ?: inq.replyText
                                    OutlinedTextField(
                                        value = draft,
                                        onValueChange = { draftReplies = draftReplies + (inq.id to it) },
                                        label = { Text("اكتب رداً للعميل") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { if (draft.isNotBlank()) viewModel.replyToInquiry(inq.id, draft) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("إرسال الرد") }
                                        if (inq.status != "converted") {
                                            OutlinedButton(
                                                onClick = { viewModel.convertInquiry(inq) },
                                                modifier = Modifier.weight(1f)
                                            ) { Text("تحويل لجهاز") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "notifications" -> {
                    items(state.notifications, key = { it.id }) { n ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = if (n.isRead) Color.White else Color(0xFFFFFBF0))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(n.title, fontWeight = FontWeight.Bold, color = NavyPrimary)
                                Text(n.body, style = MaterialTheme.typography.bodySmall)
                                Text("بواسطة: ${n.createdByEmail}", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                                if (!n.isRead) {
                                    TextButton(onClick = { viewModel.markNotificationRead(n.id) }) {
                                        Text("تحديد كمقروء")
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    items(state.notificationRequests, key = { it.id }) { req ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${req.customerName} (${req.phoneMasked})", fontWeight = FontWeight.Bold)
                                Text("القناة المطلوبة: ${req.preferredChannel} · الحالة: ${req.status}", style = MaterialTheme.typography.bodySmall)
                                if (req.status == "pending") {
                                    Button(onClick = { viewModel.markNotificationRequestHandled(req.id) }) {
                                        Text("تمت المعالجة")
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
