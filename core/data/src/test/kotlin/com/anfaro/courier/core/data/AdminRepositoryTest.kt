package com.anfaro.courier.core.data

import com.anfaro.courier.core.data.repository.customersCsvToRows
import com.anfaro.courier.core.data.repository.inspectBackupBytes
import com.anfaro.courier.core.data.repository.parseCsv
import com.anfaro.courier.core.data.repository.rowsToCsv
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

class AdminRepositoryTest {
    @Test
    fun `csv parser handles quoted commas quotes and CRLF`() {
        val rows = parseCsv("name,address\r\n\"Ani, S.\",\"Street \"\"1\"\"\"\r\nBudi,Street 2\r\n")
        assertEquals(3, rows.size)
        assertEquals("Ani, S.", rows[1][0])
        assertEquals("Street \"1\"", rows[1][1])
        assertEquals("Budi", rows[2][0])
        assertEquals("Street 2", rows[2][1])
    }

    @Test
    fun `customers csv converts to json rows and validates headers`() {
        val result = customersCsvToRows("name,address,phoneNumber\nAni,\"Street, 1\",0812\nBudi,Street 2,\n")
        val rows = result.getOrThrow()
        assertEquals(2, rows.size)
        assertEquals("Ani", rows[0]["name"]?.toString()?.trim('"'))
        assertEquals("Street, 1", rows[0]["address"]?.toString()?.trim('"'))
        assertEquals("0812", rows[0]["phoneNumber"]?.toString()?.trim('"'))

        val missing = customersCsvToRows("phoneNumber\n0812\n")
        assertTrue(missing.isFailure)

        val headerOnly = customersCsvToRows("name,address\n")
        assertTrue(headerOnly.isFailure)
    }

    @Test
    fun `rows to csv quotes fields with commas and quotes`() {
        val rows = listOf(
            buildJsonObject {
                put("name", "Ani, S.")
                put("address", "Street \"1\"")
                put("notes", kotlinx.serialization.json.JsonNull)
            },
        )
        val csv = rowsToCsv(rows)
        assertEquals("name,address,notes\n\"Ani, S.\",\"Street \"\"1\"\"\",", csv)
    }

    @Test
    fun `backup inspection accepts plain json and gzip`() {
        val json = """{"version":1,"data":{"users":[{"id":"USER001"}],"customers":[{"id":"C1"},{"id":"C2"}]}}"""
        val plain = inspectBackupBytes(json.toByteArray()).getOrThrow()
        assertEquals(mapOf("users" to 1, "customers" to 2), plain.tableCounts)
        assertEquals(3, plain.totalRows)

        val gzipped = ByteArrayOutputStream().use { out ->
            GZIPOutputStream(out).use { it.write(json.toByteArray()) }
            out.toByteArray()
        }
        val decoded = inspectBackupBytes(gzipped).getOrThrow()
        assertEquals(plain.tableCounts, decoded.tableCounts)
        assertEquals(
            (Json.parseToJsonElement(json) as JsonObject)["data"],
            decoded.data,
        )
    }

    @Test
    fun `backup inspection rejects missing data field`() {
        val result = inspectBackupBytes("""{"version":1}""".toByteArray())
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("missing .data"))
    }
}
