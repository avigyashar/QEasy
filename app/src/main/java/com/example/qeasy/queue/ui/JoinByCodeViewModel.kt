package com.example.qeasy.queue.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.qeasy.di.AppGraph
import com.example.qeasy.queue.data.FirestoreErrors
import com.example.qeasy.queue.domain.QueueException
import com.example.qeasy.queue.model.Channel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Joins the queue for a scanned/typed service code (QR channel) as soon as the screen opens. */
class JoinByCodeViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
    private val auth = AppGraph.auth
    private val joinQueue = AppGraph.joinQueue
    val code: String = savedStateHandle["code"] ?: ""

    private val _state = MutableStateFlow<JoinState>(JoinState.Idle)
    val state: StateFlow<JoinState> = _state.asStateFlow()

    init {
        join()
    }

    fun join() {
        if (_state.value is JoinState.Joining) return
        _state.value = JoinState.Joining
        viewModelScope.launch {
            _state.value = try {
                JoinState.Joined(joinQueue.joinAsUser(code, auth.currentUid, Channel.QR))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                JoinState.Failed(FirestoreErrors.userMessage(e), needsLogin = e is QueueException.NotSignedIn)
            }
        }
    }
}
