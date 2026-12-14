package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.data.FinanceRepository
import com.example.model.UserAccount
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.AuthViewModel
import com.example.ui.navigation.MainAppScaffold
import com.example.ui.pin.PinCodeScreen
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = com.google.firebase.FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                }
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

class MainActivity : ComponentActivity() {
    private var activeUserId: String? = null
    private var activeRepository: FinanceRepository? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var authSession by remember { mutableStateOf<Triple<String, String, String>?>(null) }
                    var userAccount by remember { mutableStateOf<UserAccount?>(null) }
                    var pinVerified by remember { mutableStateOf(false) }

                    val coroutineScope = rememberCoroutineScope()

                    val session = authSession
                    if (session == null) {
                        val authViewModel: AuthViewModel = remember { AuthViewModel() }
                        AuthScreen(
                            viewModel = authViewModel,
                            onSuccess = { userId, email, name ->
                                activeUserId = userId
                                val repo = FinanceRepository(applicationContext, userId)
                                activeRepository = repo
                                coroutineScope.launch {
                                    val res = repo.getOrCreateUserProfile(email, name)
                                    userAccount = res.getOrNull()
                                    authSession = Triple(userId, email, name)
                                }
                            }
                        )
                    } else {
                        val userId = session.first
                        val repository = remember(userId) { FinanceRepository(applicationContext, userId) }

                        val account = userAccount
                        if (account != null && account.pinCode.isNotBlank() && !pinVerified) {
                            PinCodeScreen(
                                title = "Введіть PIN-код",
                                subtitle = "Для доступу до Omastro Money",
                                onPinEntered = { enteredPin ->
                                    if (enteredPin == account.pinCode) {
                                        pinVerified = true
                                        coroutineScope.launch { repository.logSession("PIN_UNLOCK", "User unlocked with PIN") }
                                    }
                                }
                            )
                        } else if (account != null && account.pinCode.isBlank() && !pinVerified) {
                            PinCodeScreen(
                                title = "Створіть свій PIN-код",
                                subtitle = "Встановіть 4 цифри для захисту додатку",
                                onPinEntered = { newPin ->
                                    coroutineScope.launch {
                                        repository.updatePinCode(newPin)
                                        repository.logSession("PIN_CREATE", "User created new PIN")
                                        pinVerified = true
                                    }
                                }
                            )
                        } else {
                            MainAppScaffold(
                                repository = repository,
                                initialUser = account
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        val uid = activeUserId
        val repo = activeRepository
        if (uid != null && repo != null) {
            try {
                runBlocking {
                    repo.logSession("APP_EXIT", "User left/exited app")
                }
            } catch (e: Exception) {
                Log.e("MainActivity", "Failed to log exit session", e)
            }
        }
    }
}
