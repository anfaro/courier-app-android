package com.anfaro.courier.core.network

import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Walks [error] and its causes looking for recognizable transport
 * failures. Ktor/OkHttp may wrap the underlying DNS or timeout
 * exception, and a serialized name check alone is not reliable enough.
 */
fun Throwable.isUnknownHostFailure(): Boolean = causeChain().any { it is UnknownHostException }

fun Throwable.isTimeoutFailure(): Boolean = causeChain().any { error ->
    val name = error.javaClass.simpleName.lowercase()
    val message = error.message?.lowercase().orEmpty()
    error is SocketTimeoutException ||
        "timeout" in name ||
        "timed out" in message ||
        "timeout" in message
}

fun Throwable.isConnectTimeoutFailure(): Boolean = causeChain().any { error ->
    val name = error.javaClass.simpleName.lowercase()
    val message = error.message?.lowercase().orEmpty()
    ("connect" in name && "timeout" in name) ||
        ("connect" in name && "timed out" in message) ||
        "connect timeout" in message ||
        "connect timed out" in message ||
        "connection timed out" in message
}

private fun Throwable.causeChain(): Sequence<Throwable> = generateSequence(this) { it.cause }
