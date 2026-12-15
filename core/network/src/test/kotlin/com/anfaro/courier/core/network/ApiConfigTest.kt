package com.anfaro.courier.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ApiConfigTest {
    @Test
    fun `adds https scheme and trailing slash`() {
        assertEquals("https://courier.example.com/", ApiConfig.normalizeBaseUrl("courier.example.com"))
    }

    @Test
    fun `keeps http scheme for local development and collapses duplicate trailing slashes`() {
        assertEquals("http://10.0.2.2:3000/", ApiConfig.normalizeBaseUrl("  http://10.0.2.2:3000/// "))
    }

    @Test
    fun `keeps path prefix`() {
        assertEquals("https://example.com/courier/", ApiConfig.normalizeBaseUrl("https://example.com/courier"))
    }

    @Test
    fun `rejects blank urls`() {
        assertThrows(IllegalArgumentException::class.java) {
            ApiConfig.normalizeBaseUrl("   ")
        }
    }
}
