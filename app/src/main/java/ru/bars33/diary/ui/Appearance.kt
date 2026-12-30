package ru.bars33.diary.ui

import androidx.compose.runtime.staticCompositionLocalOf
import ru.bars33.diary.ui.components.SnowShape

/** Скорость анимаций переключения вкладок и раскрытия элементов. */
enum class AnimationSpeed(
    val storageKey: String,
    val label: String,
    val durationMs: Int,
    val factor: Float
) {
    SLOW("slow", "Медленно", 450, 1.45f),
    NORMAL("normal", "Обычно", 280, 1f),
    FAST("fast", "Быстро", 150, 0.6f),
    NONE("none", "Выкл", 0, 0f);

    companion object {
        fun from(value: String): AnimationSpeed =
            entries.firstOrNull { it.storageKey == value } ?: NORMAL
    }
}

/** Стиль нижней панели: сегменты (как раньше) или капсула с отдельной кнопкой действия. */
enum class DockStyle(val storageKey: String, val label: String) {
    SEGMENTS("segments", "Сегменты"),
    CAPSULE("capsule", "Капсула");

    companion object {
        fun from(value: String): DockStyle = entries.firstOrNull { it.storageKey == value } ?: SEGMENTS
    }
}

/** Действие боковой кнопки капсульного дока. */
enum class DockAction(val storageKey: String, val label: String) {
    SETTINGS("settings", "Настройки"),
    REFRESH("refresh", "Обновить"),
    MENU("menu", "Меню"),
    NONE("none", "Без кнопки");

    companion object {
        fun from(value: String): DockAction = entries.firstOrNull { it.storageKey == value } ?: SETTINGS
    }
}

/** Сезонный эффект на фоне приложения. */
enum class SnowSetting(val storageKey: String, val label: String) {
    OFF("OFF", "Выкл"),
    HEADER("HEADER", "В шапке"),
    BACKGROUND("BACKGROUND", "На фоне"),
    BLIZZARD("BLIZZARD", "Метель"),
    CUSTOM("CUSTOM", "Свой");

    companion object {
        fun from(value: String): SnowSetting = entries.firstOrNull { it.storageKey == value } ?: OFF
    }
}

/** Быстрые пресеты режима приватности. */
enum class PrivacyPreset(val label: String, val description: String) {
    OFF("Выкл", "Всё видно как обычно"),
    STUDY("Для учёбы", "Скрыты имя и школа, оценки видны"),
    HIDE_MARKS("Без оценок", "Скрыты имя, школа и оценки"),
    HIDE_ALL("Полная", "Скрыты имя, школа, уроки, Д/З и оценки");

    companion object {
        fun from(value: String): PrivacyPreset = entries.firstOrNull { it.name == value } ?: OFF
    }
}

/** Блоки главного экрана «Дневник», порядок которых можно менять. */
enum class DiaryBlock(val storageKey: String, val label: String, val description: String) {
    WEEK("week", "Выбор недели", "Стрелки и диапазон дат"),
    OVERVIEW("overview", "Ключевые карточки", "Средний балл, оценки, Д/З и уроки на одном экране"),
    SUMMARY("summary", "Средний балл", "Карточка со средним баллом за неделю"),
    CHIPS("chips", "Дни недели", "Полоса выбора дня"),
    RECENT("recent", "Последние оценки", "Лента свежих оценок за выбранную неделю"),
    DAYS("days", "Уроки и оценки", "Карточки уроков выбранного дня");

    companion object {
        val defaultOrder = listOf(WEEK, OVERVIEW, SUMMARY, CHIPS, RECENT, DAYS)
        fun fromList(raw: String): List<DiaryBlock> {
            if (raw.isBlank() || raw == "week,summary,chips,days") return defaultOrder
            val parsed = raw.split(',').mapNotNull { key -> entries.firstOrNull { it.storageKey == key } }.distinct()
            val missing = defaultOrder.filterNot { it in parsed }
            return (parsed + missing).ifEmpty { defaultOrder }
        }
        fun encode(list: List<DiaryBlock>): String = list.joinToString(",") { it.storageKey }
    }
}

/**
 * Пользовательские настройки оформления (хранятся на устройстве).
 * Доступны во всех экранах через [LocalAppearance].
 */
data class AppearanceSettings(
    // ---- Базовые ----
    val hideWeekends: Boolean = false,
    val fontScale: Float = 1f,
    val compactCards: Boolean = false,
    val cornerRadiusDp: Float = 20f,
    val showLessonTopics: Boolean = true,
    val animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    val hideImportantTalk: Boolean = false,
    val floatingNavBar: Boolean = true,
    val showWeekAverage: Boolean = true,

    // ---- Цвет и тема ----
    val accentId: String = "MONET",
    val customAccentArgb: Int = 0xFF4C5FD7.toInt(),
    val amoledBlack: Boolean = false,
    val themeReveal: Boolean = true,

    // ---- Обои, стекло, прозрачность ----
    val wallpaperPath: String? = null,
    val wallpaperDarken: Float = 0.35f,
    val wallpaperBlur: Float = 0f,
    val cardOpacity: Float = 1f,
    val dockOpacity: Float = 1f,
    val liquidGlass: Boolean = false,

    // ---- Типографика ----
    val fontId: String = "system",
    val fontBoldness: Int = 0,
    val customFontPath: String? = null,
    val customFontName: String = "",

    // ---- Навигация ----
    val dockStyle: DockStyle = DockStyle.SEGMENTS,
    val dockAction: DockAction = DockAction.SETTINGS,
    val dockTabs: List<MainTab> = MainTab.entries,
    val startTab: MainTab = MainTab.DIARY,
    val showTopMenu: Boolean = true,

    // ---- Атмосфера ----
    val snowMode: SnowSetting = SnowSetting.OFF,
    val snowShape: SnowShape = SnowShape.CIRCLE,
    val snowCount: Int = 60,
    val snowSpeed: Float = 65f,
    val snowWind: Float = 25f,
    val snowSize: Float = 1f,
    val snowOverCards: Boolean = false,

    // ---- Анимации и тактильность ----
    val springPhysics: Boolean = true,
    val haptics: Boolean = true,

    // ---- Приватность ----
    val privacyEnabled: Boolean = false,
    val privacyHideName: Boolean = true,
    val privacyHideSchool: Boolean = true,
    val privacyHideLessons: Boolean = false,
    val privacyHideHomework: Boolean = false,
    val privacyHideMarks: Boolean = false,

    // ---- Иконка и главный экран ----
    val appIconId: String = "DEFAULT",
    val diaryBlocks: List<DiaryBlock> = DiaryBlock.defaultOrder
) {
    val hasWallpaper: Boolean get() = !wallpaperPath.isNullOrBlank()
    val hideName: Boolean get() = privacyEnabled && privacyHideName
    val hideSchool: Boolean get() = privacyEnabled && privacyHideSchool
    val hideLessons: Boolean get() = privacyEnabled && privacyHideLessons
    val hideHomework: Boolean get() = privacyEnabled && privacyHideHomework
    val hideMarks: Boolean get() = privacyEnabled && privacyHideMarks
    val translucentCards: Boolean get() = hasWallpaper && (cardOpacity < 0.999f || liquidGlass)
}

/** Пользовательские цвета предметов (предмет → ARGB-цвет). Пусто — цвета по умолчанию. */
val LocalSubjectColors = staticCompositionLocalOf { emptyMap<String, Int>() }

val LocalAppearance = staticCompositionLocalOf { AppearanceSettings() }
