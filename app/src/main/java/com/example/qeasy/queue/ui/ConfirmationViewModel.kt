package com.example.qeasy.queue.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.qeasy.di.AppGraph
import com.example.qeasy.queue.data.FirestoreErrors
import com.example.qeasy.queue.domain.QueueOrdering
import com.example.qeasy.queue.domain.QueueProgress
import com.example.qeasy.queue.model.Service
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

data class ConfirmationUiState(
    val loading: Boolean = true,
    val serviceName: String = "",
    val progress: QueueProgress? = null,
    val error: String? = null,
    val alreadyHadToken: Boolean = false,
)

/** Live view of the signed-in user's own token (document id = uid) for one service and day. */
class ConfirmationViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
    private val repo = AppGraph.queue
    private val uid = AppGraph.auth.currentUid
    private val serviceId: String = savedStateHandle["serviceId"] ?: ""
    private val date: String = savedStateHandle["date"] ?: ""
    private val already: Boolean = savedStateHandle["already"] ?: false

    private val serviceFlow: Flow<Service?> = repo.observeService(serviceId).catch { emit(null) }

    val state: StateFlow<ConfirmationUiState> = (if (uid == null) {
        flowOf(ConfirmationUiState(loading = false, error = "Log in to see your token."))
    } else {
        combine(serviceFlow, repo.observeDayTokens(serviceId, date)) { service, tokens ->
            ConfirmationUiState(
                loading = false,
                serviceName = service?.name.orEmpty(),
                progress = QueueOrdering.progressFor(
                    tokens, uid, service?.avgServiceMinutes ?: Service.DEFAULT_AVG_SERVICE_MINUTES,
                ),
                alreadyHadToken = already,
            )
        }.catch { emit(ConfirmationUiState(loading = false, error = FirestoreErrors.userMessage(it))) }
    }).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ConfirmationUiState())
}
