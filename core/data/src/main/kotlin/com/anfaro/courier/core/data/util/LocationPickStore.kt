package com.anfaro.courier.core.data.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class LocationPickRequest(
    val customerId: String,
    val nonce: String = UUID.randomUUID().toString(),
)

data class LocationPickResult(
    val customerId: String,
    val latitude: Double,
    val longitude: Double,
    val nonce: String,
)

/**
 * Process-wide handshake between the customer editor ("Pick on map"),
 * the shell (tab switch), the Map pick-mode, and `CustomersViewModel`
 * (applies the picked coordinates to the open editor draft).
 */
object LocationPickStore {
    private val _request = MutableStateFlow<LocationPickRequest?>(null)
    val request: StateFlow<LocationPickRequest?> = _request.asStateFlow()

    private val _result = MutableStateFlow<LocationPickResult?>(null)
    val result: StateFlow<LocationPickResult?> = _result.asStateFlow()

    fun request(customerId: String) {
        _request.value = LocationPickRequest(customerId)
    }

    fun complete(latitude: Double, longitude: Double) {
        val current = _request.value ?: return
        _result.value = LocationPickResult(
            customerId = current.customerId,
            latitude = latitude,
            longitude = longitude,
            nonce = current.nonce,
        )
        _request.value = null
    }

    fun cancel() {
        _request.value = null
    }
}
