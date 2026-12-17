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
    private val resetViewModel: PasswordResetViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QEasy_AashutoshTheme {
                MainApp(viewModel, resetViewModel, this)
            }
        }
    }
}

@Composable
fun MainApp(viewModel: AuthViewModel, reset: PasswordResetViewModel, activity: ComponentActivity) {
    when (viewModel.screen) {
        AuthScreen.Login -> LoginBody(
            isLoading = viewModel.isLoading,
            error = viewModel.error,
            onSendOtpClick = { number -> viewModel.sendCode(activity, number) },
            onForgotPasswordClick = {
                reset.start()
                viewModel.openForgotPassword()
            }
        )

        AuthScreen.Otp -> {
            BackHandler { viewModel.backToLogin() }
            OTPBody(
                sentTo = viewModel.phoneNumber,
                isLoading = viewModel.isLoading,
                error = viewModel.error,
                resendKey = viewModel.codeSentCount,
                onVerifyClick = { code -> viewModel.verifyCode(code) },
                onResendClick = { viewModel.resendCode(activity) },
                onBackClick = { viewModel.backToLogin() }
            )
        }

        AuthScreen.Home -> HomePageBody()

        AuthScreen.ForgotPassword -> ForgotPasswordFlow(
            reset = reset,
            onExit = {
                reset.start()
                viewModel.backToLogin()
            }
        )
    }
}

// The three steps of "Forgot password": email, code from the email, new password.
@Composable
fun ForgotPasswordFlow(reset: PasswordResetViewModel, onExit: () -> Unit) {
    BackHandler { if (!reset.back()) onExit() }

    when (reset.step) {
        ResetStep.Email -> ForgetPasswordBody(
            isLoading = reset.isLoading,
            error = reset.error,
            onSendCodeClick = { email -> reset.sendCode(email) },
            onBackToLoginClick = onExit
        )

        ResetStep.Code -> OTPBody(
            sentTo = reset.email,
            title = "Check your email",
            resendSeconds = 60,
            isLoading = reset.isLoading,
            error = reset.error,
            resendKey = reset.codeSentCount,
            onVerifyClick = { code -> reset.verifyCode(code) },
            onResendClick = { reset.resendCode() },
            onBackClick = { reset.back() }
        )

        ResetStep.NewPassword -> NewPasswordBody(
            isLoading = reset.isLoading,
            error = reset.error,
            onSaveClick = { password, confirm -> reset.resetPassword(password, confirm) },
            onBackClick = { reset.back() }
        )

        ResetStep.Done -> PasswordChangedBody(onBackToLoginClick = onExit)
    }
}
