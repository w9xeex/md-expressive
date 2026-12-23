package ru.bars33.diary.data

import org.junit.Assert.assertEquals
import org.junit.Test

class RoomFormatTest {

    @Test
    fun stripsDuplicateCabinetWord() {
        assertEquals("каб. 305", formatRoom("Кабинет № 305"))
        assertEquals("каб. 305", formatRoom("каб. Кабинет № 305"))
        assertEquals("каб. 205", formatRoom("каб. 205"))
        assertEquals("каб. 305", formatRoom("305"))
    }

    @Test
    fun handlesShortAndHashPrefix() {
        assertEquals("каб. 204", formatRoom("каб. №204"))
        assertEquals("каб. 308", formatRoom("Кабинет #308"))
    }

    @Test
    fun keepsUnknownRoomAsIs() {
        assertEquals("каб. Спортзал", formatRoom("Спортзал"))
        assertEquals("", formatRoom("  "))
    }
}
