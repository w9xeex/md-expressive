package ru.bars33.diary.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class NavMathTest {

    @Test
    fun centerOfEachTabSelectsThatTab() {
        for (index in 0 until 4) {
            assertEquals(index, nearestTabIndex((index + 0.5f) * 100f, 100f, 4))
        }
    }

    @Test
    fun firstTabWorksAtItsCenter() {
        assertEquals(0, nearestTabIndex(50f, 100f, 4))
    }

    @Test
    fun nearestTabIsChosenNearBoundaries() {
        assertEquals(0, nearestTabIndex(49f, 100f, 4))
        assertEquals(0, nearestTabIndex(10f, 100f, 4))
        assertEquals(0, nearestTabIndex(99f, 100f, 4))
        assertEquals(1, nearestTabIndex(101f, 100f, 4))
    }

    @Test
    fun clampsToValidRange() {
        assertEquals(0, nearestTabIndex(-50f, 100f, 4))
        assertEquals(3, nearestTabIndex(1000f, 100f, 4))
    }
}
