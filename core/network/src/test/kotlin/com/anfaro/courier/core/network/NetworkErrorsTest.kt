package com.anfaro.courier.core.network

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class NetworkErrorsTest {
    @Test
    fun `detects wrapped unknown host failures`() {
        val wrapped = IOException("request failed", UnknownHostException("courier-app-rouge.vercel.app"))
        assertTrue(wrapped.isUnknownHostFailure())
        assertFalse(IOException("boom").isUnknownHostFailure())
    }

    @Test
    fun `detects wrapped timeout failures`() {
        val wrapped = IOException("request failed", SocketTimeoutException("connect timed out"))
        assertTrue(wrapped.isTimeoutFailure())
        assertTrue(wrapped.isConnectTimeoutFailure())
        assertFalse(IOException("boom").isTimeoutFailure())
    }
}
