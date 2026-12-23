package com.example.qeasy.queue.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.qeasy.queue.data.QueueApi
import com.example.qeasy.queue.data.QueueSummary
import com.example.qeasy.queue.data.TokenStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// The demo queue the backend creates on start-up. Choosing a queue from a list comes with the Join story.
const val DEMO_QUEUE_ID = "city-clinic"

class LiveQueueViewModel : ViewModel() {
    var summary by mutableStateOf<QueueSummary?>(null)
        private set
    var token by mutableStateOf<TokenStatus?>(null)
        private set
    var isLoading by mutableStateOf(false)
        private set
    var isCancelling by mutableStateOf(false)
        private set
    // True when the last refresh failed. The old numbers stay on screen, marked as possibly out of date.
    var offline by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private var polling: Job? = null

    // Called when the screen comes to the front. Safe to call again: only one loop ever runs.
    fun startPolling() {
        if (polling?.isActive == true) return
        polling = viewModelScope.launch {
            while (isActive) {
                refresh()
                delay(pollDelayMillis())
            }
        }
    }

    // Called when the app goes to the background, so we are not hitting the server for nobody.
    fun stopPolling() {
        polling?.cancel()
        polling = null
    }

    // Poll quickly when the turn is close, slowly when it is far off, and stop once the token is finished.
    private fun pollDelayMillis(): Long {
        val t = token
        return when {
            t == null -> 10_000L
            t.status == "serving" || (t.position != null && t.position <= 3) -> 3_000L
            else -> 6_000L
        }
    }

    private suspend fun refresh() {
        try {
            val current = token
            if (current == null) {
                summary = QueueApi.summary(DEMO_QUEUE_ID)
            } else if (current.status == "waiting" || current.status == "serving") {
                token = QueueApi.status(current.queueId, current.tokenId)
            }
            offline = false
        } catch (e: Exception) {
            offline = true
        }
    }

    fun join() {
        if (isLoading) return
        isLoading = true
        error = null
        viewModelScope.launch {
            try {
                token = QueueApi.join(DEMO_QUEUE_ID)
                offline = false
            } catch (e: Exception) {
                error = "Could not join the queue: ${e.message}"
            }
            isLoading = false
        }
    }

    fun cancel() {
        val t = token ?: return
        if (isCancelling) return

        isCancelling = true
        error = null

        viewModelScope.launch {
            try {
                QueueApi.cancel(t.queueId, t.tokenId)
                token = null
                summary = QueueApi.summary(DEMO_QUEUE_ID)
            } catch (e: Exception) {
                error = "Could not cancel: ${e.message}"
            } finally {
                isCancelling = false
            }
        }
    }

    // After a finished or cancelled turn, go back to the "join" view.
    fun leave() {
        token = null
        viewModelScope.launch { refresh() }
    }
}
