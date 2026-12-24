package ru.bars33.diary.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.bars33.diary.data.homeworkItemsWithEdits
import ru.bars33.diary.data.isImportantTalk
import ru.bars33.diary.ui.components.FloatingNavBar
import ru.bars33.diary.ui.components.UpdateDialog
import ru.bars33.diary.ui.screens.DiaryScreen
import ru.bars33.diary.ui.screens.EsiaScreen
import ru.bars33.diary.ui.screens.HomeworkScreen
import ru.bars33.diary.ui.screens.LoginScreen
import ru.bars33.diary.ui.screens.ProfileScreen
import ru.bars33.diary.ui.screens.ProgressScreen
import ru.bars33.diary.ui.theme.Bars33Theme

@Composable
fun BarsApp(
    viewModel: AppViewModel = viewModel(),
    openToday: Boolean = false,
    onOpenTodayHandled: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.phase) {
        if (state.phase == Phase.MAIN) viewModel.autoCheckUpdates()
    }
    LaunchedEffect(openToday, state.phase) {
        if (openToday && state.phase == Phase.MAIN) {
            viewModel.openToday()
            onOpenTodayHandled()
        }
    }
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (state.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val appearance = state.appearance
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalAppearance provides appearance,
        LocalSubjectColors provides state.subjectColors,
        LocalDensity provides Density(
            density = density.density,
            fontScale = density.fontScale * appearance.fontScale
        )
    ) {
        Bars33Theme(darkTheme = darkTheme, dynamicColor = state.dynamicColor) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                when (state.phase) {
                    Phase.CHECKING -> SplashScreen()
                    Phase.LOGIN -> LoginScreen(state = state, viewModel = viewModel)
                    Phase.ESIA -> EsiaScreen(state = state, viewModel = viewModel)
                    Phase.MAIN -> MainScreen(state = state, viewModel = viewModel)
                }
            }
            // Диалог внутри Bars33Theme: использует ту же ColorScheme (динамическую/кастомную).
            UpdateDialog(state = state, viewModel = viewModel)
        }
    }
}

@Composable
private fun SplashScreen() {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(colors.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MenuBook,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(44.dp)
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "МД Expressive",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(18.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(26.dp),
                strokeWidth = 3.dp
            )
        }
    }
}

@Composable
private fun MainScreen(state: UiState, viewModel: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    val appearance = LocalAppearance.current
    val hideImportantTalk = appearance.hideImportantTalk
    val pendingHomework = remember(
        state.data.days, state.homeworkEdits, state.homeworkDone, hideImportantTalk
    ) {
        homeworkItemsWithEdits(state.data.days, state.homeworkEdits)
            .filterNot { hideImportantTalk && it.lesson.isImportantTalk() }
            .count { it.key !in state.homeworkDone }
    }

    // Плавный fade-through без одновременной композиции двух экранов:
    // сначала гаснет текущая вкладка, затем показывается новая.
    var displayedTab by remember { mutableStateOf(state.tab) }
    val contentAlpha = remember { Animatable(1f) }
    val animationDurationMs = state.appearance.animationSpeed.durationMs
    val halfMs = (animationDurationMs / 2).coerceAtLeast(1)
    LaunchedEffect(state.tab, animationDurationMs) {
        if (state.tab != displayedTab) {
            if (animationDurationMs <= 0) {
                displayedTab = state.tab
                contentAlpha.snapTo(1f)
            } else {
                contentAlpha.animateTo(0f, tween(durationMillis = halfMs))
                displayedTab = state.tab
                contentAlpha.animateTo(1f, tween(durationMillis = halfMs))
            }
        } else if (contentAlpha.value < 1f) {
            // Быстрое переключение туда-обратно: возвращаем видимость текущей вкладки.
            if (animationDurationMs <= 0) {
                contentAlpha.snapTo(1f)
            } else {
                contentAlpha.animateTo(1f, tween(durationMillis = halfMs))
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (appearance.floatingNavBar) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    FloatingNavBar(
                        selected = state.tab,
                        onSelect = viewModel::selectTab
                    )
                }
            } else {
                NavigationBar(containerColor = colors.surfaceContainer) {
                    MainTab.entries.forEach { tab ->
                        val selected = state.tab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (tab == MainTab.HOMEWORK && pendingHomework > 0) {
                                            Badge {
                                                Text(
                                                    text = if (pendingHomework > 99) "99+" else pendingHomework.toString()
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                }
                            },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = colors.onSecondaryContainer,
                                selectedTextColor = colors.onSurface,
                                indicatorColor = colors.secondaryContainer,
                                unselectedIconColor = colors.onSurfaceVariant,
                                unselectedTextColor = colors.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Каждая вкладка получает свежее состояние прокрутки: позиция не запоминается.
            val screenListState = remember(displayedTab) { LazyListState() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = contentAlpha.value }
            ) {
                when (displayedTab) {
                    MainTab.DIARY -> DiaryScreen(state, viewModel, screenListState)
                    MainTab.PROGRESS -> ProgressScreen(state, viewModel, screenListState)
                    MainTab.HOMEWORK -> HomeworkScreen(state, viewModel, screenListState)
                    MainTab.PROFILE -> ProfileScreen(state, viewModel, screenListState)
                }
            }
        }
    }
}

private fun tabIcon(tab: MainTab, selected: Boolean): ImageVector = when (tab) {
    MainTab.DIARY -> if (selected) Icons.Rounded.MenuBook else Icons.Outlined.MenuBook
    MainTab.PROGRESS -> if (selected) Icons.Rounded.Insights else Icons.Outlined.Insights
    MainTab.HOMEWORK -> if (selected) Icons.Rounded.Assignment else Icons.Outlined.Assignment
    MainTab.PROFILE -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
}

