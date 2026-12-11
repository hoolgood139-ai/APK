package com.wazir.engineers.nativeapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.wazir.engineers.nativeapp.BuildConfig

val NavyPrimary = Color(0xFF0F2A44)
val TealStaff = Color(0xFF0B7D7D)
val GoldAccent = Color(0xFFD4A017)
val SurfaceBg = Color(0xFFF4F7FB)
val CardWhite = Color(0xFFFFFFFF)
val AlertRed = Color(0xFFC94A4A)
val SuccessGreen = Color(0xFF2E9E5B)

private val OwnerColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    secondary = GoldAccent,
    onSecondary = NavyPrimary,
    tertiary = TealStaff,
    background = SurfaceBg,
    surface = CardWhite,
    onBackground = NavyPrimary,
    onSurface = NavyPrimary,
    error = AlertRed
)

private val StaffColorScheme = lightColorScheme(
    primary = TealStaff,
    onPrimary = Color.White,
    secondary = NavyPrimary,
    onSecondary = Color.White,
    tertiary = GoldAccent,
    background = SurfaceBg,
    surface = CardWhite,
    onBackground = NavyPrimary,
    onSurface = NavyPrimary,
    error = AlertRed
)

@Composable
fun WazirNativeTheme(content: @Composable () -> Unit) {
    val scheme = if (BuildConfig.APP_ROLE == "owner") OwnerColorScheme else StaffColorScheme
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography(),
            content = content
        )
    }
}
