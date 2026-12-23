package ru.bars33.diary.data

import java.time.DayOfWeek
import java.time.LocalDate

object DemoData {

    const val FIO = "Иванов Иван Иванович"

    val child = Child(
        id = "demo-8a",
        name = "8 «А» класс",
        school = "МБОУ «Средняя школа № 33» г. Владимира"
    )

    val user = UserInfo(
        fio = FIO,
        children = listOf(child),
        profileId = "demo",
        type = "student",
        loginMethod = "demo"
    )

    private data class Seed(
        val discipline: String,
        val teacher: String,
        val room: String,
        val topic: String,
        val homework: String? = null
    )

    private val times = listOf(
        "08:30" to "09:15",
        "09:25" to "10:10",
        "10:25" to "11:10",
        "11:25" to "12:10",
        "12:25" to "13:10",
        "13:20" to "14:05",
        "14:15" to "15:00"
    )

    private val schedule: Map<DayOfWeek, List<Seed>> = mapOf(
        DayOfWeek.MONDAY to listOf(
            Seed("Разговоры о важном", "Петрова Е. В.", "204", "«Как пишут законы?»"),
            Seed("Алгебра", "Смирнова Н. А.", "305", "Квадратные уравнения", "№ 12.4–12.7, с. 84"),
            Seed("Русский язык", "Кузнецова О. В.", "204", "Сложносочинённое предложение", "Упр. 214, разбор по составу"),
            Seed("Литература", "Кузнецова О. В.", "204", "А. С. Пушкин. «Капитанская дочка»", "Прочитать главу 3, ответить на вопросы"),
            Seed("История", "Морозов Д. С.", "211", "Внешняя политика Екатерины II", "§ 14, вопросы 1–3 устно"),
            Seed("Английский язык", "Белова А. И.", "302", "Present Perfect", "Workbook p. 42, ex. 5–7"),
            Seed("Физическая культура", "Орлов В. П.", "Спортзал", "Баскетбол: ведение мяча")
        ),
        DayOfWeek.TUESDAY to listOf(
            Seed("Геометрия", "Смирнова Н. А.", "305", "Признаки подобия треугольников", "№ 15.8, 15.10"),
            Seed("Русский язык", "Кузнецова О. В.", "204", "Знаки препинания в ССП", "Упр. 220, выучить правило"),
            Seed("Английский язык", "Белова А. И.", "302", "Present Perfect vs Past Simple", "Составить 6 предложений о каникулах"),
            Seed("Физика", "Тимофеев И. А.", "308", "Электрическое напряжение", "§ 21, упр. 14 (1, 2)"),
            Seed("История", "Морозов Д. С.", "211", "Русско-турецкая война 1787–1791 гг.", "Заполнить таблицу «Итоги войны»"),
            Seed("Литература", "Кузнецова О. В.", "204", "Образ Пугачёва в повести", "Выписать цитаты к образу Пугачёва")
        ),
        DayOfWeek.WEDNESDAY to listOf(
            Seed("Алгебра", "Смирнова Н. А.", "305", "Решение квадратных уравнений", "№ 12.12–12.15"),
            Seed("Химия", "Захарова М. Ю.", "310", "Кислоты и их свойства", "§ 18, упр. 4, 5"),
            Seed("Биология", "Лебедева С. Н.", "206", "Пищеварительная система", "§ 23, заполнить таблицу"),
            Seed("Русский язык", "Кузнецова О. В.", "204", "Обособленные определения", "Упр. 228, подготовиться к диктанту"),
            Seed("География", "Николаева Т. В.", "209", "Климат Владимирской области", "Нанести на контурную карту крупные реки"),
            Seed("ОБЖ", "Соколов А. Н.", "208", "Безопасность на водоёмах"),
            Seed("Физическая культура", "Орлов В. П.", "Спортзал", "Волейбол: приём мяча")
        ),
        DayOfWeek.THURSDAY to listOf(
            Seed("Геометрия", "Смирнова Н. А.", "305", "Решение задач на подобие", "№ 15.17, 15.19"),
            Seed("История", "Морозов Д. С.", "211", "Внутренняя политика Павла I", "§ 15, краткий конспект"),
            Seed("Обществознание", "Морозов Д. С.", "211", "Экономика семьи", "Составить семейный бюджет на неделю"),
            Seed("Английский язык", "Белова А. И.", "302", "Reading: Great Inventions", "Перевод текста, выучить новые слова"),
            Seed("Русский язык", "Кузнецова О. В.", "204", "Контрольный диктант"),
            Seed("Литература", "Кузнецова О. В.", "204", "«Дубровский»: анализ эпизода", "Письменный ответ на вопрос № 4"),
            Seed("Технология", "Гусев П. А.", "Мастерская", "Проект «Изделие из древесины»", "Принести чертёж изделия")
        ),
        DayOfWeek.FRIDAY to listOf(
            Seed("Алгебра", "Смирнова Н. А.", "305", "Теорема Виета", "№ 13.2–13.5"),
            Seed("Физика", "Тимофеев И. А.", "308", "Лабораторная работа № 4", "Оформить вывод к работе"),
            Seed("Информатика", "Волкова Е. Д.", "307", "Алгоритмы и исполнители", "Доделать задание в тренажёре"),
            Seed("Биология", "Лебедева С. Н.", "206", "Обмен веществ", "§ 24, ответить на вопросы"),
            Seed("География", "Николаева Т. В.", "209", "Население Центральной России", "Сообщение о городах Золотого кольца"),
            Seed("Музыка", "Романова И. В.", "215", "Русская музыкальная классика"),
            Seed("Классный час", "Петрова Е. В.", "204", "Итоги недели")
        ),
        DayOfWeek.SATURDAY to listOf(
            Seed("Русский язык", "Кузнецова О. В.", "204", "Повторение: орфография", "Карточка № 7"),
            Seed("Литература", "Кузнецова О. В.", "204", "Внеклассное чтение", "Прочитать рассказ А. П. Чехова «Толстый и тонкий»"),
            Seed("История", "Морозов Д. С.", "211", "Культура России XVIII века"),
            Seed("Проектная деятельность", "Волкова Е. Д.", "307", "Защита мини-проектов", "Подготовить презентацию")
        ),
        DayOfWeek.SUNDAY to emptyList()
    )

    private val averages = listOf(
        SubjectAverage("Информатика", 4.75),
        SubjectAverage("Музыка", 5.0),
        SubjectAverage("Физическая культура", 5.0),
        SubjectAverage("ОБЖ", 4.8),
        SubjectAverage("Литература", 4.63),
        SubjectAverage("География", 4.6),
        SubjectAverage("Биология", 4.55),
        SubjectAverage("Английский язык", 4.5),
        SubjectAverage("Алгебра", 4.42),
        SubjectAverage("Геометрия", 4.35),
        SubjectAverage("История", 4.33),
        SubjectAverage("Русский язык", 4.28),
        SubjectAverage("Обществознание", 4.2),
        SubjectAverage("Физика", 4.1),
        SubjectAverage("Химия", 4.0),
        SubjectAverage("Технология", 4.7)
    )

    private val totalsInfo = TotalsInfo(
        period = "2 четверть",
        periodTypes = listOf("1 четверть", "2 четверть", "1 полугодие", "Год"),
        subjects = linkedMapOf(
            "Алгебра" to listOf("4", "5", "5", "5"),
            "Геометрия" to listOf("4", "4", "4", "0"),
            "Русский язык" to listOf("4", "4", "4", "0"),
            "Литература" to listOf("5", "5", "5", "0"),
            "Английский язык" to listOf("5", "4", "5", "0"),
            "История" to listOf("4", "4", "4", "0"),
            "Обществознание" to listOf("4", "4", "4", "0"),
            "Физика" to listOf("4", "4", "4", "0"),
            "Химия" to listOf("4", "4", "4", "0"),
            "Биология" to listOf("5", "5", "5", "0"),
            "География" to listOf("5", "5", "5", "0"),
            "Информатика" to listOf("5", "5", "5", "0"),
            "Физическая культура" to listOf("5", "5", "5", "0"),
            "ОБЖ" to listOf("5", "5", "5", "0"),
            "Музыка" to listOf("5", "5", "5", "0"),
            "Технология" to listOf("5", "4", "5", "0")
        )
    )

    private val markPattern = listOf("5", "4", "4", "5", "3", "4", "5", "4", "5", "4", "4", "5")

    private fun markDescription(discipline: String, index: Int): String = when (discipline) {
        "Алгебра", "Геометрия", "Физика", "Химия" ->
            if (index % 2 == 0) "Контрольная работа" else "Самостоятельная работа"
        "Русский язык", "Литература", "Английский язык", "История", "Обществознание" ->
            if (index % 2 == 0) "Устный ответ" else "Домашняя работа"
        "Физическая культура", "Музыка", "Технология", "ОБЖ", "Информатика", "География", "Биология" ->
            "Работа на уроке"
        else -> "Активность на уроке"
    }

    private fun buildMarks(weekStart: LocalDate, day: DayOfWeek, index: Int, discipline: String): List<Mark> {
        val marks = mutableListOf<Mark>()
        if ((index + day.value) % 2 == 0) {
            val seed = weekStart.toEpochDay() + day.value * 3L + index * 5L
            val value = markPattern[(seed.mod(markPattern.size.toLong())).toInt()]
            marks.add(Mark(value, markDescription(discipline, index)))
            if (index % 3 == 0) {
                marks.add(Mark(if (value == "3") "4" else "5", "Домашняя работа"))
            }
        }
        return marks
    }

    fun weekData(weekStart: LocalDate): WeekData {
        val start = weekStart.startOfWeek()
        val days = (0L..6L).map { offset ->
            val date = start.plusDays(offset)
            val seeds = schedule[date.dayOfWeek].orEmpty()
            if (seeds.isEmpty()) {
                DiaryDay(date = date, kind = "Выходной", lessons = emptyList())
            } else {
                val lessons = seeds.mapIndexed { index, seed ->
                    val (startTime, endTime) = times.getOrElse(index) { "15:10" to "15:55" }
                    Lesson(
                        id = "${start.toEpochDay()}-${date.dayOfWeek.value}-$index",
                        number = index + 1,
                        startTime = startTime,
                        endTime = endTime,
                        discipline = seed.discipline,
                        teacher = seed.teacher,
                        room = seed.room,
                        topic = seed.topic,
                        homework = listOfNotNull(seed.homework?.let(::cleanHtml)),
                        marks = buildMarks(start, date.dayOfWeek, index, seed.discipline)
                    )
                }
                DiaryDay(date = date, kind = null, lessons = lessons)
            }
        }

        return WeekData(
            days = days,
            averages = ProgressInfo(
                subPeriod = "2 четверть",
                self = averages,
                total = 4.5
            ),
            totals = totalsInfo
        )
    }
}
