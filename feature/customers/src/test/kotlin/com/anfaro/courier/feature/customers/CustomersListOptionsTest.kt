package com.anfaro.courier.feature.customers

import com.anfaro.courier.core.database.entity.CustomerEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomersListOptionsTest {
    private fun customer(
        id: String,
        name: String,
        createdAt: Long?,
        lat: String? = null,
        lng: String? = null,
    ) = CustomerListItem(
        customer = CustomerEntity(
            id = id,
            name = name,
            address = "Street",
            latitude = lat,
            longitude = lng,
            createdAt = createdAt,
        ),
        clusterNames = emptyList(),
    )

    private val stats = mapOf(
        "CUST001" to VisitStats(count = 1, latestVisitedAt = 100L),
        "CUST002" to VisitStats(count = 5, latestVisitedAt = 300L),
    )

    private val items = listOf(
        customer("CUST001", "Ani", createdAt = 10L, lat = "-6.2", lng = "106.8"),
        customer("CUST002", "Budi", createdAt = 30L),
        customer("CUST003", "Citra", createdAt = 20L, lat = "0", lng = "106.8"),
    )

    @Test
    fun `hasPin requires finite non-zero coordinates`() {
        assertTrue(hasPin(items[0].customer))
        assertFalse(hasPin(items[1].customer))
        assertFalse(hasPin(items[2].customer))
    }

    @Test
    fun `quick filters narrow the list`() {
        assertEquals(
            listOf("CUST001"),
            applyCustomerListOptions(items, CustomerQuickFilter.HAS_PIN, CustomerSort.NEWEST, stats)
                .map { it.customer.id },
        )
        assertEquals(
            listOf("CUST002", "CUST003"),
            applyCustomerListOptions(items, CustomerQuickFilter.NO_PIN, CustomerSort.NEWEST, stats)
                .map { it.customer.id },
        )
        assertEquals(
            listOf("CUST001", "CUST002"),
            applyCustomerListOptions(items, CustomerQuickFilter.VISITED, CustomerSort.NEWEST, stats)
                .map { it.customer.id }
                .sorted(),
        )
    }

    @Test
    fun `sorts by created date and visit activity`() {
        assertEquals(
            listOf("CUST002", "CUST003", "CUST001"),
            applyCustomerListOptions(items, CustomerQuickFilter.ALL, CustomerSort.NEWEST, stats)
                .map { it.customer.id },
        )
        assertEquals(
            listOf("CUST002", "CUST001", "CUST003"),
            applyCustomerListOptions(items, CustomerQuickFilter.ALL, CustomerSort.RECENT_VISIT, stats)
                .map { it.customer.id },
        )
        assertEquals(
            listOf("CUST002", "CUST001", "CUST003"),
            applyCustomerListOptions(items, CustomerQuickFilter.ALL, CustomerSort.MOST_VISITED, stats)
                .map { it.customer.id },
        )
        assertEquals(
            listOf("CUST003", "CUST001", "CUST002"),
            applyCustomerListOptions(items, CustomerQuickFilter.ALL, CustomerSort.OLDEST_VISIT, stats)
                .map { it.customer.id },
        )
    }
}
