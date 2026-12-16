package com.example.qeasy

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.qeasy.app.QEasyApp
import com.example.qeasy.designsystem.QEasyTheme
import com.example.qeasy.session.SessionViewModel

/**
 * Single activity for the register + queue features. It also receives qeasy://join?code=...
 * links, so scanning a service QR with the normal phone camera opens the app and joins the queue.
 */
class MainActivity : ComponentActivity() {
    private val session: SessionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleLink(intent)
        setContent {
            QEasyTheme {
                QEasyApp(session)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLink(intent)
    }

    private fun handleLink(intent: Intent?) {
        val link = intent?.dataString ?: return
        if (!session.onDeepLink(link)) {
            Toast.makeText(this, "That link isn't a valid QEasy queue code.", Toast.LENGTH_LONG).show()
        }
    }
}
