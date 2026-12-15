package com.anfaro.courier.feature.map

import com.anfaro.courier.core.database.entity.CustomerEntity
import com.anfaro.courier.core.network.RouteCoordinate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapRoutePlannerTest {
    @Test
    fun `nearest neighbor orders stops from start and appends return to start`() {
        val start = RouteCoordinate(latitude = 0.0, longitude = 0.0)
        val far = RouteCoordinate(latitude = 0.0, longitude = 10.0)
        val near = RouteCoordinate(latitude = 0.0, longitude = 1.0)
        val mid = RouteCoordinate(latitude = 0.0, longitude = 5.0)

        val (order, sequence) = planRouteSequence(
            start,
            listOf("FAR0001" to far, "MID0001" to mid, "NEAR001" to near),
        )

        assertEquals(listOf("NEAR001", "MID0001", "FAR0001"), order)
        assertEquals(5, sequence.size)
        assertEquals(start, sequence.first())
        assertEquals(start, sequence.last())
        assertEquals(near, sequence[1])
    }

    @Test
    fun `without start the first listed stop anchors the sequence`() {
        val first = RouteCoordinate(latitude = 1.0, longitude = 1.0)
        val second = RouteCoordinate(latitude = 1.0, longitude = 2.0)

        val (order, sequence) = planRouteSequence(
            null,
            listOf("FIRST01" to first, "SECOND1" to second),
        )

        // Matches the web planner: origin is stops[0], which is then also
        // picked first as the nearest remaining stop (distance zero).
        assertEquals(first, sequence.first())
        assertEquals(first, sequence[1])
        assertEquals(listOf("FIRST01", "SECOND1"), order)
        assertEquals(3, sequence.size)
    }

    @Test
    fun `empty stops produce an empty plan`() {
        val (order, sequence) = planRouteSequence(RouteCoordinate(0.0, 0.0), emptyList())
        assertTrue(order.isEmpty())
        assertTrue(sequence.isEmpty())
    }

    @Test
    fun `coordinate parsing rejects blanks zeros and out of range values`() {
        assertEquals(
            RouteCoordinate(-6.2, 106.8),
            parseCoordinate(" -6.2 ", "106.8"),
        )
        assertNull(parseCoordinate("", "106.8"))
        assertNull(parseCoordinate(null, "106.8"))
        assertNull(parseCoordinate("0", "106.8"))
        assertNull(parseCoordinate("-6.2", "0"))
        assertNull(parseCoordinate("-91", "106.8"))
        assertNull(parseCoordinate("-6.2", "181"))
        assertNull(parseCoordinate("NaN", "106.8"))
        assertNull(
            parseCustomerCoordinate(
                CustomerEntity(id = "CUST001", name = "Ani", address = "Street"),
            ),
        )
        assertEquals(
            RouteCoordinate(latitude = -6.2, longitude = 106.8),
            parseCustomerCoordinate(
                CustomerEntity(
                    id = "CUST001",
                    name = "Ani",
                    address = "Street",
                    latitude = "-6.2",
                    longitude = "106.8",
                ),
            ),
        )
    }
}
