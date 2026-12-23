package ru.bars33.diary.data

import java.time.LocalDate

/**
 * Пользовательская правка домашнего задания (только на устройстве, визуально).
 * Правки хранятся в [AppPrefs.homeworkEdits] как Map «ключ задания → новый текст».
 */

/**
 * Применяет правки к данным недели. Правка привязана к ключу задания [HomeworkItem.key],
 * поэтому подменяет текст только у соответствующего урока и не теряется при обновлении данных.
 */
fun applyHomeworkEdits(days: List<DiaryDay>, edits: Map<String, String>): List<DiaryDay> {
    if (edits.isEmpty()) return days
    return days.map { day ->
        day.copy(
            lessons = day.lessons.map { lesson ->
                var lessonEdited = false
                val updatedHomework = lesson.homework.mapIndexed { index, text ->
                    val key = homeworkKey(day.date, lesson, index)
                    val edited = edits[key]?.takeIf { it.isNotBlank() && it != text }
                    if (edited != null) {
                        lessonEdited = true
                        edited
                    } else {
                        text
                    }
                }
                if (lessonEdited) lesson.copy(homework = updatedHomework) else lesson
            }
        )
    }
}

/**
 * Ключ задания в том же формате, что и [HomeworkItem.key]:
 * «дата|номерУрока|idУрока|номерЗадания|предмет».
 */
fun homeworkKey(date: LocalDate, lesson: Lesson, homeworkIndex: Int): String {
    val lessonIndex = lesson.number - 1
    return "${date}|$lessonIndex|${lesson.id}|$homeworkIndex|${lesson.discipline}"
}

/** Версия [homeworkItems] с применёнными правками. */
fun homeworkItemsWithEdits(days: List<DiaryDay>, edits: Map<String, String>): List<HomeworkItem> =
    homeworkItems(days).map { item ->
        val edited = edits[item.key]
        if (edited.isNullOrBlank()) item else item.copy(text = edited)
    }
