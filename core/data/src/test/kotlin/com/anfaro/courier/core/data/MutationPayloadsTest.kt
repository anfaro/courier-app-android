package com.anfaro.courier.core.data

import com.anfaro.courier.core.data.sync.MutationPayloads
import com.anfaro.courier.core.database.entity.ClusterEntity
import com.anfaro.courier.core.database.entity.CustomerEntity
import com.anfaro.courier.core.database.entity.IncomingEntity
import com.anfaro.courier.core.database.entity.SessionDeliveryEntity
import com.anfaro.courier.core.database.entity.SessionEntity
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
        assertEquals("Street 1", payload["address"]?.jsonPrimitive?.contentOrNull)
        assertEquals("Mosque", payload["landmark"]?.jsonPrimitive?.contentOrNull)
        assertTrue(payload["phoneNumber"] is JsonNull)
        assertTrue(payload["notes"] is JsonNull)
        assertNull(payload["accessInfo"]?.let { if (it is JsonNull) null else it.jsonPrimitive?.contentOrNull })
        val clusterIds = payload["clusterIds"]!!.jsonArray.map { it.jsonPrimitive.content }
        assertEquals(listOf("CLUS001", "CLUS002"), clusterIds)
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
    fun `delete payload carries entity id`() {
        val payload = MutationPayloads.deleteById("CUST001")
        assertEquals("CUST001", payload["id"]?.jsonPrimitive?.contentOrNull)
    }
}
