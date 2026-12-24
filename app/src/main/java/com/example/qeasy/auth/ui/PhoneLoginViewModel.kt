package com.example.qeasy.auth.ui

import android.app.Activity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.qeasy.auth.data.AuthApi
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

enum class LoginStep { Login, Otp }

// Mobile-number login: Firebase sends and checks the SMS code, then our backend confirms the login.
class PhoneLoginViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()

    var screen by mutableStateOf(LoginStep.Login)
        private set
    var phoneNumber by mutableStateOf("")
        private set
    var isLoading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    // Becomes true when Firebase and our backend both accepted the login. The app then opens its home screen.
    var loggedIn by mutableStateOf(false)
        private set

    // Goes up each time an SMS is sent, so the OTP screen restarts its timer.
    var codeSentCount by mutableIntStateOf(0)
        private set

    private var verificationId: String? = null
    private var resendToken: PhoneAuthProvider.ForceResendingToken? = null

    fun sendCode(activity: Activity, input: String) {
        val number = toInternational(input)
        if (number == null) {
            error = "Enter a valid 10-digit mobile number"
            return
        }
        phoneNumber = number
        verificationId = null
        resendToken = null
        auth.signOut()
        requestSms(activity)
    }

    fun resendCode(activity: Activity) = requestSms(activity)

    fun verifyCode(code: String) {
        // Firebase login worked earlier but our server call failed: just retry the server.
        if (auth.currentUser != null) {
            loginToBackend()
            return
        }
        val id = verificationId ?: run {
            error = "Please request a new code"
            return
        }
        signIn(PhoneAuthProvider.getCredential(id, code))
    }

    fun backToLogin() {
        screen = LoginStep.Login
        error = null
        isLoading = false
    }

    private fun requestSms(activity: Activity) {
        isLoading = true
        error = null
        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(phoneNumber)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        resendToken?.let { options.setForceResendingToken(it) }
        PhoneAuthProvider.verifyPhoneNumber(options.build())
    }

    private val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        // Some phones read the SMS automatically.
        override fun onVerificationCompleted(credential: PhoneAuthCredential) = signIn(credential)

        override fun onVerificationFailed(e: FirebaseException) {
            isLoading = false
            error = e.localizedMessage ?: "Could not send the code"
        }

        override fun onCodeSent(id: String, token: PhoneAuthProvider.ForceResendingToken) {
            verificationId = id
            resendToken = token
            isLoading = false
            codeSentCount++
            screen = LoginStep.Otp
        }
    }

    private fun signIn(credential: PhoneAuthCredential) {
        isLoading = true
        error = null
        auth.signInWithCredential(credential).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                loginToBackend()
            } else {
                isLoading = false
                error = if (task.exception is FirebaseAuthInvalidCredentialsException) {
                    "Wrong or expired code"
                } else {
                    task.exception?.localizedMessage ?: "Login failed"
                }
            }
        }
    }


    private fun registerFcmToken(idToken: String) {
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (!task.isSuccessful) {
                android.util.Log.w("QEasyFCM", "Could not retrieve FCM token", task.exception)
                return@addOnCompleteListener
            }

            val fcmToken = task.result ?: return@addOnCompleteListener

            viewModelScope.launch {
                try {
                    AuthApi.registerDeviceToken(idToken, fcmToken)
                    android.util.Log.d("QEasyFCM", "Device token registered")
                } catch (e: Exception) {
                    android.util.Log.e("QEasyFCM", "Device-token registration failed", e)
                }
            }
        }
    }

    private fun loginToBackend() {
        val user = auth.currentUser ?: return
        isLoading = true
        error = null
        user.getIdToken(false).addOnCompleteListener { task ->
            val token = if (task.isSuccessful) task.result?.token else null
            if (token == null) {
                isLoading = false
                error = "Could not confirm your login. Please try again."
                return@addOnCompleteListener
            }
            viewModelScope.launch {
                try {
                    AuthApi.login(token)
                    registerFcmToken(token)
                    loggedIn = true
                } catch (e: Exception) {
                    android.util.Log.e("QEasyAuth", "Backend login failed", e)
                    error = "Could not reach the server: ${e.message}"
                }
                isLoading = false
            }
        }
    }

    // "9812345678" -> "+9779812345678". A number typed with "+" is kept (for test numbers).
    private fun toInternational(input: String): String? {
        val cleaned = input.filter { it.isDigit() || it == '+' }
        return when {
            cleaned.matches(Regex("\\+\\d{8,15}")) -> cleaned
            cleaned.matches(Regex("9\\d{9}")) -> "+977$cleaned"
            else -> null
        }
    }
}
