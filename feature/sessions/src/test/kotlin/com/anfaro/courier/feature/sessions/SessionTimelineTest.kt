package com.anfaro.courier.feature.sessions

import com.anfaro.courier.core.database.entity.CustomerEntity
import com.anfaro.courier.core.database.entity.IncomingEntity
import com.anfaro.courier.core.database.entity.SessionDeliveryEntity
import com.anfaro.courier.core.database.entity.SessionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionTimelineTest {

    private fun customer(id: String, lat: String?, lng: String?) = CustomerEntity(
        id = id,
        name = "Customer $id",
        latitude = lat,
        longitude = lng,
    )

    private fun delivery(
        id: String,
        incomingId: String,
        customerId: String,
        statusAt: Long?,
        createdAt: Long = 0L,
        status: String = "delivered",
    ) = SessionDeliveryEntity(
        id = id,
        sessionId = "SESS001",
        incomingId = incomingId,
        customerId = customerId,
        packages = "1",
        status = status,
        statusAt = statusAt,
        createdAt = createdAt,
    )

    private fun detail(): SessionDetailUiState {
        val incoming1 = IncomingEntity(
            id = "INC0001", sessionId = "SESS001", time = 1_000_000L, packages = "2", createdAt = 1_000_000L,
        )
        val incoming2 = IncomingEntity(
            id = "INC0002", sessionId = "SESS001", time = 2_000_000L, packages = "2", createdAt = 2_000_000L,
        )
        val summary1 = IncomingSummary(incoming1, 2, 2, deliveryCount = 2)
        val summary2 = IncomingSummary(incoming2, 2, 1, pendingPackages = 1, deliveryCount = 2)
        val items1 = listOf(
            DeliveryItem(delivery("DELV001", "INC0001", "CUST001", 1_300_000L), "A", "Addr 1"),
            DeliveryItem(delivery("DELV002", "INC0001", "CUST002", 1_600_000L), "B", "Addr 2"),
        )
        val items2 = listOf(
            DeliveryItem(delivery("DELV003", "INC0002", "CUST003", 2_300_000L), "C", "Addr 3"),
            DeliveryItem(
                delivery("DELV004", "INC0002", "CUST001", null, createdAt = 2_100_000L, status = "pending"),
                "A", "Addr 1",
            ),
        )
        return SessionDetailUiState(
            session = SessionEntity(id = "SESS001", userId = "USER001", date = "2026-12-25", createdAt = 900_000L),
            incomings = listOf(summary1, summary2),
            deliveriesByIncoming = mapOf("INC0001" to items1, "INC0002" to items2),
            customers = listOf(
                customer("CUST001", "0.0", "0.0"),
                customer("CUST002", "0.0", "0.01"),
                customer("CUST003", null, null),
            ),
        )
    }

    @Test
    fun ordersIncomingNodesAndRecordedStopsChronologically() {
        val data = buildSessionTimeline(detail())
        val kinds = data.rows.map { row ->
            when (row) {
                is TimelineRow.IncomingNode -> "I${row.order + 1}"
                is TimelineRow.Stop -> row.stop.item.delivery.id
                TimelineRow.UnrecordedHeader -> "H"
            }
        }
        assertEquals(
            listOf("I1", "DELV001", "DELV002", "I2", "DELV003", "H", "DELV004"),
            kinds,
        )
        assertEquals(3, data.recordedStops)
        assertEquals(4, data.totalStops)
    }

    @Test
    fun legsCarryMinutesAndDistanceAndSkipMissingPins() {
        val data = buildSessionTimeline(detail())
        val stops = data.rows.filterIsInstance<TimelineRow.Stop>().map { it.stop }
        val byId = stops.associateBy { it.item.delivery.id }
        // 06:40-style gaps: 5 min then 0 at equator-scale coords.
        assertNull(byId.getValue("DELV001").legMinutes)
        assertEquals(5L, byId.getValue("DELV002").legMinutes)
        assertTrue(byId.getValue("DELV002").legKm!! > 1.0) // 0.01 deg lng at equator ~1.11 km
        assertEquals(11L, byId.getValue("DELV003").legMinutes) // (2300-1600)/60
        assertNull(byId.getValue("DELV003").legKm) // CUST003 has no pin
        assertNull(byId.getValue("DELV004").legMinutes)
        assertEquals(0, byId.getValue("DELV004").stopIndex)
    }

    @Test
    fun longestPauseMarkedOnlyAboveThreshold() {
        val data = buildSessionTimeline(detail())
        // Legs are 5m and ~11m: below the 20m threshold, nothing marked.
        assertNull(data.longestPauseMinutes)
        val stops = data.rows.filterIsInstance<TimelineRow.Stop>()
        assertTrue(stops.none { it.stop.isLongestPause })
    }


    private fun twoStopDetail(
        firstAt: Long,
        secondAt: Long,
        secondCustomerId: String = "CUST002",
        customers: List<CustomerEntity>,
    ): SessionDetailUiState {
        val incoming = IncomingEntity(
            id = "INC0001", sessionId = "SESS001", time = firstAt - 300_000L, packages = "2",
            createdAt = firstAt - 300_000L,
        )
        val summary = IncomingSummary(incoming, 2, 2, deliveryCount = 2)
        val items = listOf(
            DeliveryItem(delivery("DELV001", "INC0001", "CUST001", firstAt), "A", "Addr 1"),
            DeliveryItem(delivery("DELV002", "INC0001", secondCustomerId, secondAt), "B", "Addr 2"),
        )
        return SessionDetailUiState(
            session = SessionEntity(id = "SESS001", userId = "USER001", date = "2026-12-25", createdAt = firstAt - 600_000L),
            incomings = listOf(summary),
            deliveriesByIncoming = mapOf("INC0001" to items),
            customers = customers,
        )
    }

    private fun secondStop(detail: SessionDetailUiState): TimelineStopData =
        buildSessionTimeline(detail).rows.filterIsInstance<TimelineRow.Stop>()
            .map { it.stop }.single { it.item.delivery.id == "DELV002" }

    @Test
    fun gapOverTwoHoursIsLateRecord() {
        val t0 = 1_800_000L
        val stop = secondStop(
            twoStopDetail(
                t0, t0 + 121L * 60_000L,
                customers = listOf(customer("CUST001", "0.0", "0.0"), customer("CUST002", "0.0", "0.01")),
            ),
        )
        assertTrue(stop.isLateRecord)
        assertEquals(121L, stop.legMinutes)
    }

    @Test
    fun gapOfExactlyTwoHoursIsNotLateRecord() {
        val t0 = 1_800_000L
        val stop = secondStop(
            twoStopDetail(
                t0, t0 + 120L * 60_000L,
                customers = listOf(customer("CUST001", "0.0", "0.0"), customer("CUST002", "0.0", "0.01")),
            ),
        )
        assertTrue(!stop.isLateRecord)
    }

    @Test
    fun longGapIsLateRecordRegardlessOfDistance() {
        val t0 = 1_800_000L
        val stop = secondStop(
            twoStopDetail(
                t0, t0 + 180L * 60_000L,
                // ~55m away: distance no longer exempts the >2h rule.
                customers = listOf(customer("CUST001", "0.0", "0.0"), customer("CUST002", "0.0", "0.0005")),
            ),
        )
        assertTrue(stop.isLateRecord)
    }

    @Test
    fun missingPinShortGapIsNoLocationNotLateRecord() {
        val t0 = 1_800_000L
        val stop = secondStop(
            twoStopDetail(
                t0, t0 + 30_000L,
                customers = listOf(customer("CUST001", "0.0", "0.0"), customer("CUST002", null, null)),
            ),
        )
        assertTrue(stop.isNoLocation)
        assertTrue(!stop.isLateRecord)
    }

    @Test
    fun consecutiveSameCustomerStopsAreMarked() {
        val t0 = 1_800_000L
        val stop = secondStop(
            twoStopDetail(
                t0, t0 + 30_000L,
                secondCustomerId = "CUST001",
                customers = listOf(customer("CUST001", "0.0", "0.0")),
            ),
        )
        assertTrue(stop.isSameCustomer)
        assertTrue(!stop.isLateRecord)
    }

    @Test
    fun longLegsAreMarkedAsLongJump() {
        val t0 = 1_800_000L
        val stop = secondStop(
            twoStopDetail(
                t0, t0 + 600_000L,
                // ~6.7 km at the equator.
                customers = listOf(customer("CUST001", "0.0", "0.0"), customer("CUST002", "0.0", "0.06")),
            ),
        )
        assertTrue(stop.isLongJump)
        assertTrue(!stop.isLateRecord)
    }

    @Test
    fun distanceFormatsMetersBelowOneKm() {
        val locale = java.util.Locale.US
        assertEquals("≈350 m", formatTimelineDistance(0.35, locale))
        assertEquals("≈999 m", formatTimelineDistance(0.9994, locale))
        // Rounds up to 1000m -> falls through to km form.
        assertEquals("≈1.0 km", formatTimelineDistance(0.9996, locale))
        assertEquals("≈1.8 km", formatTimelineDistance(1.8, locale))
    }

    @Test
    fun haversineKnownDistance() {
        val km = haversineKm(0.0, 0.0, 0.0, 1.0)
        assertTrue(kotlin.math.abs(km - 111.195) < 0.01)
    }
    // -----------------------------------------------------------------
    // buildTimelineMapData (Map History)
    // -----------------------------------------------------------------

    private fun mapDetail(): SessionDetailUiState {
        val incoming = IncomingEntity(
            id = "INC0001", sessionId = "SESS001", time = 1_000_000L, packages = "5", createdAt = 1_000_000L,
        )
        val summary = IncomingSummary(incoming, 5, 4, deliveryCount = 5)
        val items = listOf(
            // 1: located
            DeliveryItem(delivery("DELV001", "INC0001", "CUST001", 1_300_000L), "A", "Addr 1"),
            // 2: placeholder (PLACEH0) recorded -> excluded, breaks line
            DeliveryItem(delivery("DELV002", "INC0001", "PLACEH0", 1_600_000L), "Placeholder", ""),
            // 3: located again right after the gap -> breakBefore
            DeliveryItem(delivery("DELV003", "INC0001", "CUST002", 1_900_000L), "B", "Addr 2"),
            // 4: same customer/coordinate as stop 1 (repeat visit)
            DeliveryItem(delivery("DELV004", "INC0001", "CUST001", 2_200_000L), "A", "Addr 1"),
            // unrecorded -> excluded
            DeliveryItem(
                delivery("DELV005", "INC0001", "CUST002", null, createdAt = 2_300_000L, status = "pending"),
                "B", "Addr 2",
            ),
        )
        return SessionDetailUiState(
            session = SessionEntity(id = "SESS001", userId = "USER001", date = "2026-12-25", createdAt = 900_000L),
            incomings = listOf(summary),
            deliveriesByIncoming = mapOf("INC0001" to items),
            customers = listOf(
                customer("CUST001", "-6.2000", "106.8000"),
                customer("CUST002", "-6.2100", "106.8100"),
                customer("PLACEH0", "-6.2050", "106.8050"),
            ),
        )
    }

    @Test
    fun mapDataKeepsLocatedRecordedStopsInOrderAndBreaksAtGaps() {
        val data = buildTimelineMapData(mapDetail(), "25-12-2026")
        assertEquals(listOf(1, 3, 4), data.stops.map { it.stopIndex })
        assertEquals(3, data.locatedStops)
        assertEquals(4, data.recordedStops)
        assertEquals("SESS001", data.sessionId)
        assertEquals("25-12-2026", data.sessionDateLabel)
        // First stop connects to nothing; stop 3 follows the placeholder
        // gap so the road line must break before it; stop 4 connects.
        assertTrue(!data.stops[0].breakBefore)
        assertTrue(data.stops[1].breakBefore)
        assertTrue(!data.stops[2].breakBefore)
        assertEquals("CUST001", data.stops[2].customerId)
        // One measurable leg (stop 3 -> 4, ~1.57 km) feeds the label.
        assertEquals("\u22481.6 km", data.totalDistanceLabel)
    }

    @Test
    fun mapDataExcludesInvalidPins() {
        val base = mapDetail()
        val detail = base.copy(
            customers = base.customers.map {
                when (it.id) {
                    "CUST001" -> it.copy(latitude = "0.0", longitude = "0.0")
                    else -> it
                }
            },
        )
        val data = buildTimelineMapData(detail, "")
        // CUST001 stops (1 and 4) drop out as 0,0 is not a usable pin.
        assertEquals(listOf(3), data.stops.map { it.stopIndex })
    }
}
