package ru.bars33.diary.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVersionTest {

    @Test
    fun stripsLeadingV() {
        assertEquals("1.5.0", normalizeVersion("v1.5.0"))
        assertEquals("1.5.0", normalizeVersion("V1.5.0"))
        assertEquals("1.5.0", normalizeVersion("1.5.0"))
    }

    @Test
    fun newerVersionsDetected() {
        assertTrue(isNewerVersion("1.5.1", "1.5.0"))
        assertTrue(isNewerVersion("1.6.0", "1.5.9"))
        assertTrue(isNewerVersion("2.0.0", "1.9.9"))
        assertTrue(isNewerVersion("1.10.0", "1.9.1"))
        assertTrue(isNewerVersion("v1.5.1", "1.5.0"))
    }

    @Test
    fun sameOrOlderVersionsNotNewer() {
        assertFalse(isNewerVersion("1.5.0", "1.5.0"))
        assertFalse(isNewerVersion("1.4.3", "1.5.0"))
        assertFalse(isNewerVersion("1.9.1", "1.10.0"))
    }
}
