package ru.bars33.diary.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import java.time.LocalDate

/**
 * Разбор ответов REST API «БАРС.Web-Образование».
 * Вынесен отдельно от сетевого клиента, чтобы его можно было покрыть unit-тестами.
 */
internal object BarsParser {

    fun parseUser(root: JsonObject, loginMethod: String): UserInfo {
        val rawFio = firstText(root, "fio,full_name,FIO,name")
        val fio = cleanHtml(rawFio)

        // REST API: [["id","имя","школа"], ...]. Пользовательский API личного кабинета:
        // {id, name, school} или вложенный список person/childs.
        val rawChildren = root["childs"].asArray()
            ?: root["children"].asArray()
            ?: root["childs_list"].asArray()
            ?: root["pupils"].asArray()
        val children = rawChildren?.mapNotNull { childElement ->
            when (val item = childElement) {
                is JsonArray -> {
                    val id = item.getOrNull(0).text().trim()
                    if (id.isBlank()) return@mapNotNull null
                    Child(
                        id = id,
                        name = cleanHtml(item.getOrNull(1).text()),
                        school = cleanHtml(item.getOrNull(2).text())
                    )
                }
                is JsonObject -> {
                    val idObj = item["id"].text().ifBlank { item["pupil_id"].text() }.ifBlank {
                        item["person_id"].text()
                    }.trim()
                    if (idObj.isBlank()) return@mapNotNull null
                    Child(
                        id = idObj,
                        name = cleanHtml(firstText(item, "name,fio,full_name,label")),
                        school = cleanHtml(
                            firstText(item, "school,school_name,organization,edu_org")
                        ).ifBlank { cleanHtml(item["class"].text()) }
                    )
                }
                else -> null
            }
        }.orEmpty()

        val profileId = firstText(root, "profile_id,auth_user_profile_id,user_profile_id,id")
        val safeChildren = children.ifEmpty {
            listOf(
                Child(
                    id = profileId.ifBlank { "0" },
                    name = fio,
                    school = ""
                )
            )
        }

        return UserInfo(
            fio = fio.ifBlank { safeChildren.first().name },
            children = safeChildren,
            profileId = profileId,
            type = firstText(root, "type,role,user_type"),
            loginMethod = loginMethod
        )
    }

    /** Возвращает текст первого непустого поля из списка через запятую. */
    private fun firstText(obj: JsonObject, fields: String): String {
        fields.split(",").forEach { field ->
            val value = obj[field.trim()].text()
            if (value.isNotBlank()) return value
        }
        return ""
    }

    fun parseDiary(root: JsonObject): List<DiaryDay> {
        val days = mutableListOf<DiaryDay>()
        root["days"].asArray()?.forEach { dayElement ->
            val arr = dayElement as? JsonArray ?: return@forEach
            val date = parseApiDate(arr.getOrNull(0).text()) ?: return@forEach
            val info = arr.getOrNull(1).objOrNull()
            val kind = cleanHtml(info?.get("kind").text()).ifBlank { null }
            val lessons = info?.get("lessons").asArray()
                ?.mapIndexedNotNull { index, element -> parseLesson(element, index) }
                .orEmpty()
            days.add(DiaryDay(date = date, kind = kind, lessons = lessons))
        }
        return days.sortedBy { it.date }
    }

    /**
     * Разбор `/rest/lessons_scores`: все оценки текущего периода по предметам.
     * Формат: `{ "data": { "Алгебра": [ { "date": "...", "marks": { "Описание": ["5"] } } ] } }`.
     */
    fun parseLessonsScores(root: JsonObject): List<PeriodMark> {
        val result = mutableListOf<PeriodMark>()
        val data = root["data"].objOrNull() ?: return emptyList()
        for ((rawSubject, scoresElement) in data) {
            val subject = cleanHtml(rawSubject).trim()
            val scores = scoresElement.asArray() ?: continue
            for (scoreElement in scores) {
                val score = scoreElement.objOrNull() ?: continue
                val date = parseFlexibleDate(score["date"].text())
                when (val marksElement = score["marks"]) {
                    is JsonObject -> {
                        for ((rawDescription, gradesElement) in marksElement) {
                            val description = cleanHtml(rawDescription).trim()
                            for (value in gradeTokens(gradesElement)) {
                                result.add(PeriodMark(subject, date, description, value))
                            }
                        }
                    }
                    is JsonArray -> {
                        for (item in marksElement) {
                            val obj = item.objOrNull()
                            if (obj != null) {
                                val description = cleanHtml(
                                    obj["description"].text().ifBlank { obj["name"].text() }
                                ).trim()
                                val value = cleanHtml(
                                    obj["mark"].text().ifBlank { obj["value"].text() }
                                ).trim()
                                if (value.isNotBlank()) {
                                    result.add(PeriodMark(subject, date, description, value))
                                }
                            } else {
                                for (value in gradeTokens(item)) {
                                    result.add(PeriodMark(subject, date, "", value))
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            }
        }
        return result.sortedWith(
            compareByDescending<PeriodMark> { it.date ?: LocalDate.MIN }
                .thenBy { it.subject }
        )
    }

    private fun gradeTokens(element: JsonElement?): List<String> = when (element) {
        null, is JsonNull -> emptyList()
        is JsonArray -> element.flatMap { gradeTokens(it) }
        is JsonObject -> gradeTokens(element["mark"] ?: element["value"])
        is JsonPrimitive -> element.content
            .split(Regex("[\\s,;]+"))
            .map { cleanHtml(it).trim() }
            .filter { it.isNotBlank() }
        else -> emptyList()
    }

    fun parseProgress(root: JsonObject): ProgressInfo {
        val self = root["self"].objOrNull()
        val data = self?.get("data").objOrNull()
        val averages = data?.entries
            ?.mapNotNull { (subject, value) ->
                val average = value.asDouble() ?: return@mapNotNull null
                SubjectAverage(cleanHtml(subject), average)
            }
            ?.sortedByDescending { it.average }
            .orEmpty()

        return ProgressInfo(
            subPeriod = root["subperiod"].text().ifBlank { root["sub_period"].text() },
            self = averages,
            total = self?.get("total").asDouble()
        )
    }

    fun parseTotals(root: JsonObject): TotalsInfo {
        val periodTypes = root["period_types"].asArray()?.map { it.text() }.orEmpty()
        val subjects = linkedMapOf<String, List<String>>()
        root["subjects"].objOrNull()?.forEach { (subject, values) ->
            subjects[cleanHtml(subject)] = values.asArray()?.map { it.text() } ?: emptyList()
        }
        return TotalsInfo(
            period = root["period"].text(),
            periodTypes = periodTypes,
            subjects = subjects
        )
    }

    private fun parseLesson(element: JsonElement, index: Int): Lesson? {
        val obj = element as? JsonObject ?: return null
        val lessonInfo = obj["lesson"].asArray()
        val lessonId = lessonInfo?.getOrNull(0).text().orEmpty()
            .ifBlank { "lesson-$index" }
        val lessonName = lessonInfo?.getOrNull(1).text().orEmpty()
        val number = Regex("\\d+").find(lessonName)?.value?.toIntOrNull() ?: (index + 1)
        val start = lessonInfo?.getOrNull(2).text().orEmpty()
        val end = lessonInfo?.getOrNull(3).text().orEmpty()

        val homework = buildList {
            obj["homework"].asArray()?.forEach { item ->
                if (item is JsonPrimitive && item !is JsonNull) add(cleanHtml(item.content))
            }
            obj["individualhomework"].asArray()?.forEach { item ->
                if (item is JsonPrimitive && item !is JsonNull) add(cleanHtml(item.content))
            }
        }.filter { it.isNotBlank() }.distinct()

        val attendance = when (val raw = obj["attendance"]) {
            is JsonArray -> raw.map { it.text() }.lastOrNull { it.isNotBlank() }.orEmpty()
            else -> raw.text()
        }

        val discipline = cleanHtml(obj["discipline"].text()).ifBlank { "Урок" }

        return Lesson(
            id = lessonId,
            number = number,
            startTime = start,
            endTime = end,
            discipline = discipline,
            teacher = cleanHtml(obj["teacher"].text()),
            room = cleanHtml(obj["room"].text()),
            topic = cleanHtml(obj["subject"].text()),
            homework = homework,
            marks = parseMarks(obj["marks"]),
            comment = cleanHtml(obj["comment"].text()),
            attendance = cleanHtml(attendance)
        )
    }

    private fun parseMarks(element: JsonElement?): List<Mark> {
        val marks = mutableListOf<Mark>()
        val descriptions = mutableListOf<String>()
        val gradeRegex = Regex("^[1-5][+-]?$")
        val dateRegex = Regex("^\\d{1,2}[./]\\d{1,2}([./]\\d{2,4})?$")

        fun isGradeToken(value: String): Boolean =
            gradeRegex.matches(value) ||
                value.equals("н/а", ignoreCase = true) ||
                value.equals("зач", ignoreCase = true) ||
                value.equals("незач", ignoreCase = true)

        fun looksLikeDescription(value: String): Boolean =
            value.length in 2..160 &&
                !dateRegex.matches(value) &&
                !value.matches(Regex("^\\d+$")) &&
                !value.startsWith("{") &&
                !value.startsWith("[")

        fun walk(node: JsonElement?, inheritedDescription: String) {
            when (node) {
                null, is JsonNull -> Unit
                is JsonArray -> {
                    var description = inheritedDescription
                    for (child in node) {
                        if (child is JsonPrimitive && child !is JsonNull) {
                            val value = child.content.trim()
                            if (value.isEmpty()) continue
                            if (isGradeToken(value)) {
                                marks.add(Mark(value, description))
                            } else if (description.isBlank() && looksLikeDescription(value)) {
                                description = cleanHtml(value)
                                if (description.isNotBlank()) descriptions.add(description)
                            }
                        } else {
                            walk(child, description)
                        }
                    }
                }
                is JsonObject -> {
                    val direct = node["mark"].text().trim().ifBlank { node["value"].text().trim() }
                    val description = cleanHtml(
                        node["description"].text().ifBlank { node["name"].text() }
                    )
                    if (description.isNotBlank()) descriptions.add(description)
                    if (direct.isNotBlank()) {
                        direct.split(Regex("[\\s,;]+"))
                            .filter { isGradeToken(it) }
                            .forEach { marks.add(Mark(it, description)) }
                    } else {
                        node.values.forEach { walk(it, description.ifBlank { inheritedDescription }) }
                    }
                }
                is JsonPrimitive -> {
                    val value = node.content.trim()
                    if (isGradeToken(value)) marks.add(Mark(value, inheritedDescription))
                }
            }
        }

        walk(element, "")
        val fallbackDescription = descriptions.firstOrNull().orEmpty()
        return marks
            .map { if (it.description.isBlank()) it.copy(description = fallbackDescription) else it }
            .distinctBy { it.value to it.description }
    }

    // ---------------------------------------------------------------------
    // JSON helpers
    // ---------------------------------------------------------------------

    private fun JsonElement?.text(): String = when (this) {
        null, is JsonNull -> ""
        is JsonPrimitive -> content
        is JsonObject -> this["name"].text().ifBlank { this["value"].text() }
        is JsonArray -> joinToString(", ") { it.text() }
    }

    private fun JsonElement?.asDouble(): Double? = (this as? JsonPrimitive)?.let { primitive ->
        primitive.doubleOrNull ?: primitive.content.trim().replace(',', '.').toDoubleOrNull()
    }

    private fun JsonElement?.objOrNull(): JsonObject? = this as? JsonObject

    private fun JsonElement?.asArray(): JsonArray? = this as? JsonArray

    @Suppress("unused")
    private fun JsonElement?.asBool(): Boolean? = (this as? JsonPrimitive)?.booleanOrNull
}
