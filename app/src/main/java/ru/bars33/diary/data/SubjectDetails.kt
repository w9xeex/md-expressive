package ru.bars33.diary.data

import java.time.LocalDate
import java.util.Locale

/** Готовые цвета для пикера цвета предмета. */
val SUBJECT_COLOR_PRESETS: List<Int> = listOf(
    0xFF5B6CFF, 0xFF00897B, 0xFFEF6C00, 0xFFD81B60,
    0xFF1E88E5, 0xFF8E24AA, 0xFF00ACC1, 0xFF6D4C41,
    0xFF43A047, 0xFFF4511E, 0xFF3949AB, 0xFF546E7A,
    0xFFC0CA33, 0xFFFDD835
).map { it.toInt() }

/** Разбирает "#RRGGBB", "RRGGBB" или "#AARRGGBB". Возвращает ARGB или null. */
fun parseHexColor(input: String): Int? {
    val cleaned = input.trim().removePrefix("#").trim()
    if (cleaned.length != 6 && cleaned.length != 8) return null
    if (!cleaned.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
    val rgb = cleaned.toLongOrNull(16) ?: return null
    return if (cleaned.length == 6) (0xFF000000L or rgb).toInt() else rgb.toInt()
}

fun colorToHex(color: Int): String =
    String.format(Locale.ROOT, "#%06X", color and 0xFFFFFF)

/**
 * Начало текущего учебного периода (четверти) для загрузки дневника за период.
 * Нужно, чтобы показать оценки предмета с датами, если API не отдаёт их отдельно.
 */
fun periodStart(date: LocalDate): LocalDate = when (date.monthValue) {
    9, 10 -> LocalDate.of(date.year, 9, 1)
    11, 12 -> LocalDate.of(date.year, 11, 1)
    1, 2, 3 -> LocalDate.of(date.year, 1, 1)
    else -> LocalDate.of(date.year, 4, 1)
}

data class SubjectMark(
    val date: LocalDate,
    val lessonId: String,
    val lessonNumber: Int,
    val topic: String,
    val mark: Mark
)

/** Все оценки предмета из дневника за период: дата, тема урока, оценка. */
fun collectSubjectMarks(days: List<DiaryDay>, subject: String): List<SubjectMark> =
    days.sortedByDescending { it.date }.flatMap { day ->
        day.lessons
            .filter { it.discipline == subject }
            .sortedBy { it.number }
            .flatMap { lesson ->
                lesson.marks.map { mark ->
                    SubjectMark(
                        date = day.date,
                        lessonId = lesson.id,
                        lessonNumber = lesson.number,
                        topic = lesson.topic,
                        mark = mark
                    )
                }
            }
    }

/** Объединяет дни периода и текущей недели (текущая неделя приоритетнее). */
fun mergeDiaryDays(periodDays: List<DiaryDay>, weekDays: List<DiaryDay>): List<DiaryDay> =
    (periodDays + weekDays).associateBy { it.date }.values.sortedBy { it.date }
