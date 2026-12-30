package ru.bars33.diary.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import ru.bars33.diary.R
import ru.bars33.diary.ui.AppearanceSettings
import java.util.concurrent.ConcurrentHashMap

/** Тёмная ли сейчас тема (для компонентов, которым нужен «сырой» признак). */
val LocalIsDarkTheme = compositionLocalOf { false }

private val LightColors = lightColorScheme(
    primary = Color(0xFF4C5FD7),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDE1FF),
    onPrimaryContainer = Color(0xFF00105C),
    secondary = Color(0xFF5B5D72),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E1F9),
    onSecondaryContainer = Color(0xFF181A2C),
    tertiary = Color(0xFF76546E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD7F3),
    onTertiaryContainer = Color(0xFF2C1229),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFBF8FF),
    onBackground = Color(0xFF1B1B21),
    surface = Color(0xFFFBF8FF),
    onSurface = Color(0xFF1B1B21),
    surfaceVariant = Color(0xFFE3E1EC),
    onSurfaceVariant = Color(0xFF46464F),
    outline = Color(0xFF777680),
    outlineVariant = Color(0xFFC7C5D0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F2FA),
    surfaceContainer = Color(0xFFEFEDF4),
    surfaceContainerHigh = Color(0xFFE9E7EF),
    surfaceContainerHighest = Color(0xFFE4E1E9)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB9C3FF),
    onPrimary = Color(0xFF13277E),
    primaryContainer = Color(0xFF3348C0),
    onPrimaryContainer = Color(0xFFDDE1FF),
    secondary = Color(0xFFC4C5DD),
    onSecondary = Color(0xFF2D2F42),
    secondaryContainer = Color(0xFF434659),
    onSecondaryContainer = Color(0xFFE0E1F9),
    tertiary = Color(0xFFE5BAD7),
    onTertiary = Color(0xFF44273F),
    tertiaryContainer = Color(0xFF5D3D57),
    onTertiaryContainer = Color(0xFFFFD7F3),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF121318),
    onBackground = Color(0xFFE4E1E9),
    surface = Color(0xFF121318),
    onSurface = Color(0xFFE4E1E9),
    surfaceVariant = Color(0xFF46464F),
    onSurfaceVariant = Color(0xFFC7C5D0),
    outline = Color(0xFF90909A),
    outlineVariant = Color(0xFF46464F),
    surfaceContainerLowest = Color(0xFF0D0E13),
    surfaceContainerLow = Color(0xFF1A1B21),
    surfaceContainer = Color(0xFF1E1F25),
    surfaceContainerHigh = Color(0xFF282930),
    surfaceContainerHighest = Color(0xFF33343B)
)

// ---------------------------------------------------------------------------
// Шрифты (локальные TTF с кириллицей, без загрузки из сети)
// ---------------------------------------------------------------------------

private fun fontFamily(
    regular: Int,
    semibold: Int?,
    bold: Int,
    boldness: Int
): FontFamily {
    val hasExtra = boldness >= 2
    val medium = semibold ?: regular
    return FontFamily(
        Font(regular, FontWeight.Normal),
        Font(medium, FontWeight.Medium),
        Font(semibold ?: bold, FontWeight.SemiBold),
        Font(bold, FontWeight.Bold),
        Font(if (hasExtra) bold else (semibold ?: bold), FontWeight.ExtraBold)
    )
}

data class AppFontOption(val id: String, val title: String, val family: FontFamily)

/** Семейство из пользовательского TTF/OTF-файла; null, если файл недоступен или повреждён. */
private fun customFontFamily(path: String?): FontFamily? {
    if (path.isNullOrBlank()) return null
    return runCatching {
        val file = java.io.File(path)
        if (!file.exists() || file.length() <= 0L) return null
        FontFamily(Font(file))
    }.getOrNull()
}

@Composable
fun rememberFontOptions(
    boldness: Int,
    customFontPath: String? = null,
    customFontName: String = ""
): List<AppFontOption> {
    val customFamily = remember(customFontPath) { customFontFamily(customFontPath) }
    val families = listOf(
        AppFontOption(
            "nunito", "Nunito",
            fontFamily(R.font.nunito_regular, R.font.nunito_semibold, R.font.nunito_bold, boldness)
        ),
        AppFontOption(
            "manrope", "Manrope",
            fontFamily(R.font.manrope_regular, R.font.manrope_semibold, R.font.manrope_bold, boldness)
        ),
        AppFontOption(
            "unbounded", "Unbounded",
            fontFamily(R.font.unbounded_regular, R.font.unbounded_semibold, R.font.unbounded_bold, boldness)
        ),
        AppFontOption(
            "comfortaa", "Comfortaa",
            fontFamily(R.font.comfortaa_regular, R.font.comfortaa_semibold, R.font.comfortaa_bold, boldness)
        ),
        AppFontOption(
            "jetbrains", "JetBrains Mono",
            fontFamily(
                R.font.jetbrains_mono_regular,
                R.font.jetbrains_mono_semibold,
                R.font.jetbrains_mono_bold,
                boldness
            )
        ),
        AppFontOption(
            "rubik", "Rubik",
            fontFamily(R.font.rubik_regular, R.font.rubik_semibold, R.font.rubik_bold, boldness)
        ),
        AppFontOption(
            "montserrat", "Montserrat",
            fontFamily(R.font.montserrat_regular, R.font.montserrat_semibold, R.font.montserrat_bold, boldness)
        ),
        AppFontOption(
            "inter", "Inter",
            fontFamily(R.font.inter_regular, R.font.inter_semibold, R.font.inter_bold, boldness)
        ),
        AppFontOption(
            "golos", "Golos Text",
            fontFamily(R.font.golos_text_regular, R.font.golos_text_semibold, R.font.golos_text_bold, boldness)
        ),
        AppFontOption(
            "onest", "Onest",
            fontFamily(R.font.onest_regular, R.font.onest_semibold, R.font.onest_bold, boldness)
        ),
        AppFontOption(
            "pt_sans", "PT Sans",
            fontFamily(R.font.pt_sans_regular, null, R.font.pt_sans_bold, boldness)
        ),
        AppFontOption(
            "raleway", "Raleway",
            fontFamily(R.font.raleway_regular, R.font.raleway_semibold, R.font.raleway_bold, boldness)
        )
    )
    val result = ArrayList<AppFontOption>(families.size + 2)
    result += AppFontOption("system", "Системный", FontFamily.Default)
    result += families
    if (customFamily != null) {
        result += AppFontOption("custom", customFontName.ifBlank { "Свой шрифт" }, customFamily)
    }
    return result
}

private fun shifted(weight: FontWeight, boldness: Int): FontWeight = when (boldness) {
    0 -> weight
    1 -> when (weight) {
        FontWeight.Normal -> FontWeight.Medium
        FontWeight.Medium, FontWeight.SemiBold -> FontWeight.SemiBold
        else -> FontWeight.Bold
    }
    else -> when (weight) {
        FontWeight.Normal -> FontWeight.SemiBold
        FontWeight.Medium -> FontWeight.SemiBold
        FontWeight.SemiBold -> FontWeight.Bold
        FontWeight.Bold -> FontWeight.ExtraBold
        else -> FontWeight.Black
    }
}

private fun baseTypography(): Typography {
    val b = Typography()
    return Typography(
        displayLarge = b.displayLarge.copy(fontWeight = FontWeight.Bold),
        displayMedium = b.displayMedium.copy(fontWeight = FontWeight.Bold),
        displaySmall = b.displaySmall.copy(fontWeight = FontWeight.Bold, fontSize = 38.sp, lineHeight = 44.sp, letterSpacing = (-0.5).sp),
        headlineLarge = b.headlineLarge.copy(fontWeight = FontWeight.Bold),
        headlineMedium = b.headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = b.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = b.titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 27.sp),
        titleMedium = b.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
        titleSmall = b.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = b.bodyLarge.copy(fontSize = 16.sp, lineHeight = 23.sp),
        bodyMedium = b.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = b.bodySmall,
        labelLarge = b.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        labelMedium = b.labelMedium,
        labelSmall = b.labelSmall
    )
}

private fun TextStyle.applyFont(family: FontFamily, boldness: Int): TextStyle =
    copy(fontFamily = family, fontWeight = shifted(fontWeight ?: FontWeight.Normal, boldness))

private fun appTypography(family: FontFamily, boldness: Int): Typography {
    val b = baseTypography()
    return Typography(
        displayLarge = b.displayLarge.applyFont(family, boldness),
        displayMedium = b.displayMedium.applyFont(family, boldness),
        displaySmall = b.displaySmall.applyFont(family, boldness),
        headlineLarge = b.headlineLarge.applyFont(family, boldness),
        headlineMedium = b.headlineMedium.applyFont(family, boldness),
        headlineSmall = b.headlineSmall.applyFont(family, boldness),
        titleLarge = b.titleLarge.applyFont(family, boldness),
        titleMedium = b.titleMedium.applyFont(family, boldness),
        titleSmall = b.titleSmall.applyFont(family, boldness),
        bodyLarge = b.bodyLarge.applyFont(family, boldness),
        bodyMedium = b.bodyMedium.applyFont(family, boldness),
        bodySmall = b.bodySmall.applyFont(family, boldness),
        labelLarge = b.labelLarge.applyFont(family, boldness),
        labelMedium = b.labelMedium.applyFont(family, boldness),
        labelSmall = b.labelSmall.applyFont(family, boldness)
    )
}

private fun appShapes(radiusDp: Float): Shapes {
    val r = radiusDp.coerceIn(8f, 32f)
    return Shapes(
        extraSmall = RoundedCornerShape((r * 0.40f).dp),
        small = RoundedCornerShape((r * 0.60f).dp),
        medium = RoundedCornerShape((r * 0.80f).dp),
        large = RoundedCornerShape(r.dp),
        extraLarge = RoundedCornerShape((r * 1.35f).dp)
    )
}

// ---------------------------------------------------------------------------
// Цветовая схема
// ---------------------------------------------------------------------------

private const val DEFAULT_SEED = 0xFF4C5FD7.toInt()
private val wallpaperSeedCache = ConcurrentHashMap<String, Int>()

private fun wallpaperSeed(path: String?): Color? {
    if (path.isNullOrBlank()) return null
    val cached = wallpaperSeedCache[path]
    if (cached != null) return Color(cached)
    val extracted = extractWallpaperSeedColor(path) ?: return null
    wallpaperSeedCache[path] = extracted.toArgb()
    return extracted
}

/**
 * Итоговая схема: динамический Monet (только для акцента MONET), HCT-палитра из
 * выбранного акцента/обоев/своего цвета, AMOLED-фон и полупрозрачные карточки.
 */
fun barsColorScheme(
    context: Context,
    darkTheme: Boolean,
    dynamicColor: Boolean,
    appearance: AppearanceSettings = AppearanceSettings()
): ColorScheme {
    val monetEnabled = appearance.accentId == ACCENT_MONET_ID && dynamicColor &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    var scheme: ColorScheme = when {
        monetEnabled -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        appearance.accentId == ACCENT_WALLPAPER_ID -> {
            val seed = wallpaperSeed(appearance.wallpaperPath)
            if (seed != null) generateM3ColorScheme(seed, darkTheme)
            else if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                generateM3ColorScheme(Color(DEFAULT_SEED), darkTheme)
            }
        }
        appearance.accentId == ACCENT_CUSTOM_ID -> {
            generateM3ColorScheme(Color(appearance.customAccentArgb), darkTheme)
        }
        appearance.accentId != ACCENT_MONET_ID -> {
            val preset = PRESET_ACCENTS.firstOrNull { it.id == appearance.accentId }
            generateM3ColorScheme(preset?.seedColor ?: Color(DEFAULT_SEED), darkTheme)
        }
        else -> {
            // MONET выключен или Android < 12 — фирменная палитра «МД Expressive».
            generateM3ColorScheme(Color(DEFAULT_SEED), darkTheme)
        }
    }

    if (darkTheme && appearance.amoledBlack) {
        scheme = scheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0B0B0D),
            surfaceContainer = Color(0xFF101013),
            surfaceContainerHigh = Color(0xFF17171B),
            surfaceContainerHighest = Color(0xFF1F1F24),
            surfaceDim = Color.Black,
            surfaceBright = Color(0xFF25252B)
        )
    }

    if (appearance.hasWallpaper) {
        // Стеклянные карточки: при Liquid Glass берём не более 60% непрозрачности.
        val alpha = if (appearance.liquidGlass) {
            appearance.cardOpacity.coerceAtMost(0.60f)
        } else {
            appearance.cardOpacity
        }.coerceIn(0.35f, 1f)
        if (alpha < 0.999f) {
            scheme = scheme.copy(
                surfaceContainerLowest = scheme.surfaceContainerLowest.copy(alpha = (alpha + 0.08f).coerceAtMost(1f)),
                surfaceContainerLow = scheme.surfaceContainerLow.copy(alpha = alpha),
                surfaceContainer = scheme.surfaceContainer.copy(alpha = alpha),
                surfaceContainerHigh = scheme.surfaceContainerHigh.copy(alpha = alpha),
                surfaceContainerHighest = scheme.surfaceContainerHighest.copy(alpha = alpha)
            )
        }
    }
    return scheme
}

@Composable
fun Bars33Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    appearance: AppearanceSettings = AppearanceSettings(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = barsColorScheme(context, darkTheme, dynamicColor, appearance)
    val fonts = rememberFontOptions(
        boldness = appearance.fontBoldness,
        customFontPath = appearance.customFontPath,
        customFontName = appearance.customFontName
    )
    val family = fonts.firstOrNull { it.id == appearance.fontId }?.family ?: FontFamily.Default
    val typography = appTypography(family, appearance.fontBoldness)
    val shapes = appShapes(appearance.cornerRadiusDp)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
