package com.anfaro.courier.feature.sessions

import com.anfaro.courier.core.database.entity.SessionDeliveryEntity
import com.anfaro.courier.core.database.entity.CustomerEntity
import com.anfaro.courier.core.database.entity.SessionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionStatusCountsTest {
    private fun delivery(status: String, packages: Int) = SessionDeliveryEntity(
        id = "DEL0001",
        sessionId = "SESS001",
        incomingId = "INC0001",
        customerId = "CUST001",
        packages = packages.toString(),
        status = status,
    )

    @Test
    fun countsPackagesByStatus() {
        val counts = statusCountsOf(
            listOf(
                delivery("delivered", 3),
                delivery("delivered", 2),
                delivery("returned", 4),
                delivery("rescheduled", 1),
                delivery("pending", 5),
                delivery("unknown-status", 2),
            ),
        )
        assertEquals(5, counts.delivered)
        assertEquals(4, counts.returned)
        assertEquals(1, counts.rescheduled)
        assertEquals(7, counts.pending)
        assertEquals(17, counts.total)
        assertTrue(kotlin.math.abs(counts.fraction(5) - 5f / 17f) < 0.0001f)
    }

    @Test
    fun emptyCountsHaveZeroFractions() {
        val counts = statusCountsOf(emptyList())
        assertEquals(0, counts.total)
        assertEquals(0f, counts.fraction(3), 0f)
    }

    @Test
    fun plusAggregatesCounts() {
        val combined = SessionStatusCounts(delivered = 1, pending = 2) +
            SessionStatusCounts(delivered = 2, returned = 3)
        assertEquals(3, combined.delivered)
        assertEquals(3, combined.returned)
        assertEquals(2, combined.pending)
        assertEquals(8, combined.total)
    }

    @Test
    fun dayChartDataGroupsBySessionDate() {
        fun session(id: String, date: String) = SessionEntity(
            id = id,
            userId = "USER001",
            date = date,
            totalPackages = "0",
            deliveredPackages = "0",
        )
        fun delivery(sessionId: String, status: String, packages: Int) =
            SessionDeliveryEntity(
                id = "DEL-${sessionId}-${status}-${packages}",
                sessionId = sessionId,
                incomingId = "INC0001",
                customerId = "CUST001",
                packages = packages.toString(),
                status = status,
            )

        val points = buildDayChartData(
            sessions = listOf(
                session("SESS002", "2026-01-08"),
                session("SESS001", "2026-01-07"),
                session("SESS003", "2026-01-07"),
            ),
            deliveries = listOf(
                delivery("SESS001", "delivered", 3),
                delivery("SESS003", "returned", 2),
                delivery("SESS002", "delivered", 5),
                delivery("SESS002", "pending", 4),
                delivery("UNKNOWN", "delivered", 9),
            ),
        )
        assertEquals(2, points.size)
        assertEquals(java.time.LocalDate.of(2026, 1, 7), points[0].date)
        assertEquals(5, points[0].total)
        assertEquals(3, points[0].delivered)
        assertEquals(java.time.LocalDate.of(2026, 1, 8), points[1].date)
        assertEquals(9, points[1].total)
        assertEquals(5, points[1].delivered)
    }

    @Test
    fun topCustomersRanksByDeliveredThenTotalAndFilters() {
        fun customer(id: String, name: String) = CustomerEntity(id = id, name = name, address = "Addr $name")
        val customers = mapOf(
            "CUST001" to customer("CUST001", "Ani"),
            "CUST002" to customer("CUST002", "Budi"),
            "CUST003" to customer("CUST003", "Citra"),
            "PLACEH0" to customer("PLACEH0", "Placeholder"),
        )
        fun d(customerId: String, status: String, packages: Int) = SessionDeliveryEntity(
            id = "D-$customerId-$status-$packages",
            sessionId = "SESS001",
            incomingId = "INC0001",
            customerId = customerId,
            packages = packages.toString(),
            status = status,
        )
        val ranked = buildTopCustomers(
            deliveries = listOf(
                d("CUST001", "delivered", 5),
                d("CUST001", "pending", 1),
                d("CUST002", "delivered", 5),
                d("CUST002", "returned", 3),
                d("CUST003", "delivered", 1),
                d("PLACEH0", "delivered", 50),
                d("UNKNOWN", "delivered", 9),
            ),
            customerById = customers,
        )
        // Budi (5 delivered, 8 total) ahead of Ani (5 delivered, 6 total);
        // Citra (total 1) filtered, placeholder + unknown excluded.
        assertEquals(listOf("CUST002", "CUST001"), ranked.map { it.customerId })
        assertEquals(8, ranked[0].total)
        assertEquals(5, ranked[0].delivered)
        assertEquals("Budi", ranked[0].customerName)
    }
}
