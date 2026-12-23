package ru.bars33.diary.data

/** Урок «Разговоры о важном» — его можно скрыть настройкой. */
fun Lesson.isImportantTalk(): Boolean =
    discipline.contains("Разговоры о важном", ignoreCase = true)

/** Убирает «Разговоры о важном» из уроков, если включено скрытие. */
fun DiaryDay.withoutImportantTalk(hide: Boolean): DiaryDay {
    if (!hide) return this
    val filtered = lessons.filterNot { it.isImportantTalk() }
    return if (filtered.size == lessons.size) this else copy(lessons = filtered)
}

/** Убирает предмет «Разговоры о важном» из средних баллов. */
fun ProgressInfo.withoutImportantTalk(hide: Boolean): ProgressInfo {
    if (!hide) return this
    val filtered = self.filterNot { it.subject.contains("Разговоры о важном", ignoreCase = true) }
    return if (filtered.size == self.size) this else copy(self = filtered)
}

/** Убирает предмет «Разговоры о важном» из итоговых оценок. */
fun TotalsInfo.withoutImportantTalk(hide: Boolean): TotalsInfo {
    if (!hide) return this
    val filtered = subjects.filterKeys { !it.contains("Разговоры о важном", ignoreCase = true) }
    return if (filtered.size == subjects.size) this else copy(subjects = filtered)
}
