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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wazir.engineers.nativeapp.model.DeviceStatus
import com.wazir.engineers.nativeapp.ui.WazirUiState
import com.wazir.engineers.nativeapp.ui.theme.AlertRed
import com.wazir.engineers.nativeapp.ui.theme.GoldAccent
import com.wazir.engineers.nativeapp.ui.theme.NavyPrimary
import com.wazir.engineers.nativeapp.ui.theme.SuccessGreen
import com.wazir.engineers.nativeapp.ui.theme.TealStaff
import kotlin.math.roundToLong

@Composable
fun OwnerReportsScreen(state: WazirUiState) {
    val totalSar = state.devices.sumOf { it.costSAR }
    val totalUsd = state.devices.sumOf { it.costUSD }
    val totalYer = state.devices.sumOf { it.costYER }
    val equivalentYer = (totalYer + (totalSar * state.settings.exchangeRateSarToYer) + (totalUsd * state.settings.exchangeRateUsdToYer)).roundToLong()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = NavyPrimary)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("إجمالي العائد التقديري باليمني", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
                    Text("$equivalentYer ر.ي", color = GoldAccent, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("سعودي: ${totalSar.toInt()} ر.س · دولار: ${totalUsd.toInt()}$ · يمني: ${totalYer.toInt()} ر.ي", color = Color.White, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard("إجمالي الأجهزة", state.devices.size.toString(), NavyPrimary, Modifier.weight(1f))
                StatCard("جاهز / مسلّم", state.devices.count { it.status == DeviceStatus.READY || it.status == DeviceStatus.DELIVERED }.toString(), SuccessGreen, Modifier.weight(1f))
                StatCard("ملحقات/تأخير", state.devices.count { it.hasExceptionalAddendum || it.status == DeviceStatus.DELAYED }.toString(), AlertRed, Modifier.weight(1f))
            }
        }

        items(DeviceStatus.entries) { st ->
            val count = state.devices.count { it.status == st }
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(st.label, fontWeight = FontWeight.SemiBold, color = NavyPrimary)
                    Text("$count جهاز", fontWeight = FontWeight.Bold, color = TealStaff)
                }
            }
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, color: Color, modifier: Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
        }
    }
}
