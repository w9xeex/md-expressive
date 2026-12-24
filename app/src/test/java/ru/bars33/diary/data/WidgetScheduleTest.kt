package ru.bars33.diary.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class WidgetScheduleTest {

    private val monday = LocalDate.of(2026, 12, 21)

    private fun lesson(
        number: Int,
        discipline: String,
        start: String,
        end: String,
        room: String = ""
    ) = Lesson(
        id = "id-$number",
        number = number,
        startTime = start,
        endTime = end,
        discipline = discipline,
        room = room
    )

    private val mondayDay = WidgetDay(
        date = monday.toString(),
        lessons = listOf(
            WidgetLesson(number = 1, discipline = "Алгебра", room = "каб. 305", start = "08:30", end = "09:15"),
            WidgetLesson(number = 2, discipline = "Русский язык", room = "каб. 12", start = "09:25", end = "10:10"),
            WidgetLesson(number = 3, discipline = "Физика", room = "каб. 204", start = "10:25", end = "11:10")
        )
    )

    private val snapshot = WidgetSnapshot(weekStart = monday.toString(), days = listOf(mondayDay))

    private fun at(hour: Int, minute: Int, second: Int = 0, day: LocalDate = monday): LocalDateTime =
        LocalDateTime.of(day, LocalTime.of(hour, minute, second))

    @Test
    fun parseLessonTimeHandlesFormats() {
        assertEquals(LocalTime.of(8, 30), parseLessonTime("08:30"))
        assertEquals(LocalTime.of(8, 30), parseLessonTime("08:30:00"))
        assertEquals(LocalTime.of(8, 5), parseLessonTime("8:05"))
        assertNull(parseLessonTime(""))
        assertNull(parseLessonTime("утро"))
        assertNull(parseLessonTime("25:00"))
        assertNull(parseLessonTime("10:75"))
    }

    @Test
    fun beforeFirstLessonShowsFirstLessonAsNext() {
        val state = computeWidgetState(snapshot, at(8, 0))
        assertEquals(WidgetPhase.BEFORE, state.phase)
        assertEquals("Алгебра", state.next?.discipline)
        assertNull(state.current)
        assertEquals(monday, state.date)
    }

    @Test
    fun duringLessonShowsCurrentAndNext() {
        val state = computeWidgetState(snapshot, at(8, 40))
        assertEquals(WidgetPhase.LESSON, state.phase)
        assertEquals("Алгебра", state.current?.discipline)
        assertEquals("09:15", state.current?.end)
        assertEquals("Русский язык", state.next?.discipline)
        assertEquals("09:25", state.next?.start)
    }

    @Test
    fun duringBreakNextIsUpcomingLesson() {
        val state = computeWidgetState(snapshot, at(9, 20))
        assertEquals(WidgetPhase.BREAK, state.phase)
        assertEquals("Русский язык", state.next?.discipline)
        assertEquals("Физика", computeWidgetState(snapshot, at(10, 15)).next?.discipline)
    }

    @Test
    fun lessonStartAndEndBoundaries() {
        val start = computeWidgetState(snapshot, at(8, 30))
        assertEquals(WidgetPhase.LESSON, start.phase)
        assertEquals("Алгебра", start.current?.discipline)

        val end = computeWidgetState(snapshot, at(9, 15))
        assertEquals(WidgetPhase.BREAK, end.phase)
        assertEquals("Русский язык", end.next?.discipline)

        val secondStart = computeWidgetState(snapshot, at(9, 25))
        assertEquals(WidgetPhase.LESSON, secondStart.phase)
        assertEquals("Русский язык", secondStart.current?.discipline)
        assertEquals("Физика", secondStart.next?.discipline)

        val lastEnd = computeWidgetState(snapshot, at(11, 10))
        assertEquals(WidgetPhase.FINISHED, lastEnd.phase)
    }

    @Test
    fun afterLastLessonIsFinished() {
        val state = computeWidgetState(snapshot, at(12, 0))
        assertEquals(WidgetPhase.FINISHED, state.phase)
        assertNull(state.next)
    }

    @Test
    fun noLessonsOrNoSnapshotIsWeekend() {
        assertEquals(WidgetPhase.WEEKEND, computeWidgetState(null, at(9, 0)).phase)
        assertEquals(WidgetPhase.WEEKEND, computeWidgetState(snapshot, at(9, 0, day = monday.plusDays(1))).phase)
        val emptyDay = WidgetSnapshot(days = listOf(WidgetDay(date = monday.toString(), lessons = emptyList())))
        assertEquals(WidgetPhase.WEEKEND, computeWidgetState(emptyDay, at(9, 0)).phase)
    }

    @Test
    fun unsortedLessonsAreSortedByStart() {
        val unsorted = WidgetSnapshot(
            days = listOf(
                WidgetDay(
                    date = monday.toString(),
                    lessons = listOf(
                        WidgetLesson(number = 2, discipline = "Второй", start = "09:25", end = "10:10"),
                        WidgetLesson(number = 1, discipline = "Первый", start = "08:30", end = "09:15")
                    )
                )
            )
        )
        val state = computeWidgetState(unsorted, at(8, 0))
        assertEquals("Первый", state.next?.discipline)
        assertEquals("Второй", computeWidgetState(unsorted, at(8, 40)).next?.discipline)
    }

    @Test
    fun nextBoundaryFollowsLessonSchedule() {
        assertEquals(at(8, 30), nextWidgetBoundary(snapshot, at(8, 0)))
        assertEquals(at(9, 15), nextWidgetBoundary(snapshot, at(8, 30)))
        assertEquals(at(9, 25), nextWidgetBoundary(snapshot, at(9, 15)))
        assertEquals(at(10, 10), nextWidgetBoundary(snapshot, at(9, 40)))
        assertEquals(at(11, 10), nextWidgetBoundary(snapshot, at(10, 25)))
    }

    @Test
    fun nextBoundaryAfterSchoolIsNextMidnight() {
        val next = nextWidgetBoundary(snapshot, at(12, 0))
        assertEquals(monday.plusDays(1).atStartOfDay().plusSeconds(5), next)
    }

    @Test
    fun nextBoundaryIncludesTomorrowLessons() {
        val tuesday = monday.plusDays(1)
        val withTomorrow = WidgetSnapshot(
            days = listOf(
                mondayDay,
                WidgetDay(
                    date = tuesday.toString(),
                    lessons = listOf(
                        WidgetLesson(number = 1, discipline = "Геометрия", start = "08:30", end = "09:15")
                    )
                )
            )
        )
        // После уроков в понедельник ближайшая граница — полночь, а уже за ней — первый урок вторника.
        assertEquals(LocalDateTime.of(tuesday, LocalTime.of(0, 0, 5)), nextWidgetBoundary(withTomorrow, at(12, 0)))
        assertEquals(LocalDateTime.of(tuesday, LocalTime.of(0, 0, 5)), nextWidgetBoundary(withTomorrow, at(23, 59)))
        assertEquals(LocalDateTime.of(tuesday, LocalTime.of(8, 30)), nextWidgetBoundary(withTomorrow, at(0, 0, 6, tuesday)))
    }

    @Test
    fun widgetStoreRoundTripKeepsSchedule() {
        val days = listOf(
            DiaryDay(
                date = monday,
                kind = "Учебный день",
                lessons = listOf(
                    lesson(1, "Алгебра", "08:30", "09:15", "каб. 305"),
                    lesson(2, "Русский язык", "09:25:00", "10:10:00")
                )
            ),
            DiaryDay(date = monday.plusDays(1), kind = "Выходной", lessons = emptyList())
        )
        val encoded = WidgetStore.encode(monday, days)
        val decoded = WidgetStore.decode(encoded)
        assertEquals(monday.toString(), decoded?.weekStart)
        assertEquals(2, decoded?.days?.size)
        assertEquals("Учебный день", decoded?.days?.first()?.kind)
        val firstLesson = decoded?.days?.first()?.lessons?.first()
        assertEquals(1, firstLesson?.number)
        assertEquals("Алгебра", firstLesson?.discipline)
        assertEquals("каб. 305", firstLesson?.room)
        assertEquals("08:30", firstLesson?.start)
        assertEquals("09:15", firstLesson?.end)
        assertTrue(decoded?.days?.get(1)?.lessons?.isEmpty() == true)
        assertEquals("Выходной", decoded?.days?.get(1)?.kind)
    }

    @Test
    fun widgetStoreHandlesBlankAndBrokenInput() {
        assertNull(WidgetStore.decode(""))
        assertNull(WidgetStore.decode("   "))
        assertNull(WidgetStore.decode("{not json"))
    }

    @Test
    fun emptySnapshotNextBoundaryIsMidnight() {
        val next = nextWidgetBoundary(null, at(15, 0))
        assertEquals(monday.plusDays(1).atStartOfDay().plusSeconds(5), next)
    }
}
