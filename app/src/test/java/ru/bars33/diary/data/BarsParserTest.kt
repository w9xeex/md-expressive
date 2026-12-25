package ru.bars33.diary.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BarsParserTest {

    private fun obj(raw: String): JsonObject = Json.parseToJsonElement(raw) as JsonObject

    @Test
    fun loginResponseWithChildren() {
        val root = obj(
            """
            {"success":true,"fio":"Иванова Мария Петровна","childs":[
              ["123","<b>Иванов Иван</b>","МБОУ СОШ № 1"],
              ["456","Иванов Пётр",""]
            ],"profile_id":"77","id":"1","type":"parent"}
            """.trimIndent()
        )
        val user = BarsParser.parseUser(root, "password")
        assertEquals("Иванова Мария Петровна", user.fio)
        assertEquals(2, user.children.size)
        assertEquals(Child("123", "Иванов Иван", "МБОУ СОШ № 1"), user.children[0])
        assertEquals("456", user.children[1].id)
        assertEquals("77", user.profileId)
        assertEquals("parent", user.type)
        assertEquals("password", user.loginMethod)
        assertEquals("ИИ", initialsOf(user.children[0].name))
    }

    @Test
    fun loginResponseWithoutChildrenFallsBackToProfile() {
        val root = obj("""{"success":true,"fio":"Петров Пётр","profile_id":"abc","type":"student"}""")
        val user = BarsParser.parseUser(root, "esia")
        assertEquals("Петров Пётр", user.fio)
        assertEquals(1, user.children.size)
        assertEquals("abc", user.children[0].id)
        assertEquals("Петров Пётр", user.children[0].name)
    }

    @Test
    fun personDataResponseFromPersonalArea() {
        val root = obj(
            """
            {"id":10,"fio":"Сидорова Анна","auth_user_profile_id":"77","type":"parent",
             "children":[{"id":"101","name":"Сидоров Иван","school":"МБОУ СОШ № 2"},
                         {"pupil_id":"102","fio":"Сидорова Мария"}]}
            """.trimIndent()
        )
        val user = BarsParser.parseUser(root, "esia")
        assertEquals("Сидорова Анна", user.fio)
        assertEquals("77", user.profileId)
        assertEquals("parent", user.type)
        assertEquals(
            listOf(
                Child("101", "Сидоров Иван", "МБОУ СОШ № 2"),
                Child("102", "Сидорова Мария", "")
            ),
            user.children
        )
    }

    @Test
    fun personDataWithObjectChildrenTopLevel() {
        val root = obj("""{"id":55,"name":"Пользователь","childs":[{"id":9,"name":"Ребёнок"}]}""")
        val user = BarsParser.parseUser(root, "esia")
        assertEquals("Пользователь", user.fio)
        assertEquals("55", user.profileId)
        assertEquals(listOf(Child("9", "Ребёнок", "")), user.children)
    }

    @Test
    fun diaryParsesLessonsMarksAndHomework() {
        val root = obj(
            """
            {"success":true,"days":[
              ["02.12.2026",{"kind":"","lessons":[
                {"lesson":["10","Урок 1","08:30","09:15"],"discipline":"Математика",
                 "teacher":"Сидорова А. П.","room":"204","subject":"Дроби",
                 "homework":["№ 12, стр. 45",""],"individualhomework":["Доп. карточка"],
                 "marks":[["5","Контрольная работа"]],"comment":"<p>Молодец</p>","attendance":["Н","Б"]},
                {"lesson":["11","2","09:25","10:10"],"discipline":"Русский язык",
                 "marks":{"mark":"4","description":"Диктант"}}
              ]}],
              ["01.12.2026",{"kind":"Выходной","lessons":[]}]
            ]}
            """.trimIndent()
        )
        val days = BarsParser.parseDiary(root)
        assertEquals(2, days.size)
        assertEquals(LocalDate.of(2026, 12, 1), days[0].date)
        assertEquals("Выходной", days[0].kind)
        assertTrue(days[0].lessons.isEmpty())

        val day = days[1]
        assertEquals(2, day.lessons.size)
        val math = day.lessons[0]
        assertEquals("10", math.id)
        assertEquals(1, math.number)
        assertEquals("08:30", math.startTime)
        assertEquals("09:15", math.endTime)
        assertEquals("Математика", math.discipline)
        assertEquals("Сидорова А. П.", math.teacher)
        assertEquals("204", math.room)
        assertEquals("Дроби", math.topic)
        assertEquals(listOf("№ 12, стр. 45", "Доп. карточка"), math.homework)
        assertEquals(listOf(Mark("5", "Контрольная работа")), math.marks)
        assertEquals("Молодец", math.comment)
        assertEquals("Б", math.attendance)

        val rus = day.lessons[1]
        assertEquals(2, rus.number)
        assertEquals(listOf(Mark("4", "Диктант")), rus.marks)
    }

    @Test
    fun marksSupportVariousShapes() {
        fun marksOf(raw: String): List<Mark> =
            BarsParser.parseDiary(
                obj(
                    """
                    {"success":true,"days":[["02.12.2026",{"lessons":[
                      {"lesson":["1","Урок 1","",""],"discipline":"Физика","marks":$raw}
                    ]}]]}
                    """.trimIndent()
                )
            ).single().lessons.single().marks

        assertEquals(
            listOf(Mark("5", "Устный ответ"), Mark("4", "Устный ответ")),
            marksOf("""[["5","4","Устный ответ"]]""")
        )
        assertEquals(
            listOf(Mark("3", "Самостоятельная работа"), Mark("н/а", "Самостоятельная работа")),
            marksOf("""[{"description":"Самостоятельная работа","marks":["3","н/а"]}]""")
        )
        assertEquals(
            listOf(Mark("5-", "Проект")),
            marksOf("""{"value":"5-","name":"Проект"}""")
        )
        assertEquals(
            listOf(Mark("2", "Зачёт")),
            marksOf("""["Зачёт","2"]""")
        )
        assertTrue(marksOf("null").isEmpty())
        assertTrue(marksOf("[]").isEmpty())
    }

    @Test
    fun progressAndTotalsParsing() {
        val progress = BarsParser.parseProgress(
            obj(
                """
                {"success":true,"subperiod":"2 четверть","self":{"total":4.35,"data":{
                  "Алгебра":4.5,"Геометрия":"3,75","Литература":"н/а"
                }}}
                """.trimIndent()
            )
        )
        assertEquals("2 четверть", progress.subPeriod)
        assertEquals(4.35, progress.total!!, 0.0001)
        assertEquals(
            listOf(SubjectAverage("Алгебра", 4.5), SubjectAverage("Геометрия", 3.75)),
            progress.self
        )

        val totals = BarsParser.parseTotals(
            obj(
                """
                {"success":true,"period":"2026-2027","period_types":["I","II","Год"],"subjects":{
                  "Алгебра":["5","4","5"],"История":["4","0",null]
                }}
                """.trimIndent()
            )
        )
        assertEquals("2026-2027", totals.period)
        assertEquals(listOf("I", "II", "Год"), totals.periodTypes)
        assertEquals(listOf("5", "4", "5"), totals.subjects["Алгебра"])
        assertEquals(listOf("4", "0", ""), totals.subjects["История"])
    }

    @Test
    fun lessonsScoresParsingKeepsWholePeriod() {
        val marks = BarsParser.parseLessonsScores(
            obj(
                """
                {"success":true,"subperiod":"2 триместр","data":{
                  "Алгебра":[
                    {"date":"10.11.2026","marks":{"Самостоятельная работа":["4"],"Ответ на уроке":["5","4"]}},
                    {"date":"2026-12-20","marks":{"Контрольная работа":["3"]}}
                  ],
                  "Физика":[
                    {"date":"24.12.2026","marks":{"Лабораторная":["5"]}}
                  ]
                }}
                """.trimIndent()
            )
        )
        assertEquals(5, marks.size)
        assertEquals(
            listOf(LocalDate.of(2026, 12, 24), LocalDate.of(2026, 12, 20), LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 10)),
            marks.map { it.date }
        )
        assertEquals(
            setOf("5", "4"),
            marks.filter { it.subject == "Алгебра" && it.description == "Ответ на уроке" }.map { it.value }.toSet()
        )
        assertTrue(marks.any { it.subject == "Алгебра" && it.value == "3" && it.description == "Контрольная работа" })
        assertEquals(LocalDate.of(2026, 12, 24), parseFlexibleDate("24.12.2026"))
        assertEquals(LocalDate.of(2026, 12, 24), parseFlexibleDate("2026-12-24T10:00:00"))
        assertEquals(LocalDate.of(2026, 12, 24), parseFlexibleDate("24.12.26"))
        assertNull(parseFlexibleDate("не дата"))
    }

    @Test
    fun modelUtilities() {
        assertEquals(5, markNumber("5"))
        assertEquals(5, markNumber("5-"))
        assertEquals(4, markNumber(" 4+ "))
        assertNull(markNumber("н/а"))
        assertNull(markNumber(""))
        assertEquals("15.01.2026", LocalDate.of(2026, 1, 15).toApiDate())
        assertEquals(LocalDate.of(2026, 1, 15), parseApiDate("15.01.2026"))
        assertNull(parseApiDate("2026-01-15"))

        assertEquals(LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 23).startOfWeek())
        assertEquals(LocalDate.of(2026, 12, 27), LocalDate.of(2026, 12, 23).endOfWeek())
        assertEquals("21–27 декабря", weekRangeLabel(LocalDate.of(2026, 12, 21)))
        assertEquals("28 декабря 2026 – 3 января 2027", weekRangeLabel(LocalDate.of(2026, 12, 28)))
        assertEquals("21–27 декабря", weekRangeLabel(LocalDate.of(2026, 12, 21).startOfWeek()))
        assertEquals("Понедельник", formatWeekday(LocalDate.of(2026, 12, 21)))
        assertEquals("Пн", shortWeekday(LocalDate.of(2026, 12, 21)))
        assertEquals("дек", shortMonth(LocalDate.of(2026, 12, 21)))

        assertEquals("Привет мир", cleanHtml("<p>Привет&nbsp;<b>мир</b></p>"))
        assertEquals("a\nb", cleanHtml("a<br/>b"))
        assertEquals("Ё", cleanHtml("&#1025;"))
    }

    @Test
    fun homeworkItemsHaveStableUniqueKeys() {
        val lesson = Lesson(
            id = "same",
            number = 1,
            discipline = "Алгебра",
            homework = listOf("Задача 1", "Задача 2")
        )
        val duplicateLesson = lesson.copy(discipline = "Геометрия", homework = listOf("Параграф 3"))
        val day = DiaryDay(date = LocalDate.of(2026, 12, 22), lessons = listOf(lesson, lesson))
        val items = homeworkItems(listOf(day, DiaryDay(date = LocalDate.of(2026, 12, 21), lessons = listOf(duplicateLesson))))
        assertEquals(5, items.size)
        assertEquals(5, items.map { it.key }.toSet().size)
        assertEquals(
            listOf(
                LocalDate.of(2026, 12, 21),
                LocalDate.of(2026, 12, 22), LocalDate.of(2026, 12, 22),
                LocalDate.of(2026, 12, 22), LocalDate.of(2026, 12, 22)
            ),
            items.map { it.date }
        )
        assertEquals(listOf("Параграф 3", "Задача 1", "Задача 2", "Задача 1", "Задача 2"), items.map { it.text })
        assertEquals(4.5, lesson.copy(marks = listOf(Mark("5"), Mark("4"))).averageMark()!!, 0.0001)
        assertNull(lesson.averageMark())
    }
}
