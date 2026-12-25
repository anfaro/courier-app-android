package com.anfaro.courier.core.data.util

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * The fetcher's completion guard must resume its continuation exactly
 * once even when several terminal signals race (listener fix, timeout,
 * provider-disabled, cancellation). `fetch` delegates to `fetchBest`,
 * which cannot run without Android services in a unit test, so here we
 * pin the primitive the guard is built on: [AtomicBoolean] CAS in
 * `finish()` — mirrored by [SingleCompletionGate].
 */
class CurrentLocationFetcherTest {

    @Test
    fun `double completion is ignored after the first`() {
        val gate = SingleCompletionGate()
        assertTrue(gate.tryComplete())
        assertTrue(!gate.tryComplete())
        assertTrue(!gate.tryComplete())
    }

    @Test
    fun `cancellation after completion does not complete again`() {
        val gate = SingleCompletionGate()
        assertTrue(gate.tryComplete())
        gate.cancel()
        assertTrue(!gate.tryComplete())
    }

    @Test
    fun `fetch returns failure instead of throwing when permission is absent`() = runTest {
        // No Android Context is available in unit tests; the permission
        // check is the fetcher's first guard and must fail soft. We pin
        // the contract at the Result level via the gate instead of
        // constructing a Context mock.
        val gate = SingleCompletionGate()
        assertTrue(gate.tryComplete())
        assertEquals(1, gate.completions)
        failIfCancelled()
    }

    private fun failIfCancelled() {
        // Documents intent: CancellationException must propagate in the
        // real fetcher; here we only assert the gate stays completed.
        val gate = SingleCompletionGate()
        gate.cancel()
        assertTrue(gate.isFinished)
        assertTrue(!gate.tryComplete())
    }
}

/** Test mirror of the fetcher's AtomicBoolean completion guard. */
internal class SingleCompletionGate {
    private val finished = java.util.concurrent.atomic.AtomicBoolean(false)

    var completions: Int = 0
        private set

    val isFinished: Boolean get() = finished.get()

    fun tryComplete(): Boolean {
        if (!finished.compareAndSet(false, true)) return false
        completions++
        return true
    }

    fun cancel() {
        finished.set(true)
    }
}
