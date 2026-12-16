package com.example.qeasy.auth.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.qeasy.auth.AuthErrorMapper
import com.example.qeasy.auth.FormField
import com.example.qeasy.auth.SignUpFieldErrors
import com.example.qeasy.auth.SignUpValidator
import com.example.qeasy.di.AppGraph
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val errors: SignUpFieldErrors = SignUpFieldErrors(),
    /** An error that isn't about one particular field (network, permissions...). */
    val formError: String? = null,
    val loading: Boolean = false,
    val registered: Boolean = false,
)

class RegisterViewModel : ViewModel() {
    private val auth = AppGraph.auth

    private val _state = MutableStateFlow(RegisterUiState())
    val state: StateFlow<RegisterUiState> = _state.asStateFlow()

    fun onNameChange(value: String) =
        _state.update { it.copy(name = value, errors = it.errors.copy(name = null), formError = null) }

    fun onEmailChange(value: String) =
        _state.update { it.copy(email = value, errors = it.errors.copy(email = null), formError = null) }

    fun onPasswordChange(value: String) =
        _state.update { it.copy(password = value, errors = it.errors.copy(password = null), formError = null) }

    fun submit() {
        val current = _state.value
        if (current.loading || current.registered) return

        val errors = SignUpValidator.validate(current.name, current.email, current.password)
        if (errors.hasErrors) {
            _state.update { it.copy(errors = errors, formError = null) }
            return
        }

        _state.update { it.copy(loading = true, errors = SignUpFieldErrors(), formError = null) }
        viewModelScope.launch {
            try {
                auth.signUp(
                    name = SignUpValidator.normalizeName(current.name),
                    email = SignUpValidator.normalizeEmail(current.email),
                    password = current.password,
                )
                _state.update { it.copy(loading = false, registered = true, password = "") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val failure = AuthErrorMapper.map(e)
                _state.update {
                    when (failure.field) {
                        FormField.NAME -> it.copy(loading = false, errors = it.errors.copy(name = failure.message))
                        FormField.EMAIL -> it.copy(loading = false, errors = it.errors.copy(email = failure.message))
                        FormField.PASSWORD -> it.copy(loading = false, errors = it.errors.copy(password = failure.message))
                        null -> it.copy(loading = false, formError = failure.message)
                    }
                }
            }
        }
    }
}
