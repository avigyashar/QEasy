package com.example.qeasy.queue.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.qeasy.di.AppGraph
import com.example.qeasy.queue.data.FirestoreErrors
import com.example.qeasy.queue.model.Service
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ServicesUiState(
    val loading: Boolean = true,
    val services: List<Service> = emptyList(),
    val query: String = "",
    val error: String? = null,
) {
    val visible: List<Service>
        get() {
            val q = query.trim()
            if (q.isEmpty()) return services
            return services.filter { it.name.contains(q, ignoreCase = true) || it.address.contains(q, ignoreCase = true) }
        }
}

class ServicesViewModel : ViewModel() {
    private val repo = AppGraph.queue
    private val _state = MutableStateFlow(ServicesUiState())
    val state: StateFlow<ServicesUiState> = _state.asStateFlow()
    private var job: Job? = null

    init {
        load()
    }

    fun load() {
        job?.cancel()
        _state.update { it.copy(loading = true, error = null) }
        job = viewModelScope.launch {
            repo.observeServices()
                .catch { e -> _state.update { it.copy(loading = false, error = FirestoreErrors.userMessage(e)) } }
                .collect { list ->
                    _state.update {
                        it.copy(loading = false, error = null, services = list.sortedBy { s -> s.name.lowercase() })
                    }
                }
        }
    }

    fun onQueryChange(value: String) = _state.update { it.copy(query = value) }
}
