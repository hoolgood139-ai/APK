package com.wazir.engineers.nativeapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wazir.engineers.nativeapp.ui.WazirUiState
import com.wazir.engineers.nativeapp.ui.WazirViewModel
import com.wazir.engineers.nativeapp.ui.theme.NavyPrimary

@Composable
fun SettingsAndAccountScreen(
    state: WazirUiState,
    viewModel: WazirViewModel
) {
    var phone1 by remember(state.settings) { mutableStateOf(state.settings.callPhone1) }
    var whatsapp by remember(state.settings) { mutableStateOf(state.settings.whatsappPhone) }
    var hours by remember(state.settings) { mutableStateOf(state.settings.workingHours) }
    var sarRate by remember(state.settings) { mutableStateOf(state.settings.exchangeRateSarToYer.toString()) }
    var usdRate by remember(state.settings) { mutableStateOf(state.settings.exchangeRateUsdToYer.toString()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("الحساب المتصل بالمزامنة الحية", fontWeight = FontWeight.Bold, color = NavyPrimary)
                    val userEmail = state.user?.email ?: ""
                    val roleLabel = if (state.isOwnerAccount) "مالك المحل" else "فني / موظف"
                    Text("الاسم: ${state.displayName}", style = MaterialTheme.typography.bodyMedium)
                    Text("البريد: $userEmail", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    Text("الصلاحية: $roleLabel", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = { viewModel.signOut() }, modifier = Modifier.fillMaxWidth()) {
                        Text("تسجيل الخروج")
                    }
                }
            }
        }

        if (state.isOwnerFlavor && state.isOwnerAccount) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("إعدادات المحل وأسعار الصرف", fontWeight = FontWeight.Bold, color = NavyPrimary)
                        OutlinedTextField(value = phone1, onValueChange = { phone1 = it }, label = { Text("رقم الاتصال الرئيسي") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = { Text("رقم الواتساب") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("أوقات الدوام") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = sarRate,
                                onValueChange = { sarRate = it },
                                label = { Text("صرف السعودي") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = usdRate,
                                onValueChange = { usdRate = it },
                                label = { Text("صرف الدولار") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = {
                                viewModel.saveShopSettings(
                                    state.settings.copy(
                                        callPhone1 = phone1,
                                        whatsappPhone = whatsapp,
                                        workingHours = hours,
                                        exchangeRateSarToYer = sarRate.toDoubleOrNull() ?: state.settings.exchangeRateSarToYer,
                                        exchangeRateUsdToYer = usdRate.toDoubleOrNull() ?: state.settings.exchangeRateUsdToYer
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("حفظ إعدادات المحل") }
                    }
                }
            }
        }
    }
}
