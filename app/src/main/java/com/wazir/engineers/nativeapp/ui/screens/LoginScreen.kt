package com.wazir.engineers.nativeapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wazir.engineers.nativeapp.ui.WazirUiState
import com.wazir.engineers.nativeapp.ui.theme.AlertRed
import com.wazir.engineers.nativeapp.ui.theme.GoldAccent
import com.wazir.engineers.nativeapp.ui.theme.NavyPrimary
import com.wazir.engineers.nativeapp.ui.theme.TealStaff

@Composable
fun LoginScreen(
    state: WazirUiState,
    onGoogleSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    val isOwnerApp = state.isOwnerFlavor
    val accent = if (isOwnerApp) GoldAccent else TealStaff

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyPrimary)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = accent.copy(alpha = 0.16f)
        ) {
            Icon(
                imageVector = if (isOwnerApp) Icons.Rounded.Shield else Icons.Rounded.Build,
                contentDescription = null,
                tint = accent,
                modifier = Modifier
                    .padding(18.dp)
                    .size(44.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = if (isOwnerApp) "تطبيق المالك — وزير المهندسين" else "تطبيق الموظفين — وزير المهندسين",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (isOwnerApp)
                "تطبيق أندرويد أصلي لإدارة الأجهزة والتكاليف والتقارير وصلاحيات الفريق مع مزامنة فورية لتطبيق الموظفين."
            else
                "تطبيق أندرويد أصلي لفريق الصيانة: استلام الأجهزة، تحديث المراحل، الملحقات، والرد على العملاء مع مزامنة حية مع المالك.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.8f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (state.roleLoading) {
                    CircularProgressIndicator(color = NavyPrimary)
                    Text("جاري التحقق من صلاحية الحساب...", color = NavyPrimary)
                } else if (state.user != null && (state.blockedFromOwnerApp || !state.authorized)) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = AlertRed,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = if (state.blockedFromOwnerApp)
                            "هذا التطبيق مخصص للمالك فقط. حسابك (${state.user.email}) مخصص لتطبيق الموظفين."
                        else
                            "الحساب (${state.user.email}) غير مدرج في فريق العمل المصرّح له.",
                        color = AlertRed,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("تسجيل الخروج وتبديل الحساب")
                    }
                } else {
                    Button(
                        onClick = onGoogleSignIn,
                        enabled = !state.loginBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isOwnerApp) GoldAccent else TealStaff,
                            contentColor = if (isOwnerApp) NavyPrimary else Color.White
                        )
                    ) {
                        if (state.loginBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "تسجيل الدخول بحساب Google",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    state.errorMessage?.let { err ->
                        Text(
                            text = err,
                            color = AlertRed,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
