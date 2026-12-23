package ru.bars33.diary.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class TextLinksTest {

    @Test
    fun extractsHttpAndHttpsLinks() {
        val text = "Смотри https://example.com/a?b=1 и http://school.ru"
        assertEquals(listOf("https://example.com/a?b=1", "http://school.ru"), extractUrls(text))
    }

    @Test
    fun trimsTrailingPunctuation() {
        val text = "Ссылка: https://example.com/page)."
        assertEquals(listOf("https://example.com/page"), extractUrls(text))
    }

    @Test
    fun noLinksReturnsEmpty() {
        assertEquals(emptyList<String>(), extractUrls("Просто домашнее задание, № 5"))
    }

    @Test
    fun duplicateLinksAreRemoved() {
        val text = "https://a.ru и снова https://a.ru"
        assertEquals(listOf("https://a.ru"), extractUrls(text))
    }

    @Test
    fun weekendCoercionWorks() {
        val saturday = LocalDate.of(2026, 12, 26)
        val sunday = LocalDate.of(2026, 12, 27)
        val friday = LocalDate.of(2026, 12, 25)
        assertEquals(friday, saturday.coerceVisibleDay(false))
        assertEquals(friday, sunday.coerceVisibleDay(false))
        assertEquals(saturday, saturday.coerceVisibleDay(true))
        assertEquals(LocalDate.of(2026, 12, 23), LocalDate.of(2026, 12, 23).coerceVisibleDay(false))
    }
}
