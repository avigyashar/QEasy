package com.example.qeasy.auth.ui

import com.example.qeasy.auth.data.PasswordResetApi
import com.example.qeasy.auth.data.ApiException
import android.util.Patterns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

enum class ResetStep { Email, Code, NewPassword, Done }

class PasswordResetViewModel : ViewModel() {
    var step by mutableStateOf(ResetStep.Email)
        private set
    var email by mutableStateOf("")
        private set
    var isLoading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    // Goes up each time a code is sent, so the code screen restarts its timer.
    var codeSentCount by mutableIntStateOf(0)
        private set

    private var resetToken: String? = null

    fun sendCode(input: String) {
        val address = input.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(address).matches()) {
            error = "Enter a valid email address"
            return
        }
        email = address
        call {
            PasswordResetApi.requestCode(address)
            codeSentCount++
            step = ResetStep.Code
        }
    }

    fun resendCode() = call {
        PasswordResetApi.requestCode(email)
        codeSentCount++
    }

    fun verifyCode(code: String) = call {
        resetToken = PasswordResetApi.verifyCode(email, code)
        step = ResetStep.NewPassword
    }

    fun resetPassword(password: String, confirm: String) {
        when {
            password.length < 8 -> error = "Use at least 8 characters"
            password.length > 72 -> error = "Use at most 72 characters"
            password != confirm -> error = "The two passwords do not match"
            else -> {
                val token = resetToken ?: run {
                    error = "This reset has expired. Please start again."
                    return
                }
                call {
                    PasswordResetApi.resetPassword(email, token, password)
                    resetToken = null
                    step = ResetStep.Done
                }
            }
        }
    }

    // One step back. Returns false when already on the first step, so the caller can leave the flow.
    fun back(): Boolean {
        error = null
        isLoading = false
        return when (step) {
            ResetStep.Email, ResetStep.Done -> false
            ResetStep.Code -> { step = ResetStep.Email; true }
            ResetStep.NewPassword -> { resetToken = null; step = ResetStep.Email; true }
        }
    }

    fun start() {
        step = ResetStep.Email
        email = ""
        resetToken = null
        error = null
        isLoading = false
    }

    private fun call(block: suspend () -> Unit) {
        isLoading = true
        error = null
        viewModelScope.launch {
            try {
                block()
            } catch (e: ApiException) {
                error = e.message
            } catch (e: Exception) {
                error = "Could not reach the server"
            }
            isLoading = false
        }
    }
}
