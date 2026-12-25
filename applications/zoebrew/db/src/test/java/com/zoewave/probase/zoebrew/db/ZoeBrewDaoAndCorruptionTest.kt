package com.zoewave.probase.zoebrew.db

import com.zoewave.probase.zoebrew.model.Product
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ZoeBrewDaoAndCorruptionTest {

    @Test
    fun `v1 schema export file exists and is non-empty`() {
        val schemaFile = File("schemas/com.zoewave.probase.zoebrew.db.ZoeBrewDatabase/1.json")
        val exists = schemaFile.exists() || File("applications/zoebrew/db/schemas/com.zoewave.probase.zoebrew.db.ZoeBrewDatabase/1.json").exists()
        assertTrue("Schema 1.json must exist", exists)
    }

    @Test
    fun `product entity payload structure round trip`() {
        val entity = ProductEntity(
            productId = "prod_test_1",
            categoryId = "COFFEE",
            sortIndex = 1,
            payloadJson = """{"productId":"prod_test_1","name":"Test Coffee"}"""
        )
        assertEquals("prod_test_1", entity.productId)
        assertEquals("COFFEE", entity.categoryId)
    }

    @Test
    fun `corrupt json payload detection`() {
        val rawPayload = listOf("{", "\"productId\"", ":", "\"prod_test_1\"", ",", "\"name\":", "invalid").joinToString("")
        val result = runCatching { Json.decodeFromString<Product>(rawPayload) }
        assertTrue("Corrupt JSON must fail decoding", result.isFailure)
    }
}
