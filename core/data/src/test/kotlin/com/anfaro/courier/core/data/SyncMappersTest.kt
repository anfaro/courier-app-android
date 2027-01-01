package com.anfaro.courier.core.data

import com.anfaro.courier.core.data.sync.clusterFromJson
import com.anfaro.courier.core.data.sync.customerClusterFromJson
import com.anfaro.courier.core.data.sync.customerFromJson
import com.anfaro.courier.core.data.sync.mergeCustomerPayload
import com.anfaro.courier.core.database.entity.CustomerEntity
import com.anfaro.courier.core.data.sync.customerVisitFromJson
import com.anfaro.courier.core.data.sync.incomingFromJson
import com.anfaro.courier.core.data.sync.parseIsoMillis
import com.anfaro.courier.core.data.sync.profileFromJson
import com.anfaro.courier.core.data.sync.savedRouteFromJson
import com.anfaro.courier.core.data.sync.sessionDeliveryFromJson
import com.anfaro.courier.core.data.sync.sessionFromJson
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class SyncMappersTest {
    private fun jsonObject(raw: String) = Json.parseToJsonElement(raw).jsonObject

    @Test
    fun `merge preserves absent fields from existing customer`() {
        val existing = CustomerEntity(
            id = "CUST001",
            name = "Ani",
            phoneNumber = "0812",
            address = "Street 1",
            latitude = "-6.2",
            longitude = "106.8",
            housePictureUrl = "https://img/1.jpg",
            housePicturesJson = "[\"https://img/1.jpg\"]",
            landmark = "Near mosque",
            serverVersion = 3,
        )
        val partial = jsonObject("""{"id":"CUST001","name":"Ani Updated","version":4}""")
        val parsed = customerFromJson(partial)!!
        val merged = mergeCustomerPayload(existing, parsed, partial)
        assertEquals("Ani Updated", merged.name)
        assertEquals("0812", merged.phoneNumber)
        assertEquals("Street 1", merged.address)
        assertEquals("-6.2", merged.latitude)
        assertEquals("https://img/1.jpg", merged.housePictureUrl)
        assertEquals("[\"https://img/1.jpg\"]", merged.housePicturesJson)
        assertEquals("Near mosque", merged.landmark)
        assertEquals(4, merged.serverVersion)

        val cleared = jsonObject("""{"id":"CUST001","name":"Ani","housePictures":[],"version":5}""")
        val mergedCleared = mergeCustomerPayload(existing, customerFromJson(cleared)!!, cleared)
        assertEquals("[]", mergedCleared.housePicturesJson)
        assertNull(mergedCleared.housePictureUrl)
    }

    @Test
    fun `parses customer with nested pictures and ISO timestamps`() {
        val customer = customerFromJson(
            jsonObject(
                """
                {
                  "id":"CUST001",
                  "name":"Ani",
                  "phoneNumber":"0812",
                  "address":"Street 1",
                  "latitude":"-6.2",
                  "longitude":"106.8",
                  "housePictureUrl":"https://img/1.jpg",
                  "housePictures":["https://img/1.jpg","https://img/2.jpg"],
                  "validHousePictureUrl":true,
                  "landmark":"Near mosque",
                  "accessInfo":"Gate 2",
                  "notes":"Call first",
                  "shareToken":"tok",
                  "shareTokenExpiresAt":"2026-02-01T00:00:00.000Z",
                  "createdAt":"2026-01-01T00:00:00.000Z",
                  "updatedAt":"2026-01-02T00:00:00.000Z",
                  "version":4
                }
                """.trimIndent(),
            ),
        )!!
        assertEquals("CUST001", customer.id)
        assertEquals("Ani", customer.name)
        assertEquals("0812", customer.phoneNumber)
        assertEquals("-6.2", customer.latitude)
        assertEquals("106.8", customer.longitude)
        assertEquals("""["https://img/1.jpg","https://img/2.jpg"]""", customer.housePicturesJson)
        assertEquals(true, customer.validHousePictureUrl)
        assertEquals("tok", customer.shareToken)
        assertEquals(Instant.parse("2026-02-01T00:00:00.000Z").toEpochMilli(), customer.shareTokenExpiresAt)
        assertEquals(Instant.parse("2026-01-01T00:00:00.000Z").toEpochMilli(), customer.createdAt)
        assertEquals(4, customer.serverVersion)
    }

    @Test
    fun `customer mapper handles missing optional fields and rejects missing required keys`() {
        val minimal = customerFromJson(jsonObject("""{"id":"CUST001","name":"Ani"}"""))!!
        assertEquals("normal", minimal.kind)
        val backfill = customerFromJson(
            jsonObject("""{"id":"BKFUNK1","name":"[SCAN TIDAK DIKETAHUI]","kind":"backfill_unknown"}"""),
        )!!
        assertEquals("backfill_unknown", backfill.kind)
        val bogus = customerFromJson(
            jsonObject("""{"id":"CUST002","name":"X","kind":"whatever"}"""),
        )!!
        assertEquals("normal", bogus.kind)
        assertEquals("", minimal.address)
        assertNull(minimal.phoneNumber)
        assertNull(minimal.housePicturesJson)
        assertNull(minimalValidPicture(minimal.validHousePictureUrl))
        assertNull(customerFromJson(jsonObject("""{"name":"Ani"}""")))
        assertNull(customerFromJson(jsonObject("""{"id":"CUST001"}""")))
    }

    private fun minimalValidPicture(value: Boolean?): Boolean? = value

    @Test
    fun `parses cluster and customer cluster link fallback`() {
        val cluster = clusterFromJson(
            jsonObject("""{"id":"CLUS001","name":"North","notes":"n","createdAt":"2026-01-01T00:00:00.000Z","version":2}"""),
        )!!
        assertEquals("CLUS001", cluster.id)
        assertEquals("North", cluster.name)
        assertEquals(2, cluster.serverVersion)

        val fallback = customerClusterFromJson(null, "CUST001:CLUS001")!!
        assertEquals("CUST001", fallback.customerId)
        assertEquals("CLUS001", fallback.clusterId)
        assertEquals(0, fallback.serverVersion)

        val data = customerClusterFromJson(
            jsonObject("""{"customerId":"CUST002","clusterId":"CLUS002","version":3}"""),
            "IGNORED:VALUE",
        )!!
        assertEquals("CUST002", data.customerId)
        assertEquals("CLUS002", data.clusterId)
        assertEquals(3, data.serverVersion)
        assertNull(customerClusterFromJson(null, "invalid"))
    }

    @Test
    fun `parses visit session incoming delivery saved route and profile`() {
        val visit = customerVisitFromJson(
            jsonObject(
                """{"id":"VIS0001","customerId":"CUST001","userId":"USER001","userName":"Alice","visitedAt":"2026-01-01T00:00:00.000Z","checkedOutAt":"2026-01-01T01:00:00.000Z","notes":"done","version":2}""",
            ),
        )!!
        assertEquals("VIS0001", visit.id)
        assertEquals("CUST001", visit.customerId)
        assertEquals("Alice", visit.userName)
        assertEquals(2, visit.serverVersion)
        assertEquals(3600_000L, visit.checkedOutAt!! - visit.visitedAt)

        val session = sessionFromJson(
            jsonObject("""{"id":"SESS001","userId":"USER001","date":"2026-02-01","totalPackages":"5","deliveredPackages":"2","finalized":true,"version":3}"""),
        )!!
        assertEquals("5", session.totalPackages)
        assertEquals("2", session.deliveredPackages)
        assertTrue(session.finalized)
        assertEquals(3, session.serverVersion)

        val incoming = incomingFromJson(
            jsonObject("""{"id":"INC0001","sessionId":"SESS001","time":"2026-02-01T02:00:00.000Z","packages":"5","version":1}"""),
        )!!
        assertEquals(Instant.parse("2026-02-01T02:00:00.000Z").toEpochMilli(), incoming.time)
        assertEquals("5", incoming.packages)

        val delivery = sessionDeliveryFromJson(
            jsonObject("""{"id":"DEL0001","sessionId":"SESS001","incomingId":"INC0001","customerId":"CUST001","packages":"2","status":"delivered","version":2}"""),
        )!!
        assertEquals("delivered", delivery.status)
        assertEquals("2", delivery.packages)

        val route = savedRouteFromJson(
            jsonObject("""{"id":"ROUT001","userId":"USER001","name":"Morning","customerIds":["CUST001","CUST002"],"startLat":"-6.1","startLng":"106.1","version":1}"""),
        )!!
        assertEquals("""["CUST001","CUST002"]""", route.customerIdsJson)
        assertEquals("-6.1", route.startLat)

        val profile = profileFromJson(
            jsonObject("""{"id":"USER001","name":"Alice","email":"a@example.com","role":"dispatcher","rate":2000,"targetSystem":false,"getGeocode":true,"version":5}"""),
        )!!
        assertEquals("Alice", profile.name)
        assertEquals(2000, profile.rate)
        assertFalse(profile.targetSystem)
        assertEquals(5, profile.serverVersion)

        val defaults = profileFromJson(
            jsonObject("""{"id":"USER001","name":"Bob","email":"b@example.com"}"""),
        )!!
        assertEquals("courier", defaults.role)
        assertEquals(1500, defaults.rate)
        assertTrue(defaults.targetSystem)
        assertTrue(defaults.getGeocode)
    }

    @Test
    fun `parseIsoMillis handles ISO offset and invalid input`() {
        assertEquals(
            Instant.parse("2026-02-01T00:00:00.000Z").toEpochMilli(),
            parseIsoMillis("2026-02-01T00:00:00.000Z"),
        )
        assertEquals(
            Instant.parse("2026-02-01T00:00:00.000Z").toEpochMilli(),
            parseIsoMillis("2026-02-01T07:00:00+07:00"),
        )
        assertNull(parseIsoMillis(null))
        assertNull(parseIsoMillis(""))
        assertNull(parseIsoMillis("not-a-date"))
    }
}
