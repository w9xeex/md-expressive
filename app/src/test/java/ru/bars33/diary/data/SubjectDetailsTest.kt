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
    fun calculateWeekStatsCountsGradesAndAverage() {
        val days = listOf(
            DiaryDay(
                date = LocalDate.of(2026, 12, 21),
                lessons = listOf(
                    Lesson(
                        id = "1",
                        number = 1,
                        discipline = "Алгебра",
                        marks = listOf(Mark("5"), Mark("4"), Mark("4"))
                    )
                )
            ),
            DiaryDay(
                date = LocalDate.of(2026, 12, 22),
                lessons = listOf(
                    Lesson(id = "2", number = 1, discipline = "Физика", marks = listOf(Mark("2"), Mark("н/а")))
                )
            )
        )
        val stats = calculateWeekStats(days)
        assertEquals(1, stats.counts[5])
        assertEquals(2, stats.counts[4])
        assertEquals(1, stats.counts[2])
        assertEquals(3.75, stats.average!!, 0.0001)
        assertEquals(null, calculateWeekStats(emptyList()).average)
    }

    @Test
    fun subjectMarkDetailsUsesAllPeriodMarksAndEnrichesFromDiary() {
        val diary = listOf(
            DiaryDay(
                date = LocalDate.of(2026, 11, 10),
                lessons = listOf(
                    Lesson(
                        id = "L1",
                        number = 2,
                        discipline = "Алгебра",
                        topic = "Квадратные уравнения",
                        marks = listOf(Mark("4", "Самостоятельная работа"))
                    )
                )
            )
        )
        val periodMarks = listOf(
            PeriodMark("Алгебра", LocalDate.of(2026, 11, 10), "Самостоятельная работа", "4"),
            PeriodMark("Алгебра", LocalDate.of(2026, 10, 2), "Ответ на уроке", "5"),
            PeriodMark("Физика", LocalDate.of(2026, 11, 11), "Лабораторная", "3")
        )
        val details = subjectMarkDetails(periodMarks, diary, "Алгебра")
        assertEquals(listOf("4", "5"), details.map { it.value })
        assertEquals("L1", details[0].lessonId)
        assertEquals(2, details[0].lessonNumber)
        assertEquals("Квадратные уравнения", details[0].topic)
        assertEquals(null, details[1].lessonId)
        assertEquals("Ответ на уроке", details[1].description)

        // Если оценок периода нет — остаётся запасной вариант из дневника.
        val fallback = subjectMarkDetails(emptyList(), diary, "Алгебра")
        assertEquals(listOf("4"), fallback.map { it.value })
        assertEquals("L1", fallback[0].lessonId)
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
