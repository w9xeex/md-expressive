package ru.bars33.diary.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class GradeNotificationsTest {

    @Test
    fun collectMarkEvents_distinguishesDuplicateMarks() {
        val day = DiaryDay(
            date = LocalDate.of(2026, 12, 30),
            lessons = listOf(
                Lesson(
                    id = "1",
                    number = 1,
                    discipline = "Математика",
                    marks = listOf(Mark("5", "Контрольная"), Mark("5", "Контрольная"))
                ),
                Lesson(
                    id = "2",
                    number = 2,
                    discipline = "Физика",
                    marks = listOf(Mark("4"))
                )
            )
        )
        val events = collectMarkEvents("child", listOf(day))
        assertEquals(3, events.size)
        assertEquals(3, events.map { it.key }.distinct().size)
        assertEquals(listOf("Математика", "Математика", "Физика"), events.map { it.subject })
        assertEquals(listOf("5", "5", "4"), events.map { it.value })
    }

    @Test
    fun collectMarkEvents_stableAcrossLessonOrder() {
        val date = LocalDate.of(2026, 12, 30)
        val algebra = Lesson(id = "a", number = 1, discipline = "Алгебра", marks = listOf(Mark("5")))
        val geometry = Lesson(id = "b", number = 2, discipline = "Геометрия", marks = listOf(Mark("4")))
        val first = collectMarkEvents(
            "c",
            listOf(DiaryDay(date = date, lessons = listOf(geometry, algebra)))
        ).map { it.key }.toSet()
        val second = collectMarkEvents(
            "c",
            listOf(DiaryDay(date = date, lessons = listOf(algebra, geometry)))
        ).map { it.key }.toSet()
        assertEquals(first, second)
    }
}
