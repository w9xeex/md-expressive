package ru.bars33.diary.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Serializable
data class WidgetLesson(
    val number: Int,
    val discipline: String,
    val room: String = "",
    val start: String = "",
    val end: String = ""
)

@Serializable
data class WidgetDay(
    val date: String,
    val kind: String = "",
    val lessons: List<WidgetLesson> = emptyList()
)

@Serializable
data class WidgetSnapshot(
    val weekStart: String = "",
    val days: List<WidgetDay> = emptyList()
)

enum class WidgetPhase { BEFORE, LESSON, BREAK, FINISHED, WEEKEND }

data class WidgetState(
    val phase: WidgetPhase,
    val current: WidgetLesson? = null,
    val next: WidgetLesson? = null,
    val date: LocalDate
)

/** Хранение снимка расписания недели для виджета (без сетевых запросов в самом виджете). */
object WidgetStore {
    private val json = Json { ignoreUnknownKeys = true }

    fun encode(weekStart: LocalDate, days: List<DiaryDay>): String {
        val snapshot = WidgetSnapshot(
            weekStart = weekStart.toString(),
            days = days.map { day ->
                WidgetDay(
                    date = day.date.toString(),
                    kind = day.kind.orEmpty(),
                    lessons = day.lessons.map { lesson ->
                        WidgetLesson(
                            number = lesson.number,
                            discipline = lesson.discipline,
                            room = lesson.room,
                            start = lesson.startTime,
                            end = lesson.endTime
                        )
                    }
                )
            }
        )
        return json.encodeToString(WidgetSnapshot.serializer(), snapshot)
    }

    fun decode(raw: String): WidgetSnapshot? {
        if (raw.isBlank()) return null
        return runCatching { json.decodeFromString(WidgetSnapshot.serializer(), raw) }.getOrNull()
    }

    fun save(prefs: AppPrefs, weekStart: LocalDate, days: List<DiaryDay>) {
        prefs.widgetSnapshot = encode(weekStart, days)
    }

    fun load(prefs: AppPrefs): WidgetSnapshot? = decode(prefs.widgetSnapshot)
}

/** Извлекает время из строки вида "08:30" (или "08:30:00"). */
fun parseLessonTime(value: String): LocalTime? {
    val match = Regex("(\\d{1,2}):(\\d{2})").find(value) ?: return null
    val hour = match.groupValues[1].toIntOrNull() ?: return null
    val minute = match.groupValues[2].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return LocalTime.of(hour, minute)
}

private data class TimedLesson(val lesson: WidgetLesson, val start: LocalTime, val end: LocalTime)

/**
 * Состояние виджета на момент [now]:
 * до уроков / идёт урок / перемена / уроки кончились / выходной.
 */
fun computeWidgetState(snapshot: WidgetSnapshot?, now: LocalDateTime): WidgetState {
    val today = now.toLocalDate()
    val time = now.toLocalTime()
    val day = snapshot?.days?.firstOrNull { it.date == today.toString() }
    if (day == null || day.lessons.isEmpty()) {
        return WidgetState(phase = WidgetPhase.WEEKEND, date = today)
    }
    val lessons = day.lessons
        .mapNotNull { lesson ->
            val start = parseLessonTime(lesson.start) ?: return@mapNotNull null
            val end = parseLessonTime(lesson.end) ?: return@mapNotNull null
            TimedLesson(lesson, start, end)
        }
        .sortedBy { it.start }
    if (lessons.isEmpty()) return WidgetState(phase = WidgetPhase.WEEKEND, date = today)

    val first = lessons.first()
    if (time < first.start) {
        return WidgetState(phase = WidgetPhase.BEFORE, next = first.lesson, date = today)
    }

    val current = lessons.firstOrNull { time >= it.start && time < it.end }
    if (current != null) {
        val next = lessons.firstOrNull { it.start > current.start }
        return WidgetState(
            phase = WidgetPhase.LESSON,
            current = current.lesson,
            next = next?.lesson,
            date = today
        )
    }

    val upcoming = lessons.firstOrNull { it.start > time }
    if (upcoming != null) {
        val previous = lessons.lastOrNull { it.end <= time }
        return WidgetState(
            phase = WidgetPhase.BREAK,
            current = previous?.lesson,
            next = upcoming.lesson,
            date = today
        )
    }

    return WidgetState(
        phase = WidgetPhase.FINISHED,
        current = lessons.lastOrNull()?.lesson,
        date = today
    )
}

/** Ближайшая граница урока (начало/конец) или ближайшая полночь — для обновления виджета. */
fun nextWidgetBoundary(snapshot: WidgetSnapshot?, now: LocalDateTime): LocalDateTime {
    val today = now.toLocalDate()
    val candidates = mutableListOf<LocalDateTime>()
    for (offset in 0L..1L) {
        val date = today.plusDays(offset)
        val day = snapshot?.days?.firstOrNull { it.date == date.toString() } ?: continue
        day.lessons.forEach { lesson ->
            parseLessonTime(lesson.start)?.let { candidates.add(LocalDateTime.of(date, it)) }
            parseLessonTime(lesson.end)?.let { candidates.add(LocalDateTime.of(date, it)) }
        }
    }
    val midnight = today.plusDays(1).atStartOfDay().plusSeconds(5)
    candidates.add(midnight)
    return candidates.filter { it.isAfter(now) }.minOrNull() ?: midnight
}
