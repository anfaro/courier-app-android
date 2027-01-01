package com.anfaro.courier.core.data

import com.anfaro.courier.core.data.sync.MutationPayloads
import com.anfaro.courier.core.data.sync.housePhotoUrls
import com.anfaro.courier.core.data.sync.sanitizePhotoUrls
import com.anfaro.courier.core.database.entity.ClusterEntity
import com.anfaro.courier.core.database.entity.CustomerEntity
import com.anfaro.courier.core.database.entity.CustomerVisitEntity
import com.anfaro.courier.core.database.entity.IncomingEntity
import com.anfaro.courier.core.database.entity.SavedRouteEntity
import com.anfaro.courier.core.database.entity.SessionDeliveryEntity
import com.anfaro.courier.core.database.entity.SessionEntity
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class MutationPayloadsTest {
    @Test
    fun `customer payload includes fields, nullables and distinct cluster ids`() {
        val payload = MutationPayloads.customer(
            entity = CustomerEntity(
                id = "CUST001",
                name = "Ani",
                phoneNumber = null,
                address = "Street 1",
                landmark = "Mosque",
                notes = null,
            ),
            clusterIds = listOf("CLUS001", "CLUS002", "CLUS001"),
        )

        assertEquals("CUST001", payload["id"]?.jsonPrimitive?.contentOrNull)
        assertEquals("Ani", payload["name"]?.jsonPrimitive?.contentOrNull)
        assertEquals("normal", payload["kind"]?.jsonPrimitive?.contentOrNull)
        assertEquals("Street 1", payload["address"]?.jsonPrimitive?.contentOrNull)
        assertEquals("Mosque", payload["landmark"]?.jsonPrimitive?.contentOrNull)
        assertTrue(payload["phoneNumber"] is JsonNull)
        assertTrue(payload["notes"] is JsonNull)
        assertNull(payload["accessInfo"]?.let { if (it is JsonNull) null else it.jsonPrimitive?.contentOrNull })
        val clusterIds = payload["clusterIds"]!!.jsonArray.map { it.jsonPrimitive.content }
        assertEquals(listOf("CLUS001", "CLUS002"), clusterIds)
        assertTrue(payload["housePictureUrl"] is JsonNull)
        assertEquals(emptyList<String>(), payload["housePictures"]!!.jsonArray.map { it.jsonPrimitive.content })
    }

    @Test
    fun `customer payload includes house pictures and primary url fallback`() {
        val withPhotos = MutationPayloads.customer(
            entity = CustomerEntity(
                id = "CUST001",
                name = "Ani",
                address = "Street 1",
                housePictureUrl = null,
                housePicturesJson = "[\"https://cdn.example.com/a.webp\",\"https://cdn.example.com/b.webp\"]",
            ),
            clusterIds = emptyList(),
        )
        assertEquals(
            "https://cdn.example.com/a.webp",
            withPhotos["housePictureUrl"]?.jsonPrimitive?.contentOrNull,
        )
        assertEquals(
            listOf("https://cdn.example.com/a.webp", "https://cdn.example.com/b.webp"),
            withPhotos["housePictures"]!!.jsonArray.map { it.jsonPrimitive.content },
        )

        val primaryOnly = CustomerEntity(
            id = "CUST002",
            name = "Budi",
            address = "Street 2",
            housePictureUrl = "https://cdn.example.com/only.webp",
            housePicturesJson = null,
        )
        assertEquals(listOf("https://cdn.example.com/only.webp"), housePhotoUrls(primaryOnly))
        assertEquals(
            listOf("https://cdn.example.com/only.webp"),
            MutationPayloads.customer(primaryOnly, emptyList())["housePictures"]!!
                .jsonArray.map { it.jsonPrimitive.content },
        )
    }

    @Test
    fun `sanitizePhotoUrls keeps http urls trimmed and distinct`() {
        assertEquals(
            listOf("https://cdn.example.com/a.webp", "http://cdn.example.com/b.webp"),
            sanitizePhotoUrls(
                listOf(
                    " https://cdn.example.com/a.webp ",
                    "",
                    "ftp://cdn.example.com/x.webp",
                    "https://cdn.example.com/a.webp",
                    "http://cdn.example.com/b.webp",
                ),
            ),
        )
    }

    @Test
    fun `cluster payload serializes notes or null`() {
        val payload = MutationPayloads.cluster(
            ClusterEntity(id = "CLUS001", name = "North", notes = null),
        )
        assertEquals("CLUS001", payload["id"]?.jsonPrimitive?.contentOrNull)
        assertEquals("North", payload["name"]?.jsonPrimitive?.contentOrNull)
        assertTrue(payload["notes"] is JsonNull)

        val withNotes = MutationPayloads.cluster(
            ClusterEntity(id = "CLUS001", name = "North", notes = "Area A"),
        )
        assertEquals("Area A", withNotes["notes"]?.jsonPrimitive?.contentOrNull)
    }

    @Test
    fun `profile payload contains editable settings`() {
        val payload = MutationPayloads.profile(
            name = "Alice",
            rate = 2500,
            targetSystem = false,
            getGeocode = true,
        )
        assertEquals("Alice", payload["name"]?.jsonPrimitive?.contentOrNull)
        assertEquals(2500, payload["rate"]?.jsonPrimitive?.intOrNull)
        assertEquals(false, payload["targetSystem"]?.jsonPrimitive?.booleanOrNull)
        assertEquals(true, payload["getGeocode"]?.jsonPrimitive?.booleanOrNull)
    }

    @Test
    fun `session payload omits server derived totals`() {
        val payload = MutationPayloads.session(
            SessionEntity(
                id = "SESS001",
                userId = "USER001",
                date = "2026-02-01",
                totalPackages = "9",
                deliveredPackages = "4",
                finalized = true,
            ),
        )
        assertEquals("SESS001", payload["id"]?.jsonPrimitive?.contentOrNull)
        assertEquals("2026-02-01", payload["date"]?.jsonPrimitive?.contentOrNull)
        assertEquals(true, payload["finalized"]?.jsonPrimitive?.booleanOrNull)
        assertNull(payload["totalPackages"])
        assertNull(payload["deliveredPackages"])
    }

    @Test
    fun `incoming payload serializes time as iso instant and packages`() {
        val millis = Instant.parse("2026-02-01T02:30:00.000Z").toEpochMilli()
        val payload = MutationPayloads.incoming(
            IncomingEntity(
                id = "INC0001",
                sessionId = "SESS001",
                time = millis,
                packages = "5",
            ),
        )
        assertEquals("INC0001", payload["id"]?.jsonPrimitive?.contentOrNull)
        assertEquals("SESS001", payload["sessionId"]?.jsonPrimitive?.contentOrNull)
        assertEquals("2026-02-01T02:30:00Z", payload["time"]?.jsonPrimitive?.contentOrNull)
        assertEquals("5", payload["packages"]?.jsonPrimitive?.contentOrNull)
    }

    @Test
    fun `session delivery payload includes references packages and status`() {
        val payload = MutationPayloads.sessionDelivery(
            SessionDeliveryEntity(
                id = "DEL0001",
                sessionId = "SESS001",
                incomingId = "INC0001",
                customerId = "CUST001",
                packages = "2",
                status = "delivered",
            ),
        )
        assertEquals("DEL0001", payload["id"]?.jsonPrimitive?.contentOrNull)
        assertEquals("SESS001", payload["sessionId"]?.jsonPrimitive?.contentOrNull)
        assertEquals("INC0001", payload["incomingId"]?.jsonPrimitive?.contentOrNull)
        assertEquals("CUST001", payload["customerId"]?.jsonPrimitive?.contentOrNull)
        assertEquals("2", payload["packages"]?.jsonPrimitive?.contentOrNull)
        assertEquals("delivered", payload["status"]?.jsonPrimitive?.contentOrNull)
    }

    @Test
    fun `withStringField replaces and adds fields`() {
        val original = buildJsonObject {
            put("id", "PLACEH0")
            put("address", "")
        }
        val patched = MutationPayloads.withStringField(original, "address", "Unassigned packages")
        assertEquals("Unassigned packages", patched["address"]?.jsonPrimitive?.contentOrNull)
        assertEquals("PLACEH0", patched["id"]?.jsonPrimitive?.contentOrNull)
        assertEquals("", original["address"]?.jsonPrimitive?.contentOrNull)
    }

    @Test
    fun `session delivery payload includes geocode only when provided`() {
        val entity = SessionDeliveryEntity(
            id = "DEL0002",
            sessionId = "SESS001",
            incomingId = "INC0001",
            customerId = "CUST001",
            packages = "1",
            status = "delivered",
        )
        val withoutGeo = MutationPayloads.sessionDelivery(entity)
        assertEquals(null, withoutGeo["latitude"])
        assertEquals(null, withoutGeo["longitude"])

        val withGeo = MutationPayloads.sessionDelivery(entity, "-6.208800", "106.845600")
        assertEquals("-6.208800", withGeo["latitude"]?.jsonPrimitive?.contentOrNull)
        assertEquals("106.845600", withGeo["longitude"]?.jsonPrimitive?.contentOrNull)
    }

    @Test
    fun `customer visit payload serializes timestamps, notes and nullable checkout`() {
        val visitedAt = Instant.parse("2026-02-01T02:30:00.000Z").toEpochMilli()
        val active = MutationPayloads.customerVisit(
            CustomerVisitEntity(
                id = "VIS0001",
                customerId = "CUST001",
                visitedAt = visitedAt,
                checkedOutAt = null,
                notes = null,
            ),
        )
        assertEquals("VIS0001", active["id"]?.jsonPrimitive?.contentOrNull)
        assertEquals("CUST001", active["customerId"]?.jsonPrimitive?.contentOrNull)
        assertEquals("2026-02-01T02:30:00Z", active["visitedAt"]?.jsonPrimitive?.contentOrNull)
        assertTrue(active["notes"] is JsonNull)
        assertTrue(active["checkedOutAt"] is JsonNull)

        val checkedOutAt = Instant.parse("2026-02-01T03:00:00.000Z").toEpochMilli()
        val completed = MutationPayloads.customerVisit(
            CustomerVisitEntity(
                id = "VIS0001",
                customerId = "CUST001",
                visitedAt = visitedAt,
                checkedOutAt = checkedOutAt,
                notes = "Left parcel",
            ),
        )
        assertEquals("2026-02-01T03:00:00Z", completed["checkedOutAt"]?.jsonPrimitive?.contentOrNull)
        assertEquals("Left parcel", completed["notes"]?.jsonPrimitive?.contentOrNull)
    }

    @Test
    fun `saved route payload serializes distinct customer ids and coordinates`() {
        val payload = MutationPayloads.savedRoute(
            entity = SavedRouteEntity(
                id = "ROUTE01",
                userId = "USER001",
                name = "Morning route",
                customerIdsJson = "[]",
                startLat = "-6.2",
                startLng = "106.8",
                endLat = null,
                endLng = null,
            ),
            customerIds = listOf("CUST001", "CUST002", "CUST001"),
        )
        assertEquals("ROUTE01", payload["id"]?.jsonPrimitive?.contentOrNull)
        assertEquals("Morning route", payload["name"]?.jsonPrimitive?.contentOrNull)
        val ids = payload["customerIds"]!!.jsonArray.map { it.jsonPrimitive.content }
        assertEquals(listOf("CUST001", "CUST002"), ids)
        assertEquals("-6.2", payload["startLat"]?.jsonPrimitive?.contentOrNull)
        assertEquals("106.8", payload["startLng"]?.jsonPrimitive?.contentOrNull)
        assertTrue(payload["endLat"] is JsonNull)
        assertTrue(payload["endLng"] is JsonNull)
    }

    @Test
    fun `delete payload carries entity id`() {
        val payload = MutationPayloads.deleteById("CUST001")
        assertEquals("CUST001", payload["id"]?.jsonPrimitive?.contentOrNull)
    }
}
