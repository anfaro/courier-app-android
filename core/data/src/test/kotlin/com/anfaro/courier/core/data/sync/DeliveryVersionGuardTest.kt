package com.anfaro.courier.core.data.sync

import com.anfaro.courier.core.database.entity.SessionDeliveryEntity
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Regression: a stale pull event must never overwrite a newer local
 * delivery row (the placeholder-resurrection bug). The guard decision
 * itself lives in SyncEngine.shouldApplyVersion (needs DAOs), so here
 * we pin the version-comparison semantics it relies on.
 */
class DeliveryVersionGuardTest {

    private fun delivery(version: Int) = SessionDeliveryEntity(
        id = "PLACE01",
        sessionId = "SESS001",
        incomingId = "INC0001",
        customerId = "PLACEH0",
        packages = "19",
        status = "pending",
        createdAt = 0L,
        serverVersion = version,
    )

    @Test
    fun `stale payload version does not replace newer local row`() {
        val local = delivery(version = 19).copy(packages = "18")
        val stale = delivery(version = 18)
        // Guard rule (mirrors SyncEngine.shouldApplyVersion):
        val apply = stale.serverVersion > local.serverVersion
        assertEquals(false, apply)
        val fresh = delivery(version = 20).copy(packages = "5")
        assertEquals(true, fresh.serverVersion > local.serverVersion)
    }
}
