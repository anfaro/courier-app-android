package com.anfaro.courier

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anfaro.courier.core.data.auth.AuthRepository
import com.anfaro.courier.core.data.auth.Session
import com.anfaro.courier.core.data.repository.SyncRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    syncRepository: SyncRepository,
) : ViewModel() {
    val session: StateFlow<Session?> = authRepository.session

    val pendingCount: StateFlow<Int> = syncRepository.pendingCount
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0,
        )

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
        }
    }
}
