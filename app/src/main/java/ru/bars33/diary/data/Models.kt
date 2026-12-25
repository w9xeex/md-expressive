package ru.bars33.diary.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

data class Child(
    val id: String,
    val name: String,
    val school: String = ""
)

data class UserInfo(
    val fio: String,
    val children: List<Child>,
    val profileId: String = "",
    val type: String = "",
    val loginMethod: String = "password"
)

data class Mark(
    val value: String,
    val description: String = ""
)

data class Lesson(
    val id: String,
    val number: Int,
    val startTime: String = "",
    val endTime: String = "",
    val discipline: String,
    val teacher: String = "",
    val room: String = "",
    val topic: String = "",
    val homework: List<String> = emptyList(),
    val marks: List<Mark> = emptyList(),
    val comment: String = "",
    val attendance: String = ""
)

data class DiaryDay(
    val date: LocalDate,
    val kind: String? = null,
    val lessons: List<Lesson> = emptyList()
)

data class SubjectAverage(
    val subject: String,
    val average: Double
)

/** Оценка за учебный период из `/rest/lessons_scores` (без привязки к уроку дневника). */
data class PeriodMark(
    val subject: String,
    val date: LocalDate?,
    val description: String,
    val value: String
)

data class ProgressInfo(
    val subPeriod: String = "",
    val self: List<SubjectAverage> = emptyList(),
    val total: Double? = null
)

data class TotalsInfo(
    val period: String = "",
    val periodTypes: List<String> = emptyList(),
    val subjects: Map<String, List<String>> = emptyMap()
)

data class HomeworkItem(
    val key: String,
    val date: LocalDate,
    val lesson: Lesson,
    val text: String
)

data class WeekData(
    val days: List<DiaryDay> = emptyList(),
    val averages: ProgressInfo? = null,
    val totals: TotalsInfo? = null
)

fun homeworkItems(days: List<DiaryDay>): List<HomeworkItem> =
    days.sortedBy { it.date }.flatMap { day ->
        day.lessons.sortedBy { it.number }.flatMapIndexed { lessonIndex, lesson ->
            lesson.homework
                .withIndex()
                .filter { it.value.isNotBlank() }
                .map { (index, text) ->
                    HomeworkItem(
                        key = "${day.date}|$lessonIndex|${lesson.id}|$index|${lesson.discipline}",
                        date = day.date,
                        lesson = lesson,
                        text = text
                    )
                }
        }
    }

fun DiaryDay.hasContent(): Boolean = lessons.isNotEmpty() || !kind.isNullOrBlank()

fun Lesson.averageMark(): Double? {
    val values = marks.mapNotNull { markNumber(it.value) }
    return if (values.isEmpty()) null else values.average()
}

fun markNumber(value: String): Int? =
    value.trim().firstOrNull()?.digitToIntOrNull()?.takeIf { it in 1..5 }

val RU_LOCALE: Locale = Locale.forLanguageTag("ru-RU")
private val API_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", RU_LOCALE)
private val DAY_MONTH_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM", RU_LOCALE)
private val SHORT_MONTH_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM", RU_LOCALE)

fun LocalDate.toApiDate(): String = format(API_DATE_FORMATTER)

fun parseApiDate(raw: String): LocalDate? =
    runCatching { LocalDate.parse(raw.trim(), API_DATE_FORMATTER) }.getOrNull()

/** Дата в форматах API: `dd.MM.yyyy`, `yyyy-MM-dd` (в т. ч. с временем) или `dd.MM.yy`. */
fun parseFlexibleDate(raw: String): LocalDate? {
    val value = raw.trim()
    if (value.isEmpty()) return null
    parseApiDate(value)?.let { return it }
    val iso = Regex("^\\d{4}-\\d{2}-\\d{2}").find(value)?.value
    if (iso != null) {
        runCatching { LocalDate.parse(iso) }.getOrNull()?.let { return it }
    }
    return runCatching {
        LocalDate.parse(value, DateTimeFormatter.ofPattern("dd.MM.yy", RU_LOCALE))
    }.getOrNull()
}

fun LocalDate.startOfWeek(): LocalDate =
    with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

fun LocalDate.endOfWeek(): LocalDate =
    with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))

/**
 * Если выходные скрыты, суббота и воскресенье заменяются ближайшим будним днём
 * (пятницей), чтобы выбранный день не пропадал из списка.
 */
fun LocalDate.coerceVisibleDay(includeWeekends: Boolean): LocalDate = when {
    includeWeekends -> this
    dayOfWeek == DayOfWeek.SATURDAY -> minusDays(1)
    dayOfWeek == DayOfWeek.SUNDAY -> minusDays(2)
    else -> this
}

fun formatDayMonth(date: LocalDate): String = date.format(DAY_MONTH_FORMATTER)

fun formatWeekday(date: LocalDate): String =
    date.dayOfWeek.getDisplayName(TextStyle.FULL, RU_LOCALE)
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(RU_LOCALE) else it.toString() }

fun shortWeekday(date: LocalDate): String =
    date.dayOfWeek.getDisplayName(TextStyle.SHORT, RU_LOCALE)
        .removeSuffix(".")
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(RU_LOCALE) else it.toString() }

fun shortMonth(date: LocalDate): String =
    date.format(SHORT_MONTH_FORMATTER).removeSuffix(".")

fun dayTitle(date: LocalDate): String = "${formatWeekday(date)}, ${formatDayMonth(date)}"

fun weekRangeLabel(weekStart: LocalDate): String {
    val end = weekStart.endOfWeek()
    return when {
        weekStart.year != end.year ->
            "${formatDayMonth(weekStart)} ${weekStart.year} – ${formatDayMonth(end)} ${end.year}"
        weekStart.month != end.month ->
            "${formatDayMonth(weekStart)} – ${formatDayMonth(end)}"
        else ->
            "${weekStart.dayOfMonth}–${formatDayMonth(end)}"
    }
}

fun relativeWeekLabel(weekStart: LocalDate): String? {
    val current = LocalDate.now().startOfWeek()
    return when (weekStart) {
        current -> "Текущая неделя"
        current.minusWeeks(1) -> "Прошлая неделя"
        current.plusWeeks(1) -> "Следующая неделя"
        else -> null
    }
}

fun relativeDayLabel(date: LocalDate): String? {
    val today = LocalDate.now()
    return when (date) {
        today -> "Сегодня"
        today.plusDays(1) -> "Завтра"
        today.minusDays(1) -> "Вчера"
        else -> null
    }
}

private val ROOM_PREFIX = Regex("^(кабинет|каб\\.?|каб)\\s*[№#]?\\s*", RegexOption.IGNORE_CASE)

/**
 * Приводит значение кабинета к единому виду «каб. 305».
 * Сервер может прислать «Кабинет № 305», «каб. 305» или просто «305» —
 * повторять слово «кабинет» в интерфейсе не нужно.
 */
fun formatRoom(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    var cleaned = trimmed
    repeat(3) {
        val next = cleaned.replace(ROOM_PREFIX, "").trim()
        if (next == cleaned) return@repeat
        cleaned = next
    }
    return if (cleaned.isBlank()) trimmed else "каб. $cleaned"
}

fun cleanHtml(input: String?): String {
    if (input.isNullOrBlank()) return ""
    var s = input
    s = s.replace(Regex("(?i)<br\\s*/?>"), "\n")
    s = s.replace(Regex("(?i)</p\\s*>"), "\n")
    s = s.replace(Regex("(?i)</li\\s*>"), "\n")
    s = s.replace(Regex("<[^>]*>"), " ")
    s = s.replace("&nbsp;", " ")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")
    s = s.replace(Regex("&#(\\d+);")) { match ->
        match.groupValues[1].toIntOrNull()?.let { code -> String(Character.toChars(code)) } ?: match.value
    }
    s = s.replace(Regex("[ \\t\\x0B\\f\\r]+"), " ")
    s = s.replace(Regex(" *\\n *"), "\n")
    s = s.replace(Regex("\\n{3,}"), "\n\n")
    return s.trim()
}

fun initialsOf(fio: String): String {
    val parts = fio.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(1).uppercase(RU_LOCALE)
        else -> (parts[0].take(1) + parts[1].take(1)).uppercase(RU_LOCALE)
    }
}
