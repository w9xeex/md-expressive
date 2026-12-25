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

/** Начало учебного года для даты: 1 сентября текущего или предыдущего года. */
fun academicYearStart(date: LocalDate): LocalDate =
    if (date.monthValue >= 9) LocalDate.of(date.year, 9, 1) else LocalDate.of(date.year - 1, 9, 1)

/**
 * Начало текущего учебного периода (четверти/триместра/полугодия).
 *
 * Границы берутся с небольшим запасом вперёд (раньше официального старта), потому что
 * в разных школах даты начала периода немного плавают. Если название периода неизвестно,
 * берётся начало учебного года — так все оценки текущего триместра точно попадут в выборку.
 */
fun periodStart(date: LocalDate, periodName: String = ""): LocalDate {
    val normalized = periodName.lowercase(Locale.ROOT).replace('ё', 'е')
    val number = Regex("\\d+").find(normalized)?.value?.toIntOrNull()
    if (number != null) {
        val yearStart = academicYearStart(date)
        val candidate = when {
            "триместр" in normalized -> when (number) {
                1 -> yearStart
                2 -> yearStart.plusMonths(2)
                3 -> yearStart.plusMonths(4)
                else -> null
            }
            "четверт" in normalized -> when (number) {
                1 -> yearStart
                2 -> yearStart.plusMonths(1).plusDays(14)
                3 -> yearStart.plusMonths(4)
                4 -> yearStart.plusMonths(6)
                else -> null
            }
            "полугод" in normalized -> when (number) {
                1 -> yearStart
                2 -> yearStart.plusMonths(3).plusDays(14)
                else -> null
            }
            else -> null
        }
        if (candidate != null && !candidate.isAfter(date)) return candidate
    }
    return academicYearStart(date)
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
