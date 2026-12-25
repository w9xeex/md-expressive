package ru.bars33.diary.ui

import androidx.compose.runtime.staticCompositionLocalOf

/** Скорость анимаций переключения вкладок. */
enum class AnimationSpeed(val storageKey: String, val label: String, val durationMs: Int) {
    SLOW("slow", "Медленно", 450),
    NORMAL("normal", "Обычно", 280),
    FAST("fast", "Быстро", 150),
    NONE("none", "Выкл", 0);

    companion object {
        fun from(value: String): AnimationSpeed =
            entries.firstOrNull { it.storageKey == value } ?: NORMAL
    }
}

/**
 * Пользовательские настройки оформления (хранятся на устройстве).
 * Доступны во всех экранах через [LocalAppearance].
 */
data class AppearanceSettings(
    val hideWeekends: Boolean = false,
    val fontScale: Float = 1f,
    val compactCards: Boolean = false,
    val cornerRadiusDp: Float = 20f,
    val showLessonTopics: Boolean = true,
    val animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    val hideImportantTalk: Boolean = false,
    val floatingNavBar: Boolean = true,
    val showWeekAverage: Boolean = true
)

val LocalAppearance = staticCompositionLocalOf { AppearanceSettings() }

/** Пользовательские цвета предметов (предмет → ARGB-цвет). Пусто — используются цвета по умолчанию. */
val LocalSubjectColors = staticCompositionLocalOf { emptyMap<String, Int>() }
