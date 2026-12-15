package com.anfaro.courier.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anfaro.courier.core.data.auth.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(
    val identifier: String = "",
    val password: String = "",
    val serverUrl: String = "",
    val showServerField: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onIdentifierChange(value: String) {
        _state.update { it.copy(identifier = value, error = null) }
    }

    fun onPasswordChange(value: String) {
        _state.update { it.copy(password = value, error = null) }
    }

    fun onServerUrlChange(value: String) {
        _state.update { it.copy(serverUrl = value, error = null) }
    }

    fun toggleServerField() {
        _state.update { it.copy(showServerField = !it.showServerField, error = null) }
    }

    fun login() {
        val current = _state.value
        if (current.isLoading) return
        if (current.identifier.isBlank() || current.password.isBlank()) {
            _state.update { it.copy(error = "Email or username and password are required") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            val result = authRepository.login(
                identifier = current.identifier,
                password = current.password,
                serverUrlOverride = current.serverUrl.takeIf { current.showServerField },
            )
            if (result.isFailure) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = result.exceptionOrNull()?.message ?: "Login failed",
                    )
                }
            } else {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }
}
