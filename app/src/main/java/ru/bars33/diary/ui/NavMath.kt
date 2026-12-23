package ru.bars33.diary.ui

import kotlin.math.roundToInt

/**
 * Индекс ближайшей вкладки по центру индикатора.
 * Центр вкладки i — это (i + 0.5) * itemWidthPx.
 */
internal fun nearestTabIndex(centerPx: Float, itemWidthPx: Float, count: Int): Int {
    if (count <= 0 || itemWidthPx <= 0f) return 0
    return ((centerPx / itemWidthPx) - 0.5f).roundToInt().coerceIn(0, count - 1)
}
