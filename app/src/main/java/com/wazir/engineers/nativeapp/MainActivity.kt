package com.wazir.engineers.nativeapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.wazir.engineers.nativeapp.ui.WazirAppRoot
import com.wazir.engineers.nativeapp.ui.theme.WazirNativeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WazirNativeTheme {
                WazirAppRoot()
            }
        }
    }
}
