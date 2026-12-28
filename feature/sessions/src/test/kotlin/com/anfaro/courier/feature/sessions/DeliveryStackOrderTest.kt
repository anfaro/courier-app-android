package com.anfaro.courier.feature.sessions

import com.anfaro.courier.core.database.entity.SessionDeliveryEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class DeliveryStackOrderTest {

    private fun item(
        id: String,
        customerId: String,
        createdAt: Long?,
        status: String = "pending",
        statusAt: Long? = null,
    ) = DeliveryItem(
        delivery = SessionDeliveryEntity(
            id = id,
            sessionId = "SESS001",
            incomingId = "INC0001",
            customerId = customerId,
            packages = "1",
            status = status,
            statusAt = statusAt,
            createdAt = createdAt,
        ),
        customerName = "Customer $customerId",
        customerAddress = "",
    )

    private fun groupIds(groups: List<List<DeliveryItem>>) =
        groups.map { group -> group.map { it.delivery.id } }

    @Test
    fun newestAssignedGroupIsOnTop() {
        val groups = groupDeliveriesForStack(
            listOf(
                item("DELV001", "CUST001", createdAt = 100L),
                item("DELV002", "CUST002", createdAt = 200L),
                item("DELV003", "CUST001", createdAt = 150L),
            ),
        )
        // CUST002's only delivery (200) is newer than CUST001's newest (150).
        assertEquals(
            listOf(listOf("DELV002"), listOf("DELV003", "DELV001")),
            groupIds(groups),
        )
    }

    @Test
    fun newerAssignToExistingCustomerMovesWholeGroupToTop() {
        val groups = groupDeliveriesForStack(
            listOf(
                item("DELV001", "CUST001", createdAt = 100L),
                item("DELV002", "CUST002", createdAt = 200L),
                // Fresh assignment to the first customer bumps the group.
                item("DELV003", "CUST001", createdAt = 300L),
            ),
        )
        assertEquals("DELV003", groups.first().first().delivery.id)
        assertEquals(setOf("CUST001"), groups.first().map { it.delivery.customerId }.toSet())
    }

    @Test
    fun statusChangeDoesNotReorder() {
        val groups = groupDeliveriesForStack(
            listOf(
                item("DELV001", "CUST001", createdAt = 100L, status = "delivered", statusAt = 999L),
                item("DELV002", "CUST002", createdAt = 200L),
            ),
        )
        // statusAt (999) is ignored: assignment time only.
        assertEquals("DELV002", groups.first().first().delivery.id)
    }

    @Test
    fun nullCreatedAtSortsLastWithinAndAcrossGroups() {
        val groups = groupDeliveriesForStack(
            listOf(
                item("DELV001", "CUST001", createdAt = null),
                item("DELV002", "CUST001", createdAt = 100L),
                item("DELV003", "CUST002", createdAt = null),
            ),
        )
        assertEquals(listOf("DELV002", "DELV001"), groups.first().map { it.delivery.id })
        assertEquals(listOf("DELV003"), groups.last().map { it.delivery.id })
    }

    @Test
    fun sameTimestampBatchTiesBreakById() {
        val groups = groupDeliveriesForStack(
            listOf(
                item("DELV002", "CUST001", createdAt = 100L),
                item("DELV001", "CUST001", createdAt = 100L),
            ),
        )
        assertEquals(listOf("DELV001", "DELV002"), groups.single().map { it.delivery.id })
    }
}
