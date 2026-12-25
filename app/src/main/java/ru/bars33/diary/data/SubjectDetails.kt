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

/** Итоги недели: средний балл и количество оценок по номиналам. */
data class WeekStats(
    val average: Double?,
    val counts: Map<Int, Int>
)

fun calculateWeekStats(days: List<DiaryDay>): WeekStats {
    val counts = mutableMapOf<Int, Int>()
    days.flatMap { it.lessons }
        .flatMap { it.marks }
        .forEach { mark ->
            val grade = markNumber(mark.value)
            if (grade != null) counts[grade] = (counts[grade] ?: 0) + 1
        }
    val total = counts.values.sum()
    val sum = counts.entries.sumOf { it.key * it.value }
    return WeekStats(
        average = if (total > 0) sum.toDouble() / total else null,
        counts = counts
    )
}

/** Оценка предмета для шторки: данные за период плюс привязка к уроку дневника, если нашлась. */
data class SubjectMarkDetails(
    val date: LocalDate?,
    val value: String,
    val description: String = "",
    val lessonId: String? = null,
    val lessonNumber: Int? = null,
    val topic: String = ""
)

/** Оценки предмета из `/rest/lessons_scores`; привязка к урокам берётся из дневника по дате и номиналу. */
fun subjectMarkDetails(
    periodMarks: List<PeriodMark>,
    diaryDays: List<DiaryDay>,
    subject: String
): List<SubjectMarkDetails> {
    val target = subject.trim()
    val period = periodMarks.filter { it.subject.trim().equals(target, ignoreCase = true) }
    val diary = collectSubjectMarks(diaryDays, subject)
    if (period.isEmpty()) {
        return diary.map { mark ->
            SubjectMarkDetails(
                date = mark.date,
                value = mark.mark.value,
                description = mark.mark.description,
                lessonId = mark.lessonId,
                lessonNumber = mark.lessonNumber,
                topic = mark.topic
            )
        }
    }

    val diaryByKey = diary.groupBy { it.date to it.mark.value }
    val used = mutableMapOf<Pair<LocalDate, String>, Int>()
    return period.map { periodMark ->
        val date = periodMark.date
        val match = if (date != null) {
            val key = date to periodMark.value
            val candidates = diaryByKey[key].orEmpty()
            val index = used[key] ?: 0
            if (index < candidates.size) {
                used[key] = index + 1
                candidates[index]
            } else {
                null
            }
        } else {
            null
        }
        SubjectMarkDetails(
            date = date,
            value = periodMark.value,
            description = periodMark.description.ifBlank { match?.mark?.description.orEmpty() },
            lessonId = match?.lessonId,
            lessonNumber = match?.lessonNumber,
            topic = match?.topic.orEmpty()
        )
    }
}
