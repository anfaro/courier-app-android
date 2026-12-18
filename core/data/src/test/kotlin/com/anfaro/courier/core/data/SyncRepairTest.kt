package com.anfaro.courier.core.data

import com.anfaro.courier.core.data.sync.isSupersededByPending
import com.anfaro.courier.core.database.entity.OutboxMutationEntity
import com.anfaro.courier.core.database.entity.OutboxStatus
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
}
