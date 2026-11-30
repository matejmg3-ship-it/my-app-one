package com.example

import com.example.data.MatejPortals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun allSevenMatejMailPortalsAreConfigured() {
        val expectedHosts = setOf(
            "matejmail.com",
            "matejmail.uk",
            "matejmail.co",
            "matejmail1.firebaseapp.com",
            "matejmail1.web.app",
            "matejmaileu.web.app",
            "matejmaileu.firebaseapp.com",
        )
        assertEquals(7, MatejPortals.ALL.size)
        assertEquals(expectedHosts, MatejPortals.ALL.map { it.host }.toSet())
        MatejPortals.ALL.forEach { portal ->
            assertEquals("https://${portal.host}", portal.url)
        }
    }

    @Test
    fun hostMatchingNormalizesWwwAndCase() {
        val matched = MatejPortals.findByHost("WWW.MatejMail.UK")
        assertNotNull(matched)
        assertEquals("matejmail.uk", matched?.host)
        assertTrue(MatejPortals.isMatejMailHost("matejmaileu.web.app"))
        assertFalse(MatejPortals.isMatejMailHost("example.com"))
    }
}
