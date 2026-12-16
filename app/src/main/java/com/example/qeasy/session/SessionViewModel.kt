package com.example.qeasy.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.qeasy.auth.UserRole
import com.example.qeasy.di.AppGraph
import com.example.qeasy.queue.domain.QrLink
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SessionState(
    val uid: String? = null,
    val role: UserRole = UserRole.CUSTOMER,
)

/** Who is signed in, their role, and a join code that arrived (by QR deep link) before they were logged in. */
class SessionViewModel : ViewModel() {
    private val auth = AppGraph.auth
    private val profiles = AppGraph.profiles

    /** Known immediately at start-up, used to pick the first screen. */
    val initialUid: String? = auth.currentUid

    private val _state = MutableStateFlow(SessionState(uid = initialUid))
    val state: StateFlow<SessionState> = _state.asStateFlow()

    private val _pendingJoinCode = MutableStateFlow<String?>(null)
    val pendingJoinCode: StateFlow<String?> = _pendingJoinCode.asStateFlow()

    init {
        viewModelScope.launch {
            auth.observeUid().collect { uid ->
                _state.value = SessionState(uid = uid)
                if (uid != null) {
                    launch {
                        val role = try {
                            profiles.loadRole(uid)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            UserRole.CUSTOMER
                        }
                        _state.update { if (it.uid == uid) it.copy(role = role) else it }
                    }
                }
            }
        }
    }

    /** Handles qeasy://join?code=... opened from outside the app. Returns false if the link is not valid. */
    fun onDeepLink(raw: String): Boolean {
        val code = QrLink.parseScanned(raw) ?: return false
        _pendingJoinCode.value = code
        return true
    }

    fun consumePendingJoin() {
        _pendingJoinCode.value = null
    }

    fun signOut() = auth.signOut()
}
