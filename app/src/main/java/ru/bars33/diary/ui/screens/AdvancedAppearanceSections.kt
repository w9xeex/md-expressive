package ru.bars33.diary.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.bars33.diary.data.colorToHex
import ru.bars33.diary.data.parseHexColor
import ru.bars33.diary.ui.AnimationSpeed
import ru.bars33.diary.ui.AppViewModel
import ru.bars33.diary.ui.DockAction
import ru.bars33.diary.ui.DockStyle
import ru.bars33.diary.ui.MainTab
import ru.bars33.diary.ui.PrivacyPreset
import ru.bars33.diary.ui.SnowSetting
import ru.bars33.diary.ui.UiState
import ru.bars33.diary.ui.components.ExpressiveSwitch
import ru.bars33.diary.ui.components.LocalThemeReveal
import ru.bars33.diary.ui.components.M3ExpressiveSlider
import ru.bars33.diary.ui.components.SnowShape
import ru.bars33.diary.ui.theme.ACCENT_CUSTOM_ID
import ru.bars33.diary.ui.theme.ACCENT_MONET_ID
import ru.bars33.diary.ui.theme.ACCENT_WALLPAPER_ID
import ru.bars33.diary.ui.theme.PRESET_ACCENTS
import ru.bars33.diary.ui.theme.rememberFontOptions
import ru.bars33.diary.util.AppIconOption
import kotlin.math.roundToInt

/** Дополнительные разделы оформления: цвет, обои, шрифт, док, снег, приватность, иконка, блоки. */
@Composable
fun AdvancedAppearanceSections(state: UiState, viewModel: AppViewModel) {
    var colorExpanded by rememberSaveable { mutableStateOf(false) }
    var wallpaperExpanded by rememberSaveable { mutableStateOf(false) }
    var fontExpanded by rememberSaveable { mutableStateOf(false) }
    var dockExpanded by rememberSaveable { mutableStateOf(false) }
    var snowExpanded by rememberSaveable { mutableStateOf(false) }
    var privacyExpanded by rememberSaveable { mutableStateOf(false) }
    var animationExpanded by rememberSaveable { mutableStateOf(false) }
    var iconExpanded by rememberSaveable { mutableStateOf(false) }
    var blocksExpanded by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SettingsExpandableSection(
            title = "Цвет и акценты",
            subtitle = "16 палитр, Monet, цвет из обоев или свой HEX",
            icon = Icons.Rounded.Palette,
            expanded = colorExpanded,
            onToggle = { colorExpanded = !colorExpanded }
        ) {
            ColorAccentSection(state, viewModel)
        }
        SettingsExpandableSection(
            title = "Обои, стекло и прозрачность",
            subtitle = "Фон из галереи, затемнение, размытие, Liquid Glass",
            icon = Icons.Rounded.Wallpaper,
            expanded = wallpaperExpanded,
            onToggle = { wallpaperExpanded = !wallpaperExpanded }
        ) {
            WallpaperSection(state, viewModel)
        }
        SettingsExpandableSection(
            title = "Шрифты",
            subtitle = "5 локальных семейств с кириллицей и жирность",
            icon = Icons.Rounded.TextFields,
            expanded = fontExpanded,
            onToggle = { fontExpanded = !fontExpanded }
        ) {
            FontSection(state, viewModel)
        }
        SettingsExpandableSection(
            title = "Нижняя панель и навигация",
            subtitle = "Стиль дока, кнопка действия, вкладки и стартовый экран",
            icon = Icons.Rounded.ViewAgenda,
            expanded = dockExpanded,
            onToggle = { dockExpanded = !dockExpanded }
        ) {
            NavigationSection(state, viewModel)
        }
        SettingsExpandableSection(
            title = "Снег и атмосфера",
            subtitle = "Снежинки, метель или дождь поверх приложения",
            icon = Icons.Rounded.AcUnit,
            expanded = snowExpanded,
            onToggle = { snowExpanded = !snowExpanded }
        ) {
            SnowSection(state, viewModel)
        }
        SettingsExpandableSection(
            title = "Приватность",
            subtitle = "Скрывайте имя, школу, уроки, Д/З и оценки",
            icon = Icons.Rounded.Lock,
            expanded = privacyExpanded,
            onToggle = { privacyExpanded = !privacyExpanded }
        ) {
            PrivacySection(state, viewModel)
        }
        SettingsExpandableSection(
            title = "Анимации и тактильность",
            subtitle = "Пружины, виброотклик и скорость переходов",
            icon = Icons.Rounded.Animation,
            expanded = animationExpanded,
            onToggle = { animationExpanded = !animationExpanded }
        ) {
            AnimationSection(state, viewModel)
        }
        SettingsExpandableSection(
            title = "Иконка приложения",
            subtitle = "Три варианта иконки без переустановки",
            icon = Icons.Rounded.Apps,
            expanded = iconExpanded,
            onToggle = { iconExpanded = !iconExpanded }
        ) {
            AppIconSection(state, viewModel)
        }
        SettingsExpandableSection(
            title = "Блоки главного экрана",
            subtitle = "Порядок карточек в дневнике",
            icon = Icons.Rounded.DashboardCustomize,
            expanded = blocksExpanded,
            onToggle = { blocksExpanded = !blocksExpanded }
        ) {
            DiaryBlocksSection(state, viewModel)
        }
    }
}

@Composable
private fun SettingsExpandableSection(
    title: String,
    subtitle: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val angle by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "settingsSectionChevron"
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onToggle)
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(14.dp),
                color = colors.secondaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.onSecondaryContainer,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Свернуть" else "Развернуть",
                tint = colors.onSurfaceVariant,
                modifier = Modifier.graphicsLayer { rotationZ = angle }
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 380f)) + fadeIn(),
            exit = shrinkVertically(spring(dampingRatio = 0.9f, stiffness = 420f)) + fadeOut()
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(spring(dampingRatio = 0.85f, stiffness = 420f)),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow, contentColor = colors.onSurface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    content()
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Цвет и акценты
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColorAccentSection(state: UiState, viewModel: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    val appearance = state.appearance
    val reveal = LocalThemeReveal.current
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    var showCustomDialog by remember { mutableStateOf(false) }

    // Смена темы/акцента с круговым раскрытием, если оно включено в настройках.
    val applyWithReveal: (() -> Unit) -> Unit = { change ->
        if (appearance.themeReveal && reveal != null) reveal.reveal { change() } else change()
    }

    Text(
        text = "Тёмная тема",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(Modifier.height(8.dp))
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        ru.bars33.diary.ui.ThemeMode.entries.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = state.themeMode == mode,
                onClick = {
                    if (state.themeMode != mode) applyWithReveal { viewModel.setThemeMode(mode) }
                },
                shape = SegmentedButtonDefaults.itemShape(index, ru.bars33.diary.ui.ThemeMode.entries.size),
                icon = {}
            ) {
                Text(text = mode.label, maxLines = 1)
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    SettingSwitchRow(
        title = "AMOLED-чёрный",
        subtitle = "Абсолютно чёрный фон в тёмной теме",
        checked = appearance.amoledBlack,
        onCheckedChange = viewModel::setAmoledBlack
    )
    SettingSwitchRow(
        title = "Круговое раскрытие темы",
        subtitle = "Новая палитра расходится кругом от нажатия",
        checked = appearance.themeReveal,
        onCheckedChange = viewModel::setThemeReveal
    )

    HorizontalDivider(
        modifier = Modifier.padding(vertical = 6.dp),
        color = colors.outlineVariant.copy(alpha = 0.5f)
    )
    Text(
        text = "Акцентная палитра",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold
    )
    Text(
        text = "Схема из 16 пресетов, Monet, цвета обоев или своего HEX-цвета",
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant
    )
    Spacer(Modifier.height(10.dp))

    // Monet, из обоев и свой цвет.
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SpecialAccentTile(
            label = if (supportsDynamic) "Monet" else "Monet (12+)",
            color = colors.primary,
            selected = appearance.accentId == ACCENT_MONET_ID,
            enabled = true,
            onClick = {
                applyWithReveal {
                    if (supportsDynamic) viewModel.setDynamicColor(true) else viewModel.setAccent(ACCENT_MONET_ID)
                }
            },
            modifier = Modifier.weight(1f)
        )
        SpecialAccentTile(
            label = "Из обоев",
            color = if (appearance.hasWallpaper) colors.tertiary else colors.outlineVariant,
            selected = appearance.accentId == ACCENT_WALLPAPER_ID,
            enabled = appearance.hasWallpaper,
            onClick = { applyWithReveal { viewModel.setAccent(ACCENT_WALLPAPER_ID) } },
            modifier = Modifier.weight(1f)
        )
        SpecialAccentTile(
            label = "Свой HEX",
            color = Color(appearance.customAccentArgb),
            selected = appearance.accentId == ACCENT_CUSTOM_ID,
            enabled = true,
            onClick = { showCustomDialog = true },
            modifier = Modifier.weight(1f)
        )
    }

    Spacer(Modifier.height(12.dp))
    PRESET_ACCENTS.chunked(4).forEach { rowPresets ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rowPresets.forEach { preset ->
                val selected = appearance.accentId == preset.id
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            applyWithReveal {
                                viewModel.setAccent(preset.id)
                                viewModel.setDynamicColor(false)
                            }
                        }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(preset.seedColor)
                            .then(
                                if (selected) Modifier.border(3.dp, colors.onSurface, CircleShape) else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    if (showCustomDialog) {
        CustomAccentDialog(
            initialArgb = appearance.customAccentArgb,
            onDismiss = { showCustomDialog = false },
            onApply = { argb ->
                showCustomDialog = false
                applyWithReveal { viewModel.setCustomAccent(argb) }
            }
        )
    }
}

@Composable
private fun SpecialAccentTile(
    label: String,
    color: Color,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) colors.secondaryContainer else colors.surfaceContainerHigh,
        border = if (selected) BorderStroke(2.dp, colors.primary) else null
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (enabled) color else color.copy(alpha = 0.45f))
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                color = if (enabled) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
private fun CustomAccentDialog(
    initialArgb: Int,
    onDismiss: () -> Unit,
    onApply: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var hex by remember { mutableStateOf(colorToHex(initialArgb)) }
    val parsed = parseHexColor(hex)
    val quickColors = listOf(
        0xFF4F5BD5.toInt(), 0xFF00897B.toInt(), 0xFF2E7D32.toInt(), 0xFFC27803.toInt(),
        0xFFD84315.toInt(), 0xFFC2185B.toInt(), 0xFF7B1FA2.toInt(), 0xFF455A64.toInt()
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Свой цвет акцента") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = hex,
                    onValueChange = { value ->
                        hex = value.take(9)
                    },
                    label = { Text("HEX, например #4C5FD7") },
                    singleLine = true,
                    isError = parsed == null,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    quickColors.chunked(4).forEach { columnColors ->
                        // Быстрые цвета в два ряда.
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            columnColors.forEach { colorInt ->
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(colorInt))
                                        .clickable { hex = colorToHex(colorInt) }
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Палитра Material 3 построится автоматически из этого цвета.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { parsed?.let(onApply) },
                enabled = parsed != null,
                colors = ButtonDefaults.buttonColors()
            ) {
                Text("Применить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
        containerColor = colors.surfaceContainerHigh,
        shape = MaterialTheme.shapes.extraLarge
    )
}

// ---------------------------------------------------------------------------
// Обои и стекло
// ---------------------------------------------------------------------------

@Composable
private fun WallpaperSection(state: UiState, viewModel: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    val appearance = state.appearance
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.setWallpaperFromUri(uri)
    }
    val preview = remember(appearance.wallpaperPath) {
        appearance.wallpaperPath?.let { path ->
            runCatching {
                val options = android.graphics.BitmapFactory.Options().apply { inSampleSize = 4 }
                android.graphics.BitmapFactory.decodeFile(path, options)
            }.getOrNull()
        }
    }

    if (preview != null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(20.dp))
        ) {
            Image(
                bitmap = preview.asImageBitmap(),
                contentDescription = "Текущие обои",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text("Заменить") }
                Button(onClick = viewModel::removeWallpaper) { Text("Убрать") }
            }
        }
        Spacer(Modifier.height(10.dp))
    } else {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp),
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceContainerHigh,
            contentColor = colors.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Выбрать обои из галереи",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary
                )
            }
        }
        Spacer(Modifier.height(10.dp))
    }

    SettingSliderRow(
        title = "Затемнение обоев",
        valueLabel = "${(appearance.wallpaperDarken * 100).roundToInt()}%",
        value = appearance.wallpaperDarken,
        valueRange = 0f..0.7f,
        onValueChange = viewModel::setWallpaperDarken
    )
    SettingSliderRow(
        title = "Размытие обоев",
        valueLabel = "${appearance.wallpaperBlur.roundToInt()} dp",
        value = appearance.wallpaperBlur,
        valueRange = 0f..24f,
        onValueChange = viewModel::setWallpaperBlur
    )
    SettingSliderRow(
        title = "Прозрачность карточек",
        valueLabel = "${(appearance.cardOpacity * 100).roundToInt()}%",
        value = appearance.cardOpacity,
        valueRange = 0.35f..1f,
        onValueChange = viewModel::setCardOpacity
    )
    SettingSliderRow(
        title = "Прозрачность нижней панели",
        valueLabel = "${(appearance.dockOpacity * 100).roundToInt()}%",
        value = appearance.dockOpacity,
        valueRange = 0.35f..1f,
        onValueChange = viewModel::setDockOpacity
    )

    SettingSwitchRow(
        title = "Liquid Glass",
        subtitle = if (appearance.hasWallpaper) {
            "Стеклянные панели с тонкой светящейся кромкой (блёр — Android 12+)"
        } else {
            "Сначала выберите обои — стекло работает поверх них"
        },
        checked = appearance.liquidGlass && appearance.hasWallpaper,
        enabled = appearance.hasWallpaper,
        onCheckedChange = viewModel::setLiquidGlass
    )
    if (appearance.liquidGlass && appearance.hasWallpaper) {
        Text(
            text = "Совет: уменьшите прозрачность карточек и панели до 65–75%, чтобы стекло выглядело выразительнее.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
    }
}

// ---------------------------------------------------------------------------
// Шрифты
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FontSection(state: UiState, viewModel: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    val appearance = state.appearance
    val fonts = rememberFontOptions(
        boldness = appearance.fontBoldness,
        customFontPath = appearance.customFontPath,
        customFontName = appearance.customFontName
    )
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.setCustomFontFromUri(uri)
    }

    Text(
        text = "Семейство шрифта",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold
    )
    Text(
        text = "Встроенные шрифты работают без интернета; можно подключить свой файл TTF или OTF",
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant
    )
    Spacer(Modifier.height(8.dp))
    fonts.chunked(2).forEach { rowFonts ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rowFonts.forEach { option ->
                val selected = appearance.fontId == option.id
                Surface(
                    onClick = { viewModel.setFontId(option.id) },
                    modifier = Modifier
                        .weight(1f)
                        .animateContentSize(),
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
                    contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
                    border = if (selected) BorderStroke(2.dp, colors.primary) else null
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Aa",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = option.family),
                            fontWeight = FontWeight.Bold,
                            color = if (selected) colors.onPrimaryContainer else colors.onSurface
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = option.title,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = option.family),
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
            if (rowFonts.size == 1) Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
    }

    OutlinedButton(
        onClick = { fontPicker.launch(arrayOf("*/*")) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.TextFields,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            if (appearance.customFontPath != null) "Заменить свой шрифт (TTF/OTF)"
            else "Выбрать свой шрифт (TTF/OTF)"
        )
    }
    if (appearance.customFontPath != null) {
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Свой шрифт",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = appearance.customFontName.ifBlank { "custom_font.ttf" },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1
                )
            }
            TextButton(onClick = viewModel::removeCustomFont) {
                Text("Удалить")
            }
        }
        if (appearance.fontId != "custom") {
            Text(
                text = "Чтобы применить свой шрифт, выберите его в списке выше.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
        }
    }

    Spacer(Modifier.height(4.dp))
    Text(
        text = "Насыщенность шрифта",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(Modifier.height(8.dp))
    val weights = listOf("Обычная", "Плотнее", "Жирная")
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        weights.forEachIndexed { index, label ->
            SegmentedButton(
                selected = appearance.fontBoldness == index,
                onClick = { viewModel.setFontBoldness(index) },
                shape = SegmentedButtonDefaults.itemShape(index, weights.size),
                icon = {}
            ) {
                Text(text = label, maxLines = 1)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Нижняя панель и навигация
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NavigationSection(state: UiState, viewModel: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    val appearance = state.appearance

    SettingSwitchRow(
        title = "Плавающая панель навигации",
        subtitle = "Современный док вместо стандартной нижней панели",
        checked = appearance.floatingNavBar,
        onCheckedChange = viewModel::setFloatingNavBar
    )

    Text(
        text = "Стиль дока",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(Modifier.height(8.dp))
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        DockStyle.entries.forEachIndexed { index, style ->
            SegmentedButton(
                selected = appearance.dockStyle == style,
                onClick = { viewModel.setDockStyle(style) },
                shape = SegmentedButtonDefaults.itemShape(index, DockStyle.entries.size),
                icon = {}
            ) {
                Text(text = style.label, maxLines = 1)
            }
        }
    }
    Text(
        text = if (appearance.dockStyle == DockStyle.SEGMENTS) {
            "Перетаскиваемый индикатор-капсула внутри общей панели"
        } else {
            "Компактная капсула вкладок и отдельная круглая кнопка действия"
        },
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp)
    )

    if (appearance.dockStyle == DockStyle.CAPSULE) {
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Кнопка действия",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(8.dp))
        OptionGrid(
            options = DockAction.entries.map { it.label to it.storageKey },
            selectedKey = appearance.dockAction.storageKey,
            onSelect = { key -> DockAction.from(key).let(viewModel::setDockAction) }
        )
    }

    HorizontalDivider(
        modifier = Modifier.padding(vertical = 10.dp),
        color = colors.outlineVariant.copy(alpha = 0.5f)
    )
    Text(
        text = "Вкладки на панели",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold
    )
    Text(
        text = "Минимум две вкладки. Остальные доступны из верхнего меню.",
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant
    )
    MainTab.entries.forEach { tab ->
        val checked = tab in appearance.dockTabs
        val canToggle = !(checked && appearance.dockTabs.size <= 2)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tab.label,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
                color = if (canToggle) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.6f)
            )
            ExpressiveSwitch(
                checked = checked,
                onCheckedChange = { if (canToggle) viewModel.toggleDockTab(tab) },
                enabled = canToggle
            )
        }
    }

    Spacer(Modifier.height(8.dp))
    Text(
        text = "Стартовая вкладка",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(Modifier.height(8.dp))
    OptionGrid(
        options = MainTab.entries.map { it.label to it.name },
        selectedKey = appearance.startTab.name,
        onSelect = { key -> MainTab.entries.firstOrNull { it.name == key }?.let(viewModel::setStartTab) }
    )

    SettingSwitchRow(
        title = "Верхнее вытягиваемое меню",
        subtitle = "Ручка у верхнего края: быстрые вкладки, обновление и приватность",
        checked = appearance.showTopMenu,
        onCheckedChange = viewModel::setShowTopMenu
    )
}

// ---------------------------------------------------------------------------
// Снег
// ---------------------------------------------------------------------------

@Composable
private fun SnowSection(state: UiState, viewModel: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    val appearance = state.appearance

    Text(
        text = "Режим",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(Modifier.height(8.dp))
    OptionGrid(
        options = SnowSetting.entries.map { it.label to it.storageKey },
        selectedKey = appearance.snowMode.storageKey,
        onSelect = { key -> viewModel.setSnowMode(SnowSetting.from(key)) }
    )

    if (appearance.snowMode != SnowSetting.OFF) {
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Форма частиц",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(8.dp))
        val shapes = listOf(
            SnowShape.CIRCLE to "Кружки",
            SnowShape.SNOWFLAKE to "Снежинки",
            SnowShape.RAIN to "Дождь"
        )
        OptionGrid(
            options = shapes.map { it.second to it.first.key },
            selectedKey = appearance.snowShape.key,
            onSelect = { key -> viewModel.setSnowShape(SnowShape.fromKey(key)) }
        )

        if (appearance.snowMode == SnowSetting.CUSTOM || appearance.snowMode == SnowSetting.BLIZZARD) {
            Spacer(Modifier.height(6.dp))
            SettingSliderRow(
                title = "Количество частиц",
                valueLabel = appearance.snowCount.toString(),
                value = appearance.snowCount.toFloat(),
                valueRange = 10f..150f,
                onValueChange = { viewModel.setSnowCount(it.roundToInt()) }
            )
            SettingSliderRow(
                title = "Скорость",
                valueLabel = "${appearance.snowSpeed.roundToInt()}",
                value = appearance.snowSpeed,
                valueRange = 15f..180f,
                onValueChange = viewModel::setSnowSpeed
            )
            SettingSliderRow(
                title = "Ветер",
                valueLabel = "${appearance.snowWind.roundToInt()}",
                value = appearance.snowWind,
                valueRange = -80f..120f,
                onValueChange = viewModel::setSnowWind
            )
            SettingSliderRow(
                title = "Размер",
                valueLabel = String.format(java.util.Locale.US, "%.1f×", appearance.snowSize),
                value = appearance.snowSize,
                valueRange = 0.5f..2f,
                onValueChange = viewModel::setSnowSize
            )
        }
        SettingSwitchRow(
            title = "Поверх карточек",
            subtitle = "Частицы пролетают перед содержимым экрана",
            checked = appearance.snowOverCards,
            onCheckedChange = viewModel::setSnowOverCards
        )
    }
    Text(
        text = if (appearance.snowMode == SnowSetting.OFF) {
            "Выключено. Включите режим, чтобы добавить зимнее настроение."
        } else {
            "Частицы рисуются в отдельном слое и не нагружают список уроков."
        },
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp)
    )
}

// ---------------------------------------------------------------------------
// Приватность
// ---------------------------------------------------------------------------

@Composable
private fun PrivacySection(state: UiState, viewModel: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    val appearance = state.appearance
    val currentPreset = when {
        !appearance.privacyEnabled -> PrivacyPreset.OFF
        appearance.privacyHideLessons && appearance.privacyHideHomework &&
            appearance.privacyHideMarks && appearance.privacyHideName && appearance.privacyHideSchool -> PrivacyPreset.HIDE_ALL
        appearance.privacyHideMarks && !appearance.privacyHideLessons && !appearance.privacyHideHomework &&
            appearance.privacyHideName && appearance.privacyHideSchool -> PrivacyPreset.HIDE_MARKS
        !appearance.privacyHideMarks && !appearance.privacyHideLessons && !appearance.privacyHideHomework &&
            appearance.privacyHideName && appearance.privacyHideSchool -> PrivacyPreset.STUDY
        else -> null
    }

    SettingSwitchRow(
        title = "Режим приватности",
        subtitle = "Быстро скрыть личные данные на экране",
        checked = appearance.privacyEnabled,
        onCheckedChange = viewModel::setPrivacyEnabled
    )

    Spacer(Modifier.height(4.dp))
    val presets = PrivacyPreset.entries
    presets.chunked(2).forEach { rowPresets ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rowPresets.forEach { preset ->
                val selected = currentPreset == preset
                Surface(
                    onClick = { viewModel.applyPrivacyPreset(preset) },
                    modifier = Modifier
                        .weight(1f)
                        .animateContentSize(),
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
                    contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
                    border = if (selected) BorderStroke(2.dp, colors.primary) else null
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = preset.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selected) colors.onPrimaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    HorizontalDivider(
        modifier = Modifier.padding(vertical = 6.dp),
        color = colors.outlineVariant.copy(alpha = 0.5f)
    )
    Text(
        text = "Что именно скрывать",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(Modifier.height(2.dp))
    SettingSwitchRow(
        title = "Имя и класс",
        subtitle = "Заменяются на •••• в шапке и профиле",
        checked = appearance.privacyHideName,
        enabled = appearance.privacyEnabled,
        onCheckedChange = viewModel::setPrivacyHideName
    )
    SettingSwitchRow(
        title = "Школа",
        subtitle = "Название учебного заведения",
        checked = appearance.privacyHideSchool,
        enabled = appearance.privacyEnabled,
        onCheckedChange = viewModel::setPrivacyHideSchool
    )
    SettingSwitchRow(
        title = "Оценки",
        subtitle = "Скрывает баллы, средний балл и счётчики",
        checked = appearance.privacyHideMarks,
        enabled = appearance.privacyEnabled,
        onCheckedChange = viewModel::setPrivacyHideMarks
    )
    SettingSwitchRow(
        title = "Уроки",
        subtitle = "Список уроков в дневнике и расписании",
        checked = appearance.privacyHideLessons,
        enabled = appearance.privacyEnabled,
        onCheckedChange = viewModel::setPrivacyHideLessons
    )
    SettingSwitchRow(
        title = "Домашние задания",
        subtitle = "Содержимое вкладки «Задания» и подсказки в дневнике",
        checked = appearance.privacyHideHomework,
        enabled = appearance.privacyEnabled,
        onCheckedChange = viewModel::setPrivacyHideHomework
    )
    Text(
        text = "Подсказка: двойной тап по имени в шапке дневника или профиля быстро включает и выключает приватность.",
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp)
    )
}

// ---------------------------------------------------------------------------
// Анимации и тактильность
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnimationSection(state: UiState, viewModel: AppViewModel) {
    val appearance = state.appearance
    Text(
        text = "Скорость переходов",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(Modifier.height(8.dp))
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        AnimationSpeed.entries.forEachIndexed { index, speed ->
            SegmentedButton(
                selected = appearance.animationSpeed == speed,
                onClick = { viewModel.setAnimationSpeed(speed) },
                shape = SegmentedButtonDefaults.itemShape(index, AnimationSpeed.entries.size),
                icon = {}
            ) {
                Text(text = speed.label, maxLines = 1)
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    SettingSwitchRow(
        title = "Пружинная физика",
        subtitle = "Мягкие пружинные переходы и «живые» индикаторы",
        checked = appearance.springPhysics,
        onCheckedChange = viewModel::setSpringPhysics
    )
    SettingSwitchRow(
        title = "Виброотклик",
        subtitle = "Короткая вибрация при переключениях и перетаскивании",
        checked = appearance.haptics,
        onCheckedChange = viewModel::setHaptics
    )
}

// ---------------------------------------------------------------------------
// Иконка приложения
// ---------------------------------------------------------------------------

@Composable
private fun AppIconSection(state: UiState, viewModel: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    val current = state.appearance.appIconId
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppIconOption.entries.forEach { option ->
            val selected = current == option.id
            val bg = when (option) {
                AppIconOption.DEFAULT -> Color(0xFF4C5FD7)
                AppIconOption.MONO -> Color(0xFF101013)
                AppIconOption.INK -> Color(0xFF0B1030)
            }
            val fg = when (option) {
                AppIconOption.DEFAULT -> Color.White
                AppIconOption.MONO -> Color.White
                AppIconOption.INK -> Color(0xFFB9C3FF)
            }
            Surface(
                onClick = { viewModel.setAppIcon(option) },
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
                shape = RoundedCornerShape(18.dp),
                color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
                contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
                border = if (selected) BorderStroke(2.dp, colors.primary) else null
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(bg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = option.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) colors.onPrimaryContainer else colors.onSurface
                        )
                        Text(
                            text = option.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selected) colors.onPrimaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Выбрано",
                            tint = colors.primary
                        )
                    }
                }
            }
        }
    }
    Text(
        text = "После смены иконки лаунчер может обновить её с небольшой задержкой.",
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp)
    )
}

// ---------------------------------------------------------------------------
// Блоки главного экрана
// ---------------------------------------------------------------------------

@Composable
private fun DiaryBlocksSection(state: UiState, viewModel: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    val blocks = state.appearance.diaryBlocks
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        blocks.forEachIndexed { index, block ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceContainerHigh,
                contentColor = colors.onSurface
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                        modifier = Modifier.width(22.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = block.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = block.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { viewModel.moveDiaryBlock(index, index - 1) },
                        enabled = index > 0
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Выше")
                    }
                    IconButton(
                        onClick = { viewModel.moveDiaryBlock(index, index + 1) },
                        enabled = index < blocks.lastIndex
                    ) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Ниже")
                    }
                }
            }
        }
        TextButton(
            onClick = viewModel::resetDiaryBlocks,
            modifier = Modifier.align(Alignment.Start)
        ) {
            Text("Сбросить порядок")
        }
        Text(
            text = "Карточка среднего балла появится, только если включён переключатель «Средний балл за неделю».",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
    }
}

// ---------------------------------------------------------------------------
// Общие небольшие элементы
// ---------------------------------------------------------------------------

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (enabled) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.6f)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        ExpressiveSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}

@Composable
private fun SettingSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant
            )
        }
        M3ExpressiveSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            valueLabel = { valueLabel },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun OptionGrid(
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(2).forEach { rowOptions ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowOptions.forEach { (label, key) ->
                    val selected = key == selectedKey
                    Surface(
                        onClick = { onSelect(key) },
                        modifier = Modifier
                            .weight(1f)
                            .animateContentSize(),
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
                        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
                        border = if (selected) BorderStroke(2.dp, colors.primary) else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 1
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                if (rowOptions.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
