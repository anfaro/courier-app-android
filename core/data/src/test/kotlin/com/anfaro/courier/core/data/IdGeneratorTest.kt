package com.anfaro.courier.core.data

import com.anfaro.courier.core.data.util.IdGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IdGeneratorTest {
    @Test
    fun generatesSevenCharacterIdsInBackendAlphabet() {
        repeat(500) {
            val id = IdGenerator.newId()
            assertEquals(7, id.length)
            assertTrue(id.all { it in IdGenerator.ALPHABET })
        }
    }

    @Test
    fun generatedIdsAreUnique() {
        val ids = List(1000) { IdGenerator.newId() }
        assertEquals(ids.size, ids.toSet().size)
    }
}
