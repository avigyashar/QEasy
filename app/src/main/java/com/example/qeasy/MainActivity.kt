package com.example.qeasy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.qeasy.auth.ui.LoginFlow
import com.example.qeasy.auth.ui.PasswordResetViewModel
import com.example.qeasy.auth.ui.PhoneLoginViewModel
import com.example.qeasy.home.HomePageBody
import com.example.qeasy.queue.ui.LiveQueueBody
import com.example.qeasy.queue.ui.LiveQueueViewModel
import com.example.qeasy.ui.theme.QEasyTheme

class MainActivity : ComponentActivity() {
    private val login: PhoneLoginViewModel by viewModels()
    private val reset: PasswordResetViewModel by viewModels()
    private val queue: LiveQueueViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QEasyTheme {
                var showQueue by remember { mutableStateOf(false) }
                // Start refreshing the live position as soon as the person is logged in.
                LaunchedEffect(login.loggedIn) { if (login.loggedIn) queue.startPolling() }

                // Sprint 3: log in. Sprint 4: "Forgot password" is inside LoginFlow.
                // Sprint 5: the live queue screen, with estimated wait and position.
                if (!login.loggedIn) {
                    LoginFlow(login = login, reset = reset, onLoggedIn = {})
                } else if (showQueue) {
                    BackHandler { showQueue = false }
                    LiveQueueBody(vm = queue, onBack = { showQueue = false })
                } else {
                    HomePageBody(activeQueue = queue.token, onOpenQueue = { showQueue = true })
                }
            }
        }
    }

    // Stop asking the server while the app is in the background.
    override fun onStart() {
        super.onStart()
        if (login.loggedIn) queue.startPolling()
    }

    override fun onStop() {
        queue.stopPolling()
        super.onStop()
    }
}
