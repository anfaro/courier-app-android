package com.anfaro.courier

import androidx.lifecycle.ViewModel
import com.anfaro.courier.core.data.auth.AuthRepository
import com.anfaro.courier.core.data.auth.Session
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {
    val session: StateFlow<Session?> = authRepository.session

    fun logout() {
        authRepository.logout()
    }
}
