package com.example.qeasy.queue.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.qeasy.di.AppGraph
import com.example.qeasy.queue.data.FirestoreErrors
import com.example.qeasy.queue.domain.QueueDay
import com.example.qeasy.queue.domain.QueueException
import com.example.qeasy.queue.domain.QueueOrdering
import com.example.qeasy.queue.model.Channel
import com.example.qeasy.queue.model.QueueToken
import com.example.qeasy.queue.model.Service
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private sealed interface ServiceLoad {
    data object Loading : ServiceLoad
    data object Missing : ServiceLoad
    data class Found(val service: Service) : ServiceLoad
    data class Failed(val message: String) : ServiceLoad
}

data class ServiceDetailsUiState(
    val loading: Boolean = true,
    val service: Service? = null,
    val notFound: Boolean = false,
    val loadError: String? = null,
    /** People not finished yet (waiting or being called). Null when unknown, e.g. for guests. */
    val activeCount: Int? = null,
    val signedIn: Boolean = false,
    val join: JoinState = JoinState.Idle,
) {
    val etaMinutes: Int?
        get() = activeCount?.let { QueueOrdering.etaMinutes(it, service?.avgServiceMinutes ?: Service.DEFAULT_AVG_SERVICE_MINUTES) }
}

class ServiceDetailsViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
    private val repo = AppGraph.queue
    private val auth = AppGraph.auth
    private val joinQueue = AppGraph.joinQueue

    private val serviceId: String = savedStateHandle["serviceId"] ?: ""
    private val joinState = MutableStateFlow<JoinState>(JoinState.Idle)

    private val serviceFlow: Flow<ServiceLoad> = repo.observeService(serviceId)
        .map<Service?, ServiceLoad> { if (it == null) ServiceLoad.Missing else ServiceLoad.Found(it) }
        .catch { emit(ServiceLoad.Failed(FirestoreErrors.userMessage(it))) }
        .onStart { emit(ServiceLoad.Loading) }

    // Guests cannot read tokens (see firestore.rules), so they just see "-" for the live numbers.
    private val countFlow: Flow<Int?> = if (auth.currentUid == null) {
        flowOf(null)
    } else {
        repo.observeDayTokens(serviceId, QueueDay.today())
            .map<List<QueueToken>, Int?> { QueueOrdering.activeCount(it) }
            .catch { emit(null) }
    }

    val state: StateFlow<ServiceDetailsUiState> = combine(serviceFlow, countFlow, joinState) { load, count, join ->
        val signedIn = auth.currentUid != null
        when (load) {
            ServiceLoad.Loading -> ServiceDetailsUiState(loading = true, signedIn = signedIn, join = join)
            ServiceLoad.Missing -> ServiceDetailsUiState(loading = false, notFound = true, signedIn = signedIn, join = join)
            is ServiceLoad.Failed -> ServiceDetailsUiState(loading = false, loadError = load.message, signedIn = signedIn, join = join)
            is ServiceLoad.Found -> ServiceDetailsUiState(
                loading = false, service = load.service, activeCount = count, signedIn = signedIn, join = join,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ServiceDetailsUiState())

    fun join() {
        if (joinState.value is JoinState.Joining) return
        joinState.value = JoinState.Joining
        viewModelScope.launch {
            joinState.value = try {
                JoinState.Joined(joinQueue.joinAsUser(serviceId, auth.currentUid, Channel.REMOTE))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                JoinState.Failed(FirestoreErrors.userMessage(e), needsLogin = e is QueueException.NotSignedIn)
            }
        }
    }

    /** Called after navigating to the confirmation screen so the screen doesn't navigate twice. */
    fun resetJoin() {
        joinState.value = JoinState.Idle
    }
}
