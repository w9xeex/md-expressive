package ru.bars33.diary.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import ru.bars33.diary.data.Child
import ru.bars33.diary.data.GradeNotifier
import ru.bars33.diary.data.UserInfo
import ru.bars33.diary.data.colorToHex
import ru.bars33.diary.data.initialsOf
import ru.bars33.diary.ui.AnimationSpeed
import ru.bars33.diary.ui.AppViewModel
import ru.bars33.diary.ui.LocalAppearance
import ru.bars33.diary.ui.ThemeMode
import ru.bars33.diary.ui.UiState
import ru.bars33.diary.ui.components.ChildSelector
import ru.bars33.diary.ui.components.ErrorBanner
import ru.bars33.diary.ui.components.ExpressiveButton
import ru.bars33.diary.ui.components.ExpressiveFilledTonalButton
import ru.bars33.diary.ui.components.ExpressiveSwitch
import ru.bars33.diary.ui.components.LoadingState
import ru.bars33.diary.ui.components.LocalThemeReveal
import ru.bars33.diary.ui.components.M3CircularWavyLoader
import ru.bars33.diary.ui.components.M3ExpressiveSlider
import ru.bars33.diary.ui.components.SubjectColorPicker
import ru.bars33.diary.ui.components.subjectTone
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    state: UiState,
    viewModel: AppViewModel,
    listState: LazyListState = rememberLazyListState()
) {
    val colors = MaterialTheme.colorScheme
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var showAboutDialog by rememberSaveable { mutableStateOf(false) }
    // Все секции профиля при каждом заходе свёрнуты.
    var appearanceExpanded by rememberSaveable { mutableStateOf(false) }
    var extraExpanded by rememberSaveable { mutableStateOf(false) }
    var colorsExpanded by rememberSaveable { mutableStateOf(false) }
    var accountExpanded by rememberSaveable { mutableStateOf(false) }
    val user = state.user
    val child = user?.children?.getOrNull(state.selectedChild) ?: user?.children?.firstOrNull()
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.setAvatarFromUri(uri)
    }
    val pickAvatar: () -> Unit = {
        avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Профиль",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (state.isDemo) "Демо-режим" else "Аккаунт и настройки",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = colors.surfaceContainer
                )
            )
        }
    ) { padding ->
        if (user == null) {
            LoadingState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                text = "Загружаем профиль…"
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 4.dp,
                    bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "header") {
                    ProfileHeader(
                        user = user,
                        child = child,
                        isDemo = state.isDemo,
                        avatarPath = state.avatarPath,
                        onPickAvatar = pickAvatar,
                        onRemoveAvatar = viewModel::removeAvatar,
                        onTogglePrivacy = {
                            viewModel.setPrivacyEnabled(!state.appearance.privacyEnabled)
                        }
                    )
                }
                if (user.children.size > 1) {
                    item(key = "child") {
                        ChildSelector(
                            children = user.children,
                            selectedIndex = state.selectedChild,
                            onSelect = viewModel::selectChild
                        )
                    }
                }
                if (state.error != null) {
                    item(key = "error") {
                        ErrorBanner(message = state.error, onRetry = viewModel::refresh)
                    }
                }
                item(key = "appearance-header") {
                    CollapsibleSectionHeader(
                        title = "Оформление",
                        expanded = appearanceExpanded,
                        onClick = { appearanceExpanded = !appearanceExpanded }
                    )
                }
                item(key = "appearance") {
                    AnimatedVisibility(
                        visible = appearanceExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        AppearanceCard(
                            state = state,
                            viewModel = viewModel,
                            supportsDynamic = supportsDynamic,
                            themeReveal = LocalThemeReveal.current
                        )
                    }
                }
                item(key = "extra-header") {
                    CollapsibleSectionHeader(
                        title = "Дополнительно",
                        expanded = extraExpanded,
                        onClick = { extraExpanded = !extraExpanded }
                    )
                }
                item(key = "extra") {
                    AnimatedVisibility(
                        visible = extraExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        ExtraSettingsCard(state = state, viewModel = viewModel)
                    }
                }
                item(key = "colors-header") {
                    CollapsibleSectionHeader(
                        title = "Цвета предметов",
                        expanded = colorsExpanded,
                        onClick = { colorsExpanded = !colorsExpanded }
                    )
                }
                item(key = "colors") {
                    AnimatedVisibility(
                        visible = colorsExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        SubjectColorsCard(state = state, viewModel = viewModel)
                    }
                }
                item(key = "account-header") {
                    CollapsibleSectionHeader(
                        title = "Аккаунт",
                        expanded = accountExpanded,
                        onClick = { accountExpanded = !accountExpanded }
                    )
                }
                item(key = "account") {
                    AnimatedVisibility(
                        visible = accountExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        AccountCard(state = state, child = child, user = user)
                    }
                }
                item(key = "actions") {
                    ActionsCard(
                        state = state,
                        viewModel = viewModel,
                        onAbout = { showAboutDialog = true },
                        onLogout = { showLogoutDialog = true }
                    )
                }
                item(key = "footer") {
                    Text(
                        text = "МД Expressive · версия 1.8.0",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 12.dp)
                    )
                }
            }
        }
    }

    if (showLogoutDialog) {
        LogoutDialog(
            isDemo = state.isDemo,
            onDismiss = { showLogoutDialog = false },
            onConfirm = {
                showLogoutDialog = false
                viewModel.logout()
            }
        )
    }
    if (showAboutDialog) {
        AboutDialog(onDismiss = { showAboutDialog = false })
    }
}

@Composable
private fun ProfileHeader(
    user: UserInfo,
    child: Child?,
    isDemo: Boolean,
    avatarPath: String?,
    onPickAvatar: () -> Unit,
    onRemoveAvatar: () -> Unit,
    onTogglePrivacy: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val appearance = LocalAppearance.current
    val hideName = appearance.hideName
    val hideSchool = appearance.hideSchool
    val avatarBitmap = remember(avatarPath) {
        avatarPath?.let { path ->
            runCatching { android.graphics.BitmapFactory.decodeFile(path) }.getOrNull()
        }
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = 0.85f, stiffness = 420f))
            .pointerInput(appearance.privacyEnabled) {
                detectTapGestures(onDoubleTap = { onTogglePrivacy() })
            },
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = colors.primaryContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(colors.primary)
                        .clickable(onClick = onPickAvatar),
                    contentAlignment = Alignment.Center
                ) {
                    if (avatarBitmap != null) {
                        Image(
                            bitmap = avatarBitmap.asImageBitmap(),
                            contentDescription = "Аватар",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = initialsOf(user.fio),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimary
                        )
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    if (isDemo) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.tertiaryContainer
                        ) {
                            Text(
                                text = "Демо-режим",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    Text(
                        text = if (hideName) "••••••" else user.fio.ifBlank { "Ученик" },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer
                    )
                    if (child != null && child.name.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (hideName) "•••• •••••" else child.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }
            if (child != null && child.school.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        tint = colors.onPrimaryContainer.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (hideSchool) "•••••• •••••• ••••••••" else child.school,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onPickAvatar) {
                    Text(if (avatarBitmap == null) "Выбрать фото" else "Изменить фото")
                }
                if (avatarBitmap != null) {
                    Spacer(Modifier.width(4.dp))
                    TextButton(onClick = onRemoveAvatar) {
                        Text("Убрать аватар")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingIcon(icon: ImageVector) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.size(40.dp),
        shape = RoundedCornerShape(12.dp),
        color = colors.secondaryContainer
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.onSecondaryContainer,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppearanceCard(
    state: UiState,
    viewModel: AppViewModel,
    supportsDynamic: Boolean,
    themeReveal: ru.bars33.diary.ui.components.ThemeRevealController?
) {
    val colors = MaterialTheme.colorScheme
    val applyThemeChange: (() -> Unit) -> Unit = { change ->
        if (state.appearance.themeReveal && themeReveal != null) {
            themeReveal.reveal { change() }
        } else {
            change()
        }
    }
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                SettingIcon(Icons.Rounded.Palette)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Тема оформления",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Применяется ко всему приложению",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ThemeMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = state.themeMode == mode,
                        onClick = {
                            if (state.themeMode != mode) {
                                applyThemeChange { viewModel.setThemeMode(mode) }
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = ThemeMode.entries.size
                        ),
                        icon = {}
                    ) {
                        Text(
                            text = mode.label,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SettingIcon(Icons.Rounded.ColorLens)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Динамические цвета",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (supportsDynamic) {
                            "Палитра Material You под цвет обоев"
                        } else {
                            "Доступно на Android 12 и новее"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                ExpressiveSwitch(
                    checked = state.dynamicColor && supportsDynamic,
                    onCheckedChange = { enabled ->
                        applyThemeChange { viewModel.setDynamicColor(enabled) }
                    },
                    enabled = supportsDynamic
                )
            }
            if (supportsDynamic) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.padding(start = 52.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        colors.primary,
                        colors.tertiary,
                        colors.secondary,
                        colors.primaryContainer
                    ).forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(swatch)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))
            Spacer(Modifier.height(8.dp))
            AdvancedAppearanceSections(state = state, viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExtraSettingsCard(state: UiState, viewModel: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            GradeNotifier.ensureChannel(context)
            viewModel.setGradeNotifications(true)
        } else {
            viewModel.setGradeNotifications(false)
            Toast.makeText(
                context,
                "Разрешите уведомления в настройках Android",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    val onGradeNotificationsChange: (Boolean) -> Unit = { enabled ->
        if (!enabled) {
            viewModel.setGradeNotifications(false)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            GradeNotifier.ensureChannel(context)
            viewModel.setGradeNotifications(true)
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = 0.85f, stiffness = 420f)),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = colors.surfaceContainerLow,
            contentColor = colors.onSurface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            SettingSwitchRow(
                title = "Уведомления об оценках",
                subtitle = "Сообщать о новых оценках, которые появились в дневнике",
                checked = state.gradeNotifications,
                onCheckedChange = onGradeNotificationsChange
            )

            SettingSwitchRow(
                title = "Средний балл за неделю",
                subtitle = "Карточка со средним баллом и количеством оценок за выбранную неделю",
                checked = state.appearance.showWeekAverage,
                onCheckedChange = viewModel::setShowWeekAverage
            )

            SettingSwitchRow(
                title = "Скрывать выходные",
                subtitle = "Не показывать субботу и воскресенье в выборе дня",
                checked = state.appearance.hideWeekends,
                onCheckedChange = viewModel::setHideWeekends
            )

            SettingSliderRow(
                title = "Размер шрифта",
                valueLabel = "${(state.appearance.fontScale * 100).roundToInt()}%",
                value = state.appearance.fontScale,
                valueRange = 0.85f..1.3f,
                onValueChange = viewModel::setFontScale
            )

            SettingSwitchRow(
                title = "Компактные карточки",
                subtitle = "Меньше отступов — больше уроков на экране",
                checked = state.appearance.compactCards,
                onCheckedChange = viewModel::setCompactCards
            )

            SettingSliderRow(
                title = "Скругление углов",
                valueLabel = "${state.appearance.cornerRadiusDp.roundToInt()} dp",
                value = state.appearance.cornerRadiusDp,
                valueRange = 8f..28f,
                onValueChange = viewModel::setCornerRadius
            )

            SettingSwitchRow(
                title = "Скрывать темы уроков",
                subtitle = "Не показывать тему в карточках уроков",
                checked = !state.appearance.showLessonTopics,
                onCheckedChange = { viewModel.setShowLessonTopics(!it) }
            )

            Spacer(Modifier.height(12.dp))
            Text(
                text = "Скорость анимаций",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                AnimationSpeed.entries.forEachIndexed { index, speed ->
                    SegmentedButton(
                        selected = state.appearance.animationSpeed == speed,
                        onClick = { viewModel.setAnimationSpeed(speed) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = AnimationSpeed.entries.size
                        ),
                        icon = {}
                    ) {
                        Text(text = speed.label, maxLines = 1)
                    }
                }
            }

            SettingSwitchRow(
                title = "Скрывать «Разговоры о важном»",
                subtitle = "Убрать этот урок из дневника, расписания и оценок",
                checked = state.appearance.hideImportantTalk,
                onCheckedChange = viewModel::setHideImportantTalk
            )

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))
            Spacer(Modifier.height(12.dp))

            Text(
                text = "Правки домашних заданий",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Локальные правки хранятся только на этом устройстве",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = viewModel::clearAllHomeworkEdits,
                enabled = state.homeworkEdits.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Сбросить все правки Д/З (${state.homeworkEdits.size})")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubjectColorsCard(state: UiState, viewModel: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    var colorDialogSubject by remember { mutableStateOf<String?>(null) }
    val subjects = remember(state.data.days, state.subjectColors) {
        (state.data.days.flatMap { it.lessons }.map { it.discipline } + state.subjectColors.keys)
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = 0.85f, stiffness = 420f)),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = colors.surfaceContainerLow,
            contentColor = colors.onSurface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Свои цвета для предметов; цвета оценок 5/4/3/2 не меняются",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            if (subjects.isEmpty()) {
                Text(
                    text = "Предметы появятся после загрузки дневника.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            } else {
                subjects.forEach { subject ->
                    val custom = state.subjectColors[subject]
                    val tone = subjectTone(subject)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { colorDialogSubject = subject }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(tone.container)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = subject,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = custom?.let { colorToHex(it).uppercase() } ?: "по умолчанию",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant
                        )
                    }
                }
                if (state.subjectColors.isNotEmpty()) {
                    TextButton(onClick = viewModel::resetAllSubjectColors) {
                        Text("Сбросить все цвета предметов")
                    }
                }
            }
        }
    }

    val dialogSubject = colorDialogSubject
    if (dialogSubject != null) {
        AlertDialog(
            onDismissRequest = { colorDialogSubject = null },
            title = { Text("Цвет предмета") },
            text = {
                SubjectColorPicker(
                    subject = dialogSubject,
                    selectedColor = state.subjectColors[dialogSubject],
                    onPick = { viewModel.setSubjectColor(dialogSubject, it) },
                    onReset = { viewModel.resetSubjectColor(dialogSubject) }
                )
            },
            confirmButton = {
                TextButton(onClick = { colorDialogSubject = null }) {
                    Text("Готово")
                }
            },
            containerColor = colors.surfaceContainerHigh,
            shape = MaterialTheme.shapes.extraLarge
        )
    }
}

@Composable
private fun CollapsibleSectionHeader(
    title: String,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val angle by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "sectionChevron"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Rounded.ExpandMore,
            contentDescription = if (expanded) "Свернуть" else "Развернуть",
            tint = colors.onSurfaceVariant,
            modifier = Modifier.graphicsLayer { rotationZ = angle }
        )
    }
}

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
private fun AccountCard(state: UiState, child: Child?, user: UserInfo) {
    val colors = MaterialTheme.colorScheme
    val appearance = LocalAppearance.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = 0.85f, stiffness = 420f)),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow, contentColor = colors.onSurface)
    ) {
        Column(Modifier.fillMaxWidth()) {
            AccountRow(
                icon = Icons.Rounded.School,
                title = "Учебное заведение",
                value = if (appearance.hideSchool) "•••••• •••••• ••••••••"
                else child?.school?.takeIf { it.isNotBlank() } ?: "Не указано"
            )
            HorizontalDivider(
                color = colors.outlineVariant.copy(alpha = 0.4f),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            AccountRow(
                icon = Icons.Rounded.Cloud,
                title = "Источник данных",
                value = if (state.isDemo) {
                    "Демо-данные для предпросмотра"
                } else {
                    "дневник.образование33.рф · БАРС.Web-Образование"
                }
            )
            HorizontalDivider(
                color = colors.outlineVariant.copy(alpha = 0.4f),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            AccountRow(
                icon = Icons.Rounded.Lock,
                title = "Способ входа",
                value = loginMethodLabel(user.loginMethod, state.isDemo)
            )
        }
    }
}

@Composable
private fun AccountRow(icon: ImageVector, title: String, value: String) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        SettingIcon(icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface
            )
        }
    }
}

private fun loginMethodLabel(method: String, isDemo: Boolean): String = when {
    isDemo || method == "demo" -> "Демо-режим"
    method == "esia" -> "Госуслуги (ЕСИА)"
    else -> "Логин и пароль Барс.Web-Образование"
}

@Composable
private fun ActionsCard(
    state: UiState,
    viewModel: AppViewModel,
    onAbout: () -> Unit,
    onLogout: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val busy = state.isLoading || state.isRefreshing
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (state.isDemo) {
            ExpressiveButton(
                onClick = { viewModel.logout() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Войти в реальный аккаунт", fontWeight = FontWeight.SemiBold)
            }
        }
        ExpressiveFilledTonalButton(
            onClick = viewModel::refresh,
            enabled = !busy,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            if (busy) {
                M3CircularWavyLoader(
                    modifier = Modifier.size(18.dp),
                    size = 18.dp,
                    color = LocalContentColor.current,
                    trackColor = LocalContentColor.current.copy(alpha = 0.25f)
                )
                Spacer(Modifier.width(8.dp))
                Text("Обновляем…", fontWeight = FontWeight.SemiBold)
            } else {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Обновить данные", fontWeight = FontWeight.SemiBold)
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow, contentColor = colors.onSurface)
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingIcon(Icons.Rounded.SystemUpdate)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Автообновление",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Проверять обновления при запуске",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    ExpressiveSwitch(
                        checked = state.autoUpdateCheck,
                        onCheckedChange = viewModel::setAutoUpdateCheck
                    )
                }
                HorizontalDivider(
                    color = colors.outlineVariant.copy(alpha = 0.4f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.checkForUpdates(manual = true) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingIcon(Icons.Rounded.SystemUpdate)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Проверить обновления",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = when {
                                state.updateDownloading -> "Скачивание… ${state.updateProgress}%"
                                state.updateChecking -> "Проверяем…"
                                state.updateReady -> "Обновление скачано — нажмите, чтобы установить"
                                else -> "Текущая версия 1.6.0 · обновления с GitHub"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    if (state.updateChecking || state.updateDownloading) {
                        M3CircularWavyLoader(
                            modifier = Modifier.size(20.dp),
                            size = 20.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant
                        )
                    }
                }
            }
        }
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onAbout),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow, contentColor = colors.onSurface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingIcon(Icons.Rounded.Info)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "О приложении",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Версия 1.6.0 · Material Design 3",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant
                )
            }
        }
        OutlinedButton(
            onClick = onLogout,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error),
            border = BorderStroke(1.dp, colors.error.copy(alpha = 0.5f))
        ) {
            Icon(
                imageVector = Icons.Rounded.ExitToApp,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (state.isDemo) "Выйти из демо-режима" else "Выйти",
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun LogoutDialog(
    isDemo: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.ExitToApp,
                contentDescription = null
            )
        },
        title = {
            Text(if (isDemo) "Выйти из демо-режима?" else "Выйти из аккаунта?")
        },
        text = {
            Text(
                if (isDemo) {
                    "Вы вернётесь на экран входа и сможете войти в реальный аккаунт."
                } else {
                    "Сессия будет завершена, а сохранённые данные входа удалены с устройства."
                }
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.error,
                    contentColor = colors.onError
                )
            ) {
                Text("Выйти")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        },
        containerColor = colors.surfaceContainerHigh,
        shape = MaterialTheme.shapes.extraLarge
    )
}

@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null
            )
        },
        title = { Text("МД Expressive") },
        text = {
            Column {
                Text(
                    text = "Версия 1.6.0 · Material Design 3",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Неофициальный клиент электронного дневника «БАРС.Web-Образование». " +
                        "Поддерживает Владимирскую область и другие регионы, где используется БАРС.Web-Образование.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Пароль не сохраняется на устройстве. На Android 12+ используется динамическая тема Material You под цвет обоев.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Авторы: w9xeex и DeepSeek",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Понятно")
            }
        },
        containerColor = colors.surfaceContainerHigh,
        shape = MaterialTheme.shapes.extraLarge
    )
}
