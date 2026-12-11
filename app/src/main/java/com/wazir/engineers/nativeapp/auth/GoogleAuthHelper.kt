package com.wazir.engineers.nativeapp.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.wazir.engineers.nativeapp.BuildConfig
import com.wazir.engineers.nativeapp.data.FirebaseProvider
import kotlinx.coroutines.tasks.await

object GoogleAuthHelper {
    suspend fun signInWithGoogle(activityContext: Context): FirebaseUser {
        val credentialManager = CredentialManager.create(activityContext)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
            .setAutoSelectEnabled(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        val result = credentialManager.getCredential(
            context = activityContext,
            request = request
        )
        val idTokenCred = GoogleIdTokenCredential.createFrom(result.credential.data)
        val firebaseCred = GoogleAuthProvider.getCredential(idTokenCred.idToken, null)
        val authResult = FirebaseProvider.auth.signInWithCredential(firebaseCred).await()
        return authResult.user
            ?: throw IllegalStateException("تعذر قراءة بيانات الحساب بعد تسجيل الدخول.")
    }

    fun signOut() {
        FirebaseProvider.auth.signOut()
    }
}
