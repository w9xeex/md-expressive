package ru.bars33.diary.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class SubjectDetailsTest {

    private val today = LocalDate.of(2026, 12, 24)

    @Test
    fun periodStartUsesTrimesterBoundaries() {
        assertEquals(LocalDate.of(2026, 9, 1), periodStart(today, "1 триместр"))
        assertEquals(LocalDate.of(2026, 11, 1), periodStart(today, "2 триместр"))
        // Январь: сервер уже мог переключить подпись на 3 триместр.
        assertEquals(
            LocalDate.of(2027, 1, 1),
            periodStart(LocalDate.of(2027, 1, 10), "3 триместр")
        )
    }

    @Test
    fun periodStartUsesQuarterAndHalfYearBoundaries() {
        assertEquals(LocalDate.of(2026, 9, 1), periodStart(today, "1 четверть"))
        assertEquals(LocalDate.of(2026, 10, 15), periodStart(today, "2 четверть"))
        assertEquals(LocalDate.of(2027, 1, 1), periodStart(LocalDate.of(2027, 1, 10), "3 четверть"))
        assertEquals(LocalDate.of(2027, 3, 1), periodStart(LocalDate.of(2027, 3, 10), "4 четверть"))
        assertEquals(LocalDate.of(2026, 9, 1), periodStart(today, "1 полугодие"))
        assertEquals(LocalDate.of(2026, 12, 15), periodStart(today, "2 полугодие"))
    }

    @Test
    fun periodStartFallsBackToAcademicYear() {
        assertEquals(LocalDate.of(2026, 9, 1), periodStart(today, ""))
        assertEquals(LocalDate.of(2026, 9, 1), periodStart(today, "Год"))
        assertEquals(LocalDate.of(2026, 9, 1), periodStart(LocalDate.of(2027, 5, 20), "неизвестно"))
        assertEquals(LocalDate.of(2026, 9, 1), periodStart(LocalDate.of(2027, 1, 10), "1 триместр"))
    }

    @Test
    fun collectSubjectMarksReturnsAllMarksOfSubjectOnly() {
        val day1 = DiaryDay(
            date = LocalDate.of(2026, 11, 10),
            lessons = listOf(
                Lesson(
                    id = "1",
                    number = 1,
                    discipline = "Алгебра",
                    marks = listOf(Mark("4", "Самостоятельная работа"), Mark("5", "Ответ на уроке"))
                ),
                Lesson(id = "2", number = 2, discipline = "Физика", marks = listOf(Mark("3", "")))
            )
        )
        val day2 = DiaryDay(
            date = LocalDate.of(2026, 12, 20),
            lessons = listOf(
                Lesson(id = "3", number = 2, discipline = "Алгебра", marks = listOf(Mark("4", "Контрольная")))
            )
        )
        val marks = collectSubjectMarks(listOf(day1, day2), "Алгебра")
        assertEquals(listOf("4", "4", "5"), marks.map { it.mark.value })
        assertEquals(
            listOf(LocalDate.of(2026, 12, 20), LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 10)),
            marks.map { it.date }
        )
    }

    @Test
    fun mergeDiaryDaysPrefersWeekDaysForSameDate() {
        val period = listOf(
            DiaryDay(date = LocalDate.of(2026, 11, 10), kind = "Учебный день"),
            DiaryDay(date = LocalDate.of(2026, 12, 1), kind = "Старое")
        )
        val week = listOf(DiaryDay(date = LocalDate.of(2026, 12, 1), kind = "Новое"))
        val merged = mergeDiaryDays(period, week)
        assertEquals(2, merged.size)
        assertEquals(listOf("Учебный день", "Новое"), merged.map { it.kind })
    }
}
