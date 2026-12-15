package com.anfaro.courier.feature.gallery

import com.anfaro.courier.core.database.entity.CustomerEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GalleryViewModelTest {
    @Test
    fun `analytics counts mirror backend coverage SQL`() {
        val customers = listOf(
            // valid=true -> with photos
            CustomerEntity(
                id = "CUST001",
                name = "A",
                address = "Street",
                housePictureUrl = "https://cdn.example.com/a.webp",
                validHousePictureUrl = true,
            ),
            // valid=false -> broken, even with a stored photo
            CustomerEntity(
                id = "CUST002",
                name = "B",
                address = "Street",
                housePictureUrl = "https://cdn.example.com/b.webp",
                validHousePictureUrl = false,
            ),
            // valid=null + stored photo -> broken (unvalidated)
            CustomerEntity(
                id = "CUST003",
                name = "C",
                address = "Street",
                housePicturesJson = "[\"https://cdn.example.com/c.webp\"]",
                validHousePictureUrl = null,
            ),
            // no stored photo -> no photos only
            CustomerEntity(
                id = "CUST004",
                name = "D",
                address = "Street",
            ),
        )

        val analytics = computeGalleryAnalytics(customers)

        assertEquals(4, analytics.total)
        assertEquals(1, analytics.withPhotos)
        assertEquals(2, analytics.brokenUrls)
        assertEquals(1, analytics.noPhotos)
    }

    @Test
    fun `aspect ratio is stable per customer and within supported set`() {
        val first = galleryAspectRatio("CUST001")
        val again = galleryAspectRatio("CUST001")
        assertEquals(first, again, 0.0001f)
        val supported = listOf(3f / 4f, 1f, 4f / 5f, 3f / 5f, 9f / 16f)
        assertTrue(supported.any { kotlin.math.abs(it - first) < 0.0001f })
    }

    @Test
    fun `empty analytics are all zero`() {
        val analytics = computeGalleryAnalytics(emptyList())
        assertEquals(GalleryAnalytics(), analytics)
    }
}
