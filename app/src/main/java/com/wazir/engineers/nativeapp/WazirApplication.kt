package com.wazir.engineers.nativeapp

import android.app.Application
import com.wazir.engineers.nativeapp.data.FirebaseProvider

class WazirApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseProvider.ensureInitialized(this)
    }
}
