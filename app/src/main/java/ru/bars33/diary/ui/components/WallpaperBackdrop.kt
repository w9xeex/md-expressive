package ru.bars33.diary.ui.components

import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import ru.bars33.diary.ui.AppearanceSettings
import ru.bars33.diary.ui.SnowSetting

/** Включён ли режим Liquid Glass (полупрозрачные «стеклянные» панели с кромкой). */
val LocalBlurredBackdropEnabled = androidx.compose.runtime.compositionLocalOf { false }

private fun loadWallpaperBitmap(path: String, downscale: Int): ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    val maxSide = 2400 / downscale.coerceAtLeast(1)
    while (bounds.outWidth / sample > maxSide || bounds.outHeight / sample > maxSide) sample *= 2
    val opts = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
    }
    BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
}.getOrNull()

/** Фон приложения: сплошной цвет темы, обои из галереи, затемнение и размытие. */
@Composable
fun WallpaperBackdrop(
    appearance: AppearanceSettings,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val path = appearance.wallpaperPath
    val bitmap = remember(path, appearance.wallpaperBlur) {
        if (path.isNullOrBlank()) null
        else {
            // На Android < 31 эффект размытия недоступен — заранее уменьшаем картинку.
            val fallbackScale = if (appearance.wallpaperBlur > 1f && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) 4 else 1
            loadWallpaperBitmap(path, fallbackScale)
        }
    }
    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
        if (bitmap != null) {
            val blurModifier = if (appearance.wallpaperBlur > 0f) {
                Modifier.blur(
                    radius = appearance.wallpaperBlur.dp,
                    edgeTreatment = BlurredEdgeTreatment.Unbounded
                )
            } else Modifier
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurModifier)
            )
            // Затемнение поверх обоев, чтобы текст и карточки оставались читаемыми.
            val dark = appearance.wallpaperDarken.coerceIn(0f, 0.85f)
            val scrim = if (ru.bars33.diary.ui.theme.LocalIsDarkTheme.current) Color.Black else Color(0xFF0B0B12)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrim.copy(alpha = dark))
            )
        }
    }
}

/** Сезонный слой: снег, снежинки или дождь (настройки из оформления). */
@Composable
fun SnowLayer(
    appearance: AppearanceSettings,
    modifier: Modifier = Modifier
) {
    val mode = when (appearance.snowMode) {
        SnowSetting.OFF -> return
        SnowSetting.HEADER -> SnowMode.HEADER
        SnowSetting.BACKGROUND -> SnowMode.BACKGROUND
        SnowSetting.BLIZZARD -> SnowMode.BLIZZARD
        SnowSetting.CUSTOM -> SnowMode.CUSTOM
    }
    SnowfallOverlay(
        mode = mode,
        shape = appearance.snowShape,
        customCount = appearance.snowCount,
        customSpeed = appearance.snowSpeed,
        customWind = appearance.snowWind,
        customSizeScale = appearance.snowSize,
        alphaMultiplier = if (appearance.snowOverCards) 0.9f else 0.75f,
        modifier = modifier.fillMaxSize()
    )
}

/** Тонкая «стеклянная» кромка для Liquid Glass-элементов (док, верхнее меню, плашки). */
fun Modifier.liquidGlassEdge(shape: Shape, enabled: Boolean, light: Boolean = false): Modifier =
    if (!enabled) this else this
        .clip(shape)
        .border(
            BorderStroke(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (light) 0.85f else 0.55f),
                        Color.White.copy(alpha = 0.06f),
                        Color.White.copy(alpha = 0.32f)
                    )
                )
            ),
            shape = shape
        )
