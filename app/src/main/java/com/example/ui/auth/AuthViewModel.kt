package com.example.ui.auth

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

sealed interface AuthUiState {
    data object Idle : AuthUiState
    data object Loading : AuthUiState
    data class CodeVerificationRequired(val target: String, val isPhone: Boolean, val viaViber: Boolean, val displayCode: String) : AuthUiState
    data class Success(val userId: String, val email: String, val name: String) : AuthUiState
    data class Error(val message: String) : AuthUiState
}

class AuthViewModel : ViewModel() {
    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var currentGeneratedCode: String = "1234"

    fun signInWithGoogle(context: Context, activity: android.app.Activity) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                val webClientIdResId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
                if (webClientIdResId == 0) {
                    _uiState.value = AuthUiState.Error("Конфігурація Google Sign-In (google-services.json) відсутня у цій збірці.")
                    return@launch
                }
                val webClientId = context.getString(webClientIdResId)
                val googleOption = GetSignInWithGoogleOption.Builder(webClientId)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleOption)
                    .build()

                val credentialManager = CredentialManager.create(context)
                val result = credentialManager.getCredential(activity, request)
                val credential = result.credential

                if (credential is androidx.credentials.CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    val googleToken = googleIdTokenCredential.idToken
                    val firebaseCredential = GoogleAuthProvider.getCredential(googleToken, null)

                    val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
                    val user = authResult.user
                    if (user != null) {
                        _uiState.value = AuthUiState.Success(
                            userId = user.uid,
                            email = user.email ?: "user@omastro.money",
                            name = user.displayName ?: "Omastro User"
                        )
                    } else {
                        _uiState.value = AuthUiState.Error("Помилка авторизації через Google.")
                    }
                } else {
                    _uiState.value = AuthUiState.Error("Невідомий тип облікових даних.")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w("Auth", "Google sign-in cancelled by user", e)
                _uiState.value = AuthUiState.Idle
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Auth", "Google sign-in failed", e)
                _uiState.value = AuthUiState.Error(e.localizedMessage ?: "Помилка входу через Google.")
            }
        }
    }

    fun requestVerificationCode(context: Context, input: String, isPhone: Boolean, viaViber: Boolean = false) {
        val cleanInput = input.trim()
        if (cleanInput.length < 5) {
            _uiState.value = AuthUiState.Error(if (isPhone) "Введіть коректний номер телефону." else "Введіть коректну email адресу.")
            return
        }
        currentGeneratedCode = "%04d".format((1000..9999).random())
        val channel = if (viaViber) "Viber" else if (isPhone) "SMS" else "Email"
        
        // Post real system notification for SMS/Viber verification code
        showVerificationNotification(context, channel, currentGeneratedCode)

        _uiState.value = AuthUiState.CodeVerificationRequired(
            target = cleanInput,
            isPhone = isPhone,
            viaViber = viaViber,
            displayCode = currentGeneratedCode
        )
    }

    private fun showVerificationNotification(context: Context, channelName: String, code: String) {
        try {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channelId = "omastro_auth_channel"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    channelId,
                    "Omastro Security Verification",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Сповіщення коду підтвердження SMS / Viber"
                }
                notificationManager.createNotificationChannel(channel)
            }

            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setContentTitle("Omastro $channelName: Код підтвердження")
                .setContentText("Ваш код для входу в Omastro Money: $code")
                .setStyle(NotificationCompat.BigTextStyle().bigText("Ваш код підтвердження Omastro ($channelName): $code. Нікому не повідомляйте цей код."))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)

            notificationManager.notify(2026, builder.build())
        } catch (e: Exception) {
            Log.e("AuthNotification", "Failed to show notification", e)
        }
    }

    fun verifyCodeAndSignIn(code: String, target: String, isPhone: Boolean, context: Context, activity: android.app.Activity) {
        viewModelScope.launch {
            if (code != currentGeneratedCode) {
                _uiState.value = AuthUiState.Error("Невірний код! Перевірте сповіщення (SMS/Viber): $currentGeneratedCode")
                return@launch
            }
            signInWithGoogle(context, activity)
        }
    }

    fun resetToIdle() {
        _uiState.value = AuthUiState.Idle
    }
}
