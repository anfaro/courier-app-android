package com.anfaro.courier.core.data

import com.anfaro.courier.core.data.repository.HousePhotoRepository
import com.anfaro.courier.core.data.sync.isSupersededByPending
import com.anfaro.courier.core.data.sync.orphanDeliveriesToRecover
import com.anfaro.courier.core.data.sync.orphanSessionId
import com.anfaro.courier.core.data.sync.deliveriesWithMissingIncoming
import com.anfaro.courier.core.data.sync.repairableReset
import com.anfaro.courier.core.database.entity.OutboxMutationEntity
import com.anfaro.courier.core.database.entity.SessionDeliveryEntity
import com.anfaro.courier.core.database.entity.OutboxStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncRepairTest {
    private fun item(
        id: String,
        entityId: String,
        type: String = "customer.upsert",
        createdAt: Long,
        status: String = OutboxStatus.PENDING,
    ) = OutboxMutationEntity(
        id = id,
        type = type,
        entityId = entityId,
        payloadJson = "{}",
        status = status,
        createdAt = createdAt,
        updatedAt = createdAt,
    )

    @Test
    fun newerPendingUpsertSupersedesStaleIssue() {
        val stale = item("old", "CUST001", createdAt = 100, status = OutboxStatus.FAILED)
        val newer = item("new", "CUST001", createdAt = 200)
        assertTrue(isSupersededByPending(stale, listOf(newer)))
        assertFalse(isSupersededByPending(newer, listOf(newer)))
        assertFalse(isSupersededByPending(stale, listOf(stale.copy(status = OutboxStatus.PENDING))))
    }

    @Test
    fun differentEntityOrTypeDoesNotSupersede() {
        val stale = item("old", "CUST001", createdAt = 100, status = OutboxStatus.CONFLICT)
        assertFalse(
            isSupersededByPending(
                stale,
                listOf(item("n1", "CUST002", createdAt = 200)),
            ),
        )
        assertFalse(
            isSupersededByPending(
                stale,
                listOf(item("n2", "CUST001", type = "customer.delete", createdAt = 200)),
            ),
        )
        assertFalse(
            isSupersededByPending(
                stale,
                listOf(item("n3", "CUST001", createdAt = 50)),
            ),
        )
    }

    private fun issue(
        type: String,
        status: String = OutboxStatus.CONFLICT,
        lastError: String? = "Version conflict",
        baseVersion: Int? = 7,
    ) = OutboxMutationEntity(
        id = "m-$type",
        type = type,
        entityId = "ENT0001",
        payloadJson = "{}",
        baseVersion = baseVersion,
        status = status,
        attempts = 3,
        lastError = lastError,
        createdAt = 100,
        updatedAt = 100,
    )

    @Test
    fun sessionDeleteConflictIsResetForRetry() {
        val repaired = repairableReset(issue("session.delete"))
        assertEquals(OutboxStatus.PENDING, repaired?.status)
        assertEquals(null, repaired?.baseVersion)
        assertEquals(0, repaired?.attempts)
        assertEquals(null, repaired?.lastError)
    }

    @Test
    fun everyDeleteTypeIsResetForRetry() {
        listOf(
            "customer.delete", "cluster.delete", "session.delete", "incoming.delete",
            "session_delivery.delete", "saved_route.delete", "expense.delete",
            "salary_payout.delete", "salary_adjustment.delete",
        ).forEach { type ->
            val repaired = repairableReset(issue(type, status = OutboxStatus.FAILED))
            assertEquals(type, OutboxStatus.PENDING, repaired?.status)
            assertEquals(type, null, repaired?.baseVersion)
        }
    }

    @Test
    fun nonCustomerUpsertsAreResetIncludingGenericIncomingConflicts() {
        assertEquals(
            OutboxStatus.PENDING,
            repairableReset(issue("expense.upsert"))?.status,
        )
        // Generic version conflicts re-run as updates; the repair caller
        // drops the item instead when the local incoming row is gone.
        assertEquals(
            OutboxStatus.PENDING,
            repairableReset(issue("incoming.upsert", lastError = "Version conflict"))?.status,
        )
        assertEquals(
            OutboxStatus.PENDING,
            repairableReset(issue("incoming.upsert", lastError = "Incoming already exists"))?.status,
        )
        // customer.upsert is healed by the caller, never reset blindly here.
        assertEquals(null, repairableReset(issue("customer.upsert")))
        assertEquals(
            OutboxStatus.PENDING,
            repairableReset(issue(HousePhotoRepository.PHOTO_UPLOAD_TYPE))?.status,
        )
    }

    @Test
    fun orphanSessionIdResolvesParentFromPayloadThenRow() {
        assertEquals(
            "SESS001",
            orphanSessionId("session_delivery.upsert", "SESS001", "SESS002", null),
        )
        assertEquals(
            "SESS002",
            orphanSessionId("session_delivery.delete", null, "SESS002", null),
        )
        assertEquals(
            "SESS003",
            orphanSessionId("incoming.upsert", null, null, "SESS003"),
        )
        assertEquals(null, orphanSessionId("customer.upsert", "SESS001", null, null))
        assertEquals(null, orphanSessionId("session.delete", "SESS001", null, null))
    }

    private fun delivery(
        id: String,
        customerId: String = "CUST001",
        packages: String = "1",
        status: String = "delivered",
        createdAt: Long,
        serverVersion: Int = 0,
        incomingId: String = "INC0001",
    ) = SessionDeliveryEntity(
        id = id,
        sessionId = "SESS001",
        incomingId = incomingId,
        customerId = customerId,
        packages = packages,
        status = status,
        createdAt = createdAt,
        serverVersion = serverVersion,
    )

    @Test
    fun deliveriesWithMissingIncomingAreOrphans() {
        val ok = delivery("d1", createdAt = 100, incomingId = "INC0001")
        val orphan = delivery("d2", createdAt = 110, incomingId = "INC9999")
        val orphans = deliveriesWithMissingIncoming(listOf(ok, orphan), setOf("INC0001"))
        assertEquals(listOf("d2"), orphans.map { it.id })
        assertTrue(deliveriesWithMissingIncoming(listOf(ok), setOf("INC0001")).isEmpty())
        assertTrue(deliveriesWithMissingIncoming(emptyList(), emptySet()).isEmpty())
    }

    @Test
    fun genuineLocalOnlyDeliveryIsRecovered() {
        val synced = delivery("srv0001", createdAt = 100, serverVersion = 1)
        val orphan = delivery("loc0001", createdAt = 200)
        val recovered = orphanDeliveriesToRecover(listOf(synced, orphan), emptySet(), emptySet())
        assertEquals(listOf("loc0001"), recovered.map { it.id })
    }

    @Test
    fun alpha7TwinOfSyncedRowIsNotRecovered() {
        // Local twin created first (random id), server split row applied after.
        val twin = delivery("loc0001", createdAt = 100)
        val synced = delivery("srv0001", createdAt = 150, serverVersion = 1)
        assertTrue(orphanDeliveriesToRecover(listOf(twin, synced), emptySet(), emptySet()).isEmpty())
    }

    @Test
    fun queuedOrSplitDerivedRowsAreNotRecoveredAgain() {
        val queued = delivery("loc0001", createdAt = 100)
        val splitDerived = delivery("loc0002", createdAt = 110)
        val recovered = orphanDeliveriesToRecover(
            listOf(queued, splitDerived),
            queuedEntityIds = setOf("loc0001"),
            splitDerivedIds = setOf("loc0002"),
        )
        assertTrue(recovered.isEmpty())
    }

    @Test
    fun genuineRepeatAssignmentIsNotPairedAway() {
        // Two identical assigns, only one landed server-side: the second
        // local row was created after the synced one -> still recovered.
        val synced = delivery("srv0001", createdAt = 100, serverVersion = 1)
        val firstLocal = delivery("loc0001", createdAt = 90)
        val secondLocal = delivery("loc0002", createdAt = 200)
        val recovered = orphanDeliveriesToRecover(
            listOf(synced, firstLocal, secondLocal), emptySet(), emptySet(),
        )
        assertEquals(listOf("loc0002"), recovered.map { it.id })
    }
}
