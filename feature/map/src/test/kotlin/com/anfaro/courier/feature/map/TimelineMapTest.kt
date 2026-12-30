package com.anfaro.courier.feature.map

import com.anfaro.courier.core.data.model.TimelineMapData
import com.anfaro.courier.core.data.model.TimelineMapStop
import com.anfaro.courier.core.network.RouteCoordinate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineMapTest {

    private fun stop(
        index: Int,
        lat: Double,
        lng: Double,
        customerId: String = "CUST$index",
        breakBefore: Boolean = false,
    ) = TimelineMapStop(
        stopIndex = index,
        customerId = customerId,
        customerName = "Customer $customerId",
        latitude = lat,
        longitude = lng,
        status = "delivered",
        statusAt = 1_000_000L + index * 60_000L,
        packages = 1,
        legMinutes = null,
        legKm = null,
        breakBefore = breakBefore,
    )

    private fun coord(lat: Double, lng: Double) = RouteCoordinate(lat, lng)

    @Test
    fun roadSegmentsSkipFailedLegsAndKeepOrder() {
        val leg0 = listOf(coord(0.0, 0.0), coord(0.5, 0.5))
        val leg2 = listOf(coord(1.0, 1.0), coord(1.5, 1.5))
        // Leg 1 missing (no road) -> cut; results arrive out of order.
        val segments = buildRoadSegments(mapOf(2 to leg2, 0 to leg0))
        assertEquals(listOf(leg0, leg2), segments)
    }

    @Test
    fun roadSegmentsDropDegenerateGeometry() {
        assertTrue(buildRoadSegments(mapOf(0 to listOf(coord(0.0, 0.0)))).isEmpty())
        assertTrue(buildRoadSegments(emptyMap()).isEmpty())
    }

    @Test
    fun legsSkipBreakBeforeStops() {
        val data = TimelineMapData(
            sessionId = "S1",
            sessionDateLabel = "25-12-2026",
            stops = listOf(
                stop(1, -6.20, 106.80),
                stop(2, -6.21, 106.81, breakBefore = true),
                stop(3, -6.22, 106.82),
            ),
            locatedStops = 3,
            recordedStops = 3,
        )
        val legs = timelineMapLegs(data)
        // Only 2->3 is road-connected; 1->2 is cut at the gap.
        assertEquals(1, legs.size)
        assertEquals(coord(-6.21, 106.81), legs[0].first)
        assertEquals(coord(-6.22, 106.82), legs[0].second)
    }

    @Test
    fun historyPinsAggregateSameCoordinateStops() {
        val data = TimelineMapData(
            sessionId = "S1",
            sessionDateLabel = "",
            stops = listOf(
                stop(1, -6.20, 106.80, customerId = "CUSTA"),
                stop(2, -6.21, 106.81, customerId = "CUSTB"),
                stop(3, -6.20, 106.80, customerId = "CUSTA"),
            ),
            locatedStops = 3,
            recordedStops = 3,
        )
        val pins = timelineHistoryPins(data)
        assertEquals(2, pins.size)
        assertEquals("1", pins[0].label)
        assertEquals(listOf(1, 3), pins[0].stops.map { it.stopIndex })
        assertEquals("2", pins[1].label)
    }
}
