package com.example.qeasy_aashutosh

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import com.example.qeasy_aashutosh.ui.theme.QEasy_AashutoshTheme

class MainActivity : ComponentActivity() {
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QEasy_AashutoshTheme {
                MainApp(viewModel, this)
            }
        }
    }
}

@Composable
fun MainApp(viewModel: AuthViewModel, activity: ComponentActivity) {
    when (viewModel.screen) {
        AuthScreen.Login -> LoginBody(
            isLoading = viewModel.isLoading,
            error = viewModel.error,
            onSendOtpClick = { number -> viewModel.sendCode(activity, number) }
        )

        AuthScreen.Otp -> {
            BackHandler { viewModel.backToLogin() }
            OTPBody(
                phoneNumber = viewModel.phoneNumber,
                isLoading = viewModel.isLoading,
                error = viewModel.error,
                resendKey = viewModel.codeSentCount,
                onVerifyClick = { code -> viewModel.verifyCode(code) },
                onResendClick = { viewModel.resendCode(activity) },
                onBackClick = { viewModel.backToLogin() }
            )
        }

        AuthScreen.Home -> HomePageBody()
    }
}
