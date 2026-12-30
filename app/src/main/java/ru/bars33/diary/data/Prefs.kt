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
        get() = sp.getBoolean(KEY_FLOATING_NAV, true)
        set(value) = sp.edit().putBoolean(KEY_FLOATING_NAV, value).apply()

    /** Показывать карточку «Средний балл за неделю» в дневнике. */
    var showWeekAverage: Boolean
        get() = sp.getBoolean(KEY_SHOW_WEEK_AVERAGE, true)
        set(value) = sp.edit().putBoolean(KEY_SHOW_WEEK_AVERAGE, value).apply()

    var autoUpdateCheck: Boolean
        get() = sp.getBoolean(KEY_AUTO_UPDATE, true)
        set(value) = sp.edit().putBoolean(KEY_AUTO_UPDATE, value).apply()

    var lastUpdateCheckAt: Long
        get() = sp.getLong(KEY_LAST_UPDATE_CHECK, 0L)
        set(value) = sp.edit().putLong(KEY_LAST_UPDATE_CHECK, value).apply()

    // ---- Цвет, тема, обои ----

    var accentId: String
        get() = sp.getString(KEY_ACCENT_ID, "MONET") ?: "MONET"
        set(value) = sp.edit().putString(KEY_ACCENT_ID, value).apply()

    var customAccentArgb: Int
        get() = sp.getInt(KEY_CUSTOM_ACCENT, 0xFF4C5FD7.toInt())
        set(value) = sp.edit().putInt(KEY_CUSTOM_ACCENT, value).apply()

    var amoledBlack: Boolean
        get() = sp.getBoolean(KEY_AMOLED, false)
        set(value) = sp.edit().putBoolean(KEY_AMOLED, value).apply()

    var themeReveal: Boolean
        get() = sp.getBoolean(KEY_THEME_REVEAL, true)
        set(value) = sp.edit().putBoolean(KEY_THEME_REVEAL, value).apply()

    var wallpaperPath: String
        get() = sp.getString(KEY_WALLPAPER_PATH, "").orEmpty()
        set(value) = sp.edit().putString(KEY_WALLPAPER_PATH, value).apply()

    var wallpaperDarken: Float
        get() = sp.getFloat(KEY_WALLPAPER_DARKEN, 0.35f)
        set(value) = sp.edit().putFloat(KEY_WALLPAPER_DARKEN, value).apply()

    var wallpaperBlur: Float
        get() = sp.getFloat(KEY_WALLPAPER_BLUR, 0f)
        set(value) = sp.edit().putFloat(KEY_WALLPAPER_BLUR, value).apply()

    var cardOpacity: Float
        get() = sp.getFloat(KEY_CARD_OPACITY, 1f)
        set(value) = sp.edit().putFloat(KEY_CARD_OPACITY, value).apply()

    var dockOpacity: Float
        get() = sp.getFloat(KEY_DOCK_OPACITY, 1f)
        set(value) = sp.edit().putFloat(KEY_DOCK_OPACITY, value).apply()

    var liquidGlass: Boolean
        get() = sp.getBoolean(KEY_LIQUID_GLASS, false)
        set(value) = sp.edit().putBoolean(KEY_LIQUID_GLASS, value).apply()

    // ---- Типографика ----

    var fontId: String
        get() = sp.getString(KEY_FONT_ID, "system") ?: "system"
        set(value) = sp.edit().putString(KEY_FONT_ID, value).apply()

    var fontBoldness: Int
        get() = sp.getInt(KEY_FONT_BOLDNESS, 0)
        set(value) = sp.edit().putInt(KEY_FONT_BOLDNESS, value).apply()

    /** Путь к пользовательскому файлу шрифта во внутренней памяти приложения. */
    var customFontPath: String
        get() = sp.getString(KEY_CUSTOM_FONT_PATH, "").orEmpty()
        set(value) = sp.edit().putString(KEY_CUSTOM_FONT_PATH, value).apply()

    /** Отображаемое имя пользовательского шрифта (имя выбранного файла). */
    var customFontName: String
        get() = sp.getString(KEY_CUSTOM_FONT_NAME, "").orEmpty()
        set(value) = sp.edit().putString(KEY_CUSTOM_FONT_NAME, value).apply()

    // ---- Уведомления об оценках ----

    var gradeNotifications: Boolean
        get() = sp.getBoolean(KEY_GRADE_NOTIFICATIONS, false)
        set(value) = sp.edit().putBoolean(KEY_GRADE_NOTIFICATIONS, value).apply()

    /** Ключи уже известных оценок, чтобы не уведомлять о них повторно. */
    var knownMarkKeys: Set<String>
        get() = sp.getStringSet(KEY_KNOWN_MARKS, emptySet())?.toSet().orEmpty()
        set(value) = sp.edit().putStringSet(KEY_KNOWN_MARKS, value).apply()

    /** Дети, для которых начальный снимок оценок уже сохранён (первый запуск без уведомлений). */
    var marksSeededChildren: Set<String>
        get() = sp.getStringSet(KEY_MARKS_SEEDED, emptySet())?.toSet().orEmpty()
        set(value) = sp.edit().putStringSet(KEY_MARKS_SEEDED, value).apply()

    // ---- Навигация ----

    var dockStyle: String
        get() = sp.getString(KEY_DOCK_STYLE, "segments") ?: "segments"
        set(value) = sp.edit().putString(KEY_DOCK_STYLE, value).apply()

    var dockAction: String
        get() = sp.getString(KEY_DOCK_ACTION, "settings") ?: "settings"
        set(value) = sp.edit().putString(KEY_DOCK_ACTION, value).apply()

    var dockTabs: String
        get() = sp.getString(KEY_DOCK_TABS, "") ?: ""
        set(value) = sp.edit().putString(KEY_DOCK_TABS, value).apply()

    var startTab: String
        get() = sp.getString(KEY_START_TAB, "DIARY") ?: "DIARY"
        set(value) = sp.edit().putString(KEY_START_TAB, value).apply()

    var showTopMenu: Boolean
        get() = sp.getBoolean(KEY_TOP_MENU, true)
        set(value) = sp.edit().putBoolean(KEY_TOP_MENU, value).apply()

    // ---- Снег и атмосфера ----

    var snowMode: String
        get() = sp.getString(KEY_SNOW_MODE, "OFF") ?: "OFF"
        set(value) = sp.edit().putString(KEY_SNOW_MODE, value).apply()

    var snowShape: String
        get() = sp.getString(KEY_SNOW_SHAPE, "CIRCLE") ?: "CIRCLE"
        set(value) = sp.edit().putString(KEY_SNOW_SHAPE, value).apply()

    var snowCount: Int
        get() = sp.getInt(KEY_SNOW_COUNT, 60)
        set(value) = sp.edit().putInt(KEY_SNOW_COUNT, value).apply()

    var snowSpeed: Float
        get() = sp.getFloat(KEY_SNOW_SPEED, 65f)
        set(value) = sp.edit().putFloat(KEY_SNOW_SPEED, value).apply()

    var snowWind: Float
        get() = sp.getFloat(KEY_SNOW_WIND, 25f)
        set(value) = sp.edit().putFloat(KEY_SNOW_WIND, value).apply()

    var snowSize: Float
        get() = sp.getFloat(KEY_SNOW_SIZE, 1f)
        set(value) = sp.edit().putFloat(KEY_SNOW_SIZE, value).apply()

    var snowOverCards: Boolean
        get() = sp.getBoolean(KEY_SNOW_OVER, false)
        set(value) = sp.edit().putBoolean(KEY_SNOW_OVER, value).apply()

    // ---- Анимации и тактильность ----

    var springPhysics: Boolean
        get() = sp.getBoolean(KEY_SPRING_PHYSICS, true)
        set(value) = sp.edit().putBoolean(KEY_SPRING_PHYSICS, value).apply()

    var hapticsEnabled: Boolean
        get() = sp.getBoolean(KEY_HAPTICS, true)
        set(value) = sp.edit().putBoolean(KEY_HAPTICS, value).apply()

    // ---- Приватность ----

    var privacyEnabled: Boolean
        get() = sp.getBoolean(KEY_PRIVACY_ENABLED, false)
        set(value) = sp.edit().putBoolean(KEY_PRIVACY_ENABLED, value).apply()

    var privacyHideName: Boolean
        get() = sp.getBoolean(KEY_PRIVACY_NAME, true)
        set(value) = sp.edit().putBoolean(KEY_PRIVACY_NAME, value).apply()

    var privacyHideSchool: Boolean
        get() = sp.getBoolean(KEY_PRIVACY_SCHOOL, true)
        set(value) = sp.edit().putBoolean(KEY_PRIVACY_SCHOOL, value).apply()

    var privacyHideLessons: Boolean
        get() = sp.getBoolean(KEY_PRIVACY_LESSONS, false)
        set(value) = sp.edit().putBoolean(KEY_PRIVACY_LESSONS, value).apply()

    var privacyHideHomework: Boolean
        get() = sp.getBoolean(KEY_PRIVACY_HOMEWORK, false)
        set(value) = sp.edit().putBoolean(KEY_PRIVACY_HOMEWORK, value).apply()

    var privacyHideMarks: Boolean
        get() = sp.getBoolean(KEY_PRIVACY_MARKS, false)
        set(value) = sp.edit().putBoolean(KEY_PRIVACY_MARKS, value).apply()

    // ---- Иконка и блоки дневника ----

    var appIconId: String
        get() = sp.getString(KEY_APP_ICON, "DEFAULT") ?: "DEFAULT"
        set(value) = sp.edit().putString(KEY_APP_ICON, value).apply()

    var diaryBlocks: String
        get() = sp.getString(KEY_DIARY_BLOCKS, "week,summary,chips,days") ?: "week,summary,chips,days"
        set(value) = sp.edit().putString(KEY_DIARY_BLOCKS, value).apply()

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

    /** Свёрнутость секций профиля: по умолчанию всё свёрнуто. */
    var appearanceExpanded: Boolean
        get() = sp.getBoolean(KEY_APPEARANCE_EXPANDED, false)
        set(value) = sp.edit().putBoolean(KEY_APPEARANCE_EXPANDED, value).apply()

    var extraExpanded: Boolean
        get() = sp.getBoolean(KEY_EXTRA_EXPANDED, false)
        set(value) = sp.edit().putBoolean(KEY_EXTRA_EXPANDED, value).apply()

    /** Показан ли приветственный онбординг с подсказками по жестам. */
    var onboardingShown: Boolean
        get() = sp.getBoolean(KEY_ONBOARDING_SHOWN, false)
        set(value) = sp.edit().putBoolean(KEY_ONBOARDING_SHOWN, value).apply()

    private companion object {
        const val KEY_ONBOARDING_SHOWN = "onboarding_shown"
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
        const val KEY_SHOW_WEEK_AVERAGE = "show_week_average"
        const val KEY_AUTO_UPDATE = "auto_update_check"
        const val KEY_LAST_UPDATE_CHECK = "last_update_check_at"
        const val KEY_SUBJECT_COLORS = "subject_colors"
        const val KEY_AVATAR_PATH = "avatar_path"
        const val KEY_APPEARANCE_EXPANDED = "profile_appearance_expanded"
        const val KEY_EXTRA_EXPANDED = "profile_extra_expanded"
        const val KEY_ACCENT_ID = "accent_id"
        const val KEY_CUSTOM_ACCENT = "custom_accent_argb"
        const val KEY_AMOLED = "amoled_black"
        const val KEY_THEME_REVEAL = "theme_reveal"
        const val KEY_WALLPAPER_PATH = "wallpaper_path"
        const val KEY_WALLPAPER_DARKEN = "wallpaper_darken"
        const val KEY_WALLPAPER_BLUR = "wallpaper_blur"
        const val KEY_CARD_OPACITY = "card_opacity"
        const val KEY_DOCK_OPACITY = "dock_opacity"
        const val KEY_LIQUID_GLASS = "liquid_glass"
        const val KEY_FONT_ID = "font_id"
        const val KEY_FONT_BOLDNESS = "font_boldness"
        const val KEY_CUSTOM_FONT_PATH = "custom_font_path"
        const val KEY_CUSTOM_FONT_NAME = "custom_font_name"
        const val KEY_GRADE_NOTIFICATIONS = "grade_notifications"
        const val KEY_KNOWN_MARKS = "known_marks"
        const val KEY_MARKS_SEEDED = "marks_seeded_children"
        const val KEY_DOCK_STYLE = "dock_style"
        const val KEY_DOCK_ACTION = "dock_action"
        const val KEY_DOCK_TABS = "dock_tabs"
        const val KEY_START_TAB = "start_tab"
        const val KEY_TOP_MENU = "top_menu"
        const val KEY_SNOW_MODE = "snow_mode"
        const val KEY_SNOW_SHAPE = "snow_shape"
        const val KEY_SNOW_COUNT = "snow_count"
        const val KEY_SNOW_SPEED = "snow_speed"
        const val KEY_SNOW_WIND = "snow_wind"
        const val KEY_SNOW_SIZE = "snow_size"
        const val KEY_SNOW_OVER = "snow_over_cards"
        const val KEY_SPRING_PHYSICS = "spring_physics"
        const val KEY_HAPTICS = "haptics_enabled"
        const val KEY_PRIVACY_ENABLED = "privacy_enabled"
        const val KEY_PRIVACY_NAME = "privacy_hide_name"
        const val KEY_PRIVACY_SCHOOL = "privacy_hide_school"
        const val KEY_PRIVACY_LESSONS = "privacy_hide_lessons"
        const val KEY_PRIVACY_HOMEWORK = "privacy_hide_homework"
        const val KEY_PRIVACY_MARKS = "privacy_hide_marks"
        const val KEY_APP_ICON = "app_icon"
        const val KEY_DIARY_BLOCKS = "diary_blocks"
    }
}
