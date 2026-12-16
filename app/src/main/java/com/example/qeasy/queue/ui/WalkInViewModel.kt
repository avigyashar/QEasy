package com.example.qeasy.queue.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.qeasy.di.AppGraph
import com.example.qeasy.queue.data.FirestoreErrors
import com.example.qeasy.queue.domain.JoinResult
import com.example.qeasy.queue.model.Service
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WalkInUiState(
    val loading: Boolean = true,
    val allowed: Boolean = false,
    val openServices: List<Service> = emptyList(),
    val selectedId: String? = null,
    val creating: Boolean = false,
    val result: JoinResult? = null,
    val error: String? = null,
)

/** Staff-only: add a physical walk-in token (no account) to a service's queue. */
class WalkInViewModel : ViewModel() {
    private val auth = AppGraph.auth
    private val profiles = AppGraph.profiles
    private val repo = AppGraph.queue
    private val joinQueue = AppGraph.joinQueue

    private val _state = MutableStateFlow(WalkInUiState())
    val state: StateFlow<WalkInUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val uid = auth.currentUid
            val allowed = uid != null && try {
                profiles.loadRole(uid).canAddWalkIns
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
            if (!allowed) {
                _state.update { it.copy(loading = false, allowed = false) }
                return@launch
            }
            _state.update { it.copy(allowed = true) }
            repo.observeServices()
                .catch { e -> _state.update { it.copy(loading = false, error = FirestoreErrors.userMessage(e)) } }
                .collect { list ->
                    _state.update { s ->
                        val open = list.filter { it.open }.sortedBy { it.name.lowercase() }
                        s.copy(
                            loading = false,
                            openServices = open,
                            selectedId = s.selectedId?.takeIf { id -> open.any { it.id == id } },
                        )
                    }
                }
        }
    }

    fun select(serviceId: String) = _state.update { it.copy(selectedId = serviceId, result = null, error = null) }

    fun create() {
        val s = _state.value
        val serviceId = s.selectedId ?: return
        if (s.creating) return
        _state.update { it.copy(creating = true, error = null, result = null) }
        viewModelScope.launch {
            try {
                val result = joinQueue.addWalkIn(serviceId)
                _state.update { it.copy(creating = false, result = result) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(creating = false, error = FirestoreErrors.userMessage(e)) }
            }
        }
    }
}
