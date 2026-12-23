package ru.bars33.diary.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HomeworkEditTest {

    private val day = DiaryDay(
        date = LocalDate.of(2026, 12, 22),
        lessons = listOf(
            Lesson(id = "10", number = 1, discipline = "Алгебра", homework = listOf("№ 1", "№ 2")),
            Lesson(id = "11", number = 2, discipline = "Русский язык", homework = listOf("Упр. 5"))
        )
    )

    @Test
    fun itemKeyFormatIsDateLessonIndexDiscipline() {
        val first = homeworkItems(listOf(day)).first()
        assertEquals("2026-12-22|0|10|0|Алгебра", first.key)
    }

    @Test
    fun editReplacesOnlyTargetedHomework() {
        val key = "2026-12-22|0|10|0|Алгебра"
        val edited = applyHomeworkEdits(listOf(day), mapOf(key to "Новое задание"))
        val lessons = edited.single().lessons
        assertEquals("Новое задание", lessons[0].homework[0])
        assertEquals("№ 2", lessons[0].homework[1])
        assertEquals("Упр. 5", lessons[1].homework[0])
    }

    @Test
    fun blankEditIsIgnored() {
        val key = "2026-12-22|0|10|0|Алгебра"
        val edited = applyHomeworkEdits(listOf(day), mapOf(key to "  "))
        assertEquals(listOf("№ 1", "№ 2"), edited.single().lessons[0].homework)
    }

    @Test
    fun itemsWithEditsApplyText() {
        val items = homeworkItemsWithEdits(
            listOf(day),
            mapOf("2026-12-22|0|10|1|Алгебра" to "№ 2 (новое)")
        )
        assertEquals(listOf("№ 1", "№ 2 (новое)", "Упр. 5"), items.map { it.text })
    }

    @Test
    fun editsDoNotMutateOriginal() {
        val key = "2026-12-22|0|10|0|Алгебра"
        applyHomeworkEdits(listOf(day), mapOf(key to "X"))
        assertEquals(listOf("№ 1", "№ 2"), day.lessons[0].homework)
        assertTrue(day.lessons[1].homework == listOf("Упр. 5"))
    }
}
