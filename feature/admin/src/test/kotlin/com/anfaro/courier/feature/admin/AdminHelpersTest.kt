package com.anfaro.courier.feature.admin

import com.anfaro.courier.core.data.repository.backupTableRows
import com.anfaro.courier.core.network.model.AdminUserDto
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminHelpersTest {

    @Test
    fun soleSuperAdminIsProtected() {
        val users = listOf(
            AdminUserDto(id = "ADMIN01", role = "superadmin"),
            AdminUserDto(id = "COUR001", role = "courier"),
        )
        assertTrue(isSoleSuperAdmin(users, "ADMIN01"))
        assertTrue(!isSoleSuperAdmin(users, "COUR001"))
        assertTrue(!isSoleSuperAdmin(users, "NOPE001"))
    }

    @Test
    fun secondSuperAdminLiftsProtection() {
        val users = listOf(
            AdminUserDto(id = "ADMIN01", role = "superadmin"),
            AdminUserDto(id = "ADMIN02", role = "superadmin"),
        )
        assertTrue(!isSoleSuperAdmin(users, "ADMIN01"))
    }

    @Test
    fun backupTableRowsExtractsOnlyObjects() {
        val data = JsonObject(
            mapOf(
                "customers" to JsonArray(
                    listOf(
                        JsonObject(mapOf("id" to JsonPrimitive("CUST001"))),
                        JsonPrimitive("junk"),
                    ),
                ),
            ),
        )
        assertEquals(1, backupTableRows(data, "customers")?.size)
        assertNull(backupTableRows(data, "sessions"))
    }
}
