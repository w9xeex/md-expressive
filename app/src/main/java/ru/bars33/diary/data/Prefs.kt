package ru.bars33.diary.data

import android.content.Context

class AppPrefs(context: Context) {

    private val sp = context.applicationContext
        .getSharedPreferences("bars33_prefs", Context.MODE_PRIVATE)

    var cookieHeader: String
        get() = sp.getString(KEY_COOKIE, "").orEmpty()
        set(value) = sp.edit().putString(KEY_COOKIE, value).apply()

    /** CSRF-токен сайта (заголовок X-CSRFToken), нужен для части запросов к личному кабинету. */
    var csrfToken: String
        get() = sp.getString(KEY_CSRF, "").orEmpty()
        set(value) = sp.edit().putString(KEY_CSRF, value).apply()

    var demoMode: Boolean
        get() = sp.getBoolean(KEY_DEMO, false)
        set(value) = sp.edit().putBoolean(KEY_DEMO, value).apply()

    var themeMode: String
        get() = sp.getString(KEY_THEME, "system") ?: "system"
        set(value) = sp.edit().putString(KEY_THEME, value).apply()

    var dynamicColor: Boolean
        get() = sp.getBoolean(KEY_DYNAMIC_COLOR, true)
        set(value) = sp.edit().putBoolean(KEY_DYNAMIC_COLOR, value).apply()

    var homeworkDone: Set<String>
        get() = sp.getStringSet(KEY_HOMEWORK_DONE, emptySet())?.toSet().orEmpty()
        set(value) = sp.edit().putStringSet(KEY_HOMEWORK_DONE, value).apply()

    // ---- Дополнительные настройки оформления ----

    var hideWeekends: Boolean
        get() = sp.getBoolean(KEY_HIDE_WEEKENDS, false)
        set(value) = sp.edit().putBoolean(KEY_HIDE_WEEKENDS, value).apply()

    var fontScale: Float
        get() = sp.getFloat(KEY_FONT_SCALE, 1f)
        set(value) = sp.edit().putFloat(KEY_FONT_SCALE, value).apply()

    var compactCards: Boolean
        get() = sp.getBoolean(KEY_COMPACT_CARDS, false)
        set(value) = sp.edit().putBoolean(KEY_COMPACT_CARDS, value).apply()

    var cornerRadiusDp: Float
        get() = sp.getFloat(KEY_CORNER_RADIUS, 20f)
        set(value) = sp.edit().putFloat(KEY_CORNER_RADIUS, value).apply()

    var showLessonTopics: Boolean
        get() = sp.getBoolean(KEY_SHOW_TOPICS, true)
        set(value) = sp.edit().putBoolean(KEY_SHOW_TOPICS, value).apply()

    var animationSpeed: String
        get() = sp.getString(KEY_ANIMATION_SPEED, "normal") ?: "normal"
        set(value) = sp.edit().putString(KEY_ANIMATION_SPEED, value).apply()

    var hideImportantTalk: Boolean
        get() = sp.getBoolean(KEY_HIDE_IMPORTANT_TALK, false)
        set(value) = sp.edit().putBoolean(KEY_HIDE_IMPORTANT_TALK, value).apply()

    var floatingNavBar: Boolean
        get() = sp.getBoolean(KEY_FLOATING_NAV, false)
        set(value) = sp.edit().putBoolean(KEY_FLOATING_NAV, value).apply()

    var autoUpdateCheck: Boolean
        get() = sp.getBoolean(KEY_AUTO_UPDATE, true)
        set(value) = sp.edit().putBoolean(KEY_AUTO_UPDATE, value).apply()

    var lastUpdateCheckAt: Long
        get() = sp.getLong(KEY_LAST_UPDATE_CHECK, 0L)
        set(value) = sp.edit().putLong(KEY_LAST_UPDATE_CHECK, value).apply()

    /**
     * Пользовательские правки домашнего задания (только на этом устройстве, визуально).
     * Ключ — `ключ задания` из [HomeworkItem.key], значение — новый текст.
     */
    var homeworkEdits: Map<String, String>
        get() = sp.getStringSet(KEY_HOMEWORK_EDITS, emptySet()).orEmpty()
            .mapNotNull { entry ->
                val index = entry.indexOf('|')
                if (index <= 0) null else entry.substring(0, index) to entry.substring(index + 1)
            }
            .toMap()
        set(value) = sp.edit().apply {
            putStringSet(KEY_HOMEWORK_EDITS, value.map { "${it.key}|${it.value}" }.toSet())
        }.apply()

    /** Пользовательские цвета предметов: предмет → цвет в формате #RRGGBB. */
    var subjectColors: Map<String, String>
        get() = sp.getStringSet(KEY_SUBJECT_COLORS, emptySet()).orEmpty()
            .mapNotNull { entry ->
                val index = entry.indexOf('|')
                if (index <= 0) null else entry.substring(0, index) to entry.substring(index + 1)
            }
            .toMap()
        set(value) = sp.edit().apply {
            putStringSet(KEY_SUBJECT_COLORS, value.map { "${it.key}|${it.value}" }.toSet())
        }.apply()

    /** Путь к локально сохранённой аватарке (файл во внутренней памяти приложения). */
    var avatarPath: String
        get() = sp.getString(KEY_AVATAR_PATH, "").orEmpty()
        set(value) = sp.edit().putString(KEY_AVATAR_PATH, value).apply()

    /** Свёрнутость секций профиля (запоминается между запусками). */
    var appearanceExpanded: Boolean
        get() = sp.getBoolean(KEY_APPEARANCE_EXPANDED, true)
        set(value) = sp.edit().putBoolean(KEY_APPEARANCE_EXPANDED, value).apply()

    var extraExpanded: Boolean
        get() = sp.getBoolean(KEY_EXTRA_EXPANDED, true)
        set(value) = sp.edit().putBoolean(KEY_EXTRA_EXPANDED, value).apply()

    /** Тексты виджета для состояния «уроки кончились» и «выходной». */
    var widgetAfterSchoolText: String
        get() = sp.getString(KEY_WIDGET_AFTER_SCHOOL, "Уроки закончились").orEmpty()
        set(value) = sp.edit().putString(KEY_WIDGET_AFTER_SCHOOL, value).apply()

    var widgetWeekendText: String
        get() = sp.getString(KEY_WIDGET_WEEKEND, "Выходной").orEmpty()
        set(value) = sp.edit().putString(KEY_WIDGET_WEEKEND, value).apply()

    /** Снимок расписания недели (JSON) для виджета. */
    var widgetSnapshot: String
        get() = sp.getString(KEY_WIDGET_SNAPSHOT, "").orEmpty()
        set(value) = sp.edit().putString(KEY_WIDGET_SNAPSHOT, value).apply()

    private companion object {
        const val KEY_COOKIE = "cookie_header"
        const val KEY_CSRF = "csrf_token"
        const val KEY_DEMO = "demo_mode"
        const val KEY_THEME = "theme_mode"
        const val KEY_DYNAMIC_COLOR = "dynamic_color"
        const val KEY_HOMEWORK_DONE = "homework_done"
        const val KEY_HOMEWORK_EDITS = "homework_edits"
        const val KEY_HIDE_WEEKENDS = "hide_weekends"
        const val KEY_FONT_SCALE = "font_scale"
        const val KEY_COMPACT_CARDS = "compact_cards"
        const val KEY_CORNER_RADIUS = "corner_radius_dp"
        const val KEY_SHOW_TOPICS = "show_lesson_topics"
        const val KEY_ANIMATION_SPEED = "animation_speed"
        const val KEY_HIDE_IMPORTANT_TALK = "hide_important_talk"
        const val KEY_FLOATING_NAV = "floating_nav_bar"
        const val KEY_AUTO_UPDATE = "auto_update_check"
        const val KEY_LAST_UPDATE_CHECK = "last_update_check_at"
        const val KEY_SUBJECT_COLORS = "subject_colors"
        const val KEY_AVATAR_PATH = "avatar_path"
        const val KEY_APPEARANCE_EXPANDED = "profile_appearance_expanded"
        const val KEY_EXTRA_EXPANDED = "profile_extra_expanded"
        const val KEY_WIDGET_AFTER_SCHOOL = "widget_after_school_text"
        const val KEY_WIDGET_WEEKEND = "widget_weekend_text"
        const val KEY_WIDGET_SNAPSHOT = "widget_snapshot"
    }
}
