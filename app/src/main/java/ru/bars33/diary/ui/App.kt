package ru.bars33.diary.ui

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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import ru.bars33.diary.data.calculateWeekStats
import ru.bars33.diary.data.homeworkItemsWithEdits
import ru.bars33.diary.data.isImportantTalk
import ru.bars33.diary.ui.components.FloatingNavBar
import ru.bars33.diary.ui.components.LocalBlurredBackdropEnabled
import ru.bars33.diary.ui.components.LocalHapticFeedbackEnabled
import ru.bars33.diary.ui.components.LocalSpringPhysicsEnabled
import ru.bars33.diary.ui.components.OnboardingOverlay
import ru.bars33.diary.ui.components.SnowLayer
import ru.bars33.diary.ui.components.ThemeRevealHost
import ru.bars33.diary.ui.components.TopMenuPullHandle
import ru.bars33.diary.ui.components.TopPullQuickMenu
import ru.bars33.diary.ui.components.UpdateDialog
import ru.bars33.diary.ui.components.WallpaperBackdrop
import ru.bars33.diary.ui.components.rememberTopMenuState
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
    openTabRequest: MainTab? = null,
    onOpenTabHandled: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.phase) {
        if (state.phase == Phase.MAIN) viewModel.autoCheckUpdates()
    }
    LaunchedEffect(openTabRequest, state.phase) {
        if (openTabRequest != null && state.phase == Phase.MAIN) {
            viewModel.selectTab(openTabRequest)
            onOpenTabHandled()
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
    Bars33Theme(
        darkTheme = darkTheme,
        dynamicColor = state.dynamicColor,
        appearance = appearance
    ) {
        CompositionLocalProvider(
            LocalAppearance provides appearance,
            LocalSubjectColors provides state.subjectColors,
            LocalBlurredBackdropEnabled provides appearance.liquidGlass,
            LocalSpringPhysicsEnabled provides appearance.springPhysics,
            LocalHapticFeedbackEnabled provides appearance.haptics,
            LocalDensity provides Density(
                density = density.density,
                fontScale = density.fontScale * appearance.fontScale
            )
        ) {
            ThemeRevealHost(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Фон: цвет темы, обои из галереи с затемнением и размытием.
                    WallpaperBackdrop(appearance = appearance, modifier = Modifier.fillMaxSize())

                    // Снег «на фоне» — под карточками, остальные режимы — поверх контента.
                    if (appearance.snowMode == SnowSetting.BACKGROUND) {
                        SnowLayer(appearance = appearance, modifier = Modifier.fillMaxSize())
                    }

                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onBackground
                    ) {
                        when (state.phase) {
                            Phase.CHECKING -> SplashScreen()
                            Phase.LOGIN -> LoginScreen(state = state, viewModel = viewModel)
                            Phase.ESIA -> EsiaScreen(state = state, viewModel = viewModel)
                            Phase.MAIN -> MainScreen(state = state, viewModel = viewModel)
                        }
                    }

                    // Снег поверх карточек (шапка, метель, свой режим).
                    if (appearance.snowMode != SnowSetting.OFF &&
                        appearance.snowMode != SnowSetting.BACKGROUND
                    ) {
                        SnowLayer(appearance = appearance, modifier = Modifier.fillMaxSize())
                    }

                    // Приветственный онбординг с подсказками по жестам.
                    if (state.phase == Phase.MAIN && state.showOnboarding) {
                        OnboardingOverlay(onDone = viewModel::dismissOnboarding)
                    }

                    UpdateDialog(state = state, viewModel = viewModel)
                }
            }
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
            ru.bars33.diary.ui.components.ExpressiveContainedLoadingIndicator(
                containerSize = 44.dp,
                indicatorSize = 34.dp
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
    val topMenu = rememberTopMenuState()
    val scope = rememberCoroutineScope()
    val weekAverage = remember(state.data.days) {
        calculateWeekStats(state.data.days).average
    }

    // Контент вкладки показывается сразу, без fade-out-паузы: переключение снизу
    // ощущается мгновенным, а анимируется только индикатор в панели навигации.
    val displayedTab = state.tab
    val dockTabs = remember(appearance.dockTabs, state.tab) {
        if (state.tab in appearance.dockTabs) appearance.dockTabs
        else (appearance.dockTabs + state.tab).distinct()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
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
                            onSelect = viewModel::selectTab,
                            tabs = dockTabs,
                            onAction = {
                                when (appearance.dockAction) {
                                    DockAction.SETTINGS -> viewModel.selectTab(MainTab.PROFILE)
                                    DockAction.REFRESH -> viewModel.refresh()
                                    DockAction.MENU -> scope.launch { topMenu.toggle() }
                                    DockAction.NONE -> Unit
                                }
                            }
                        )
                    }
                } else {
                    NavigationBar(containerColor = colors.surfaceContainer) {
                        dockTabs.forEach { tab ->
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
                when (displayedTab) {
                    MainTab.DIARY -> DiaryScreen(state, viewModel, screenListState)
                    MainTab.PROGRESS -> if (appearance.hideMarks) {
                        PrivateTabStub(
                            title = "Оценки скрыты",
                            message = "Режим приватности скрывает успеваемость и итоговые оценки. Отключите его в настройках или двойным тапом по имени."
                        )
                    } else {
                        ProgressScreen(state, viewModel, screenListState)
                    }
                    MainTab.HOMEWORK -> if (appearance.hideHomework) {
                        PrivateTabStub(
                            title = "Домашние задания скрыты",
                            message = "Режим приватности скрывает список заданий. Отключите его в настройках или двойным тапом по имени."
                        )
                    } else {
                        HomeworkScreen(state, viewModel, screenListState)
                    }
                    MainTab.PROFILE -> ProfileScreen(state, viewModel, screenListState)
                }
            }
        }

        // Верхняя «ручка» и вытягиваемое меню быстрых действий.
        if (appearance.showTopMenu) {
            TopMenuPullHandle(
                state = topMenu,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
        TopPullQuickMenu(
            state = topMenu,
            currentTab = state.tab,
            appearance = appearance,
            userName = state.user?.let { user ->
                val child = user.children.getOrNull(state.selectedChild) ?: user.children.firstOrNull()
                child?.name?.takeIf { it.isNotBlank() } ?: user.fio
            }.orEmpty(),
            className = state.user?.let { user ->
                (user.children.getOrNull(state.selectedChild) ?: user.children.firstOrNull())?.school.orEmpty()
            }.orEmpty(),
            formatAverage = weekAverage?.let { ru.bars33.diary.ui.components.formatAverage(it) },
            onSelectTab = viewModel::selectTab,
            onRefresh = viewModel::refresh,
            onTogglePrivacy = { viewModel.setPrivacyEnabled(!appearance.privacyEnabled) },
            onOpenAppearance = { viewModel.selectTab(MainTab.PROFILE) }
        )
    }
}

@Composable
private fun PrivateTabStub(title: String, message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        ru.bars33.diary.ui.screens.PrivateContentCard(title = title, message = message)
    }
}

private fun tabIcon(tab: MainTab, selected: Boolean): ImageVector = when (tab) {
    MainTab.DIARY -> if (selected) Icons.Rounded.MenuBook else Icons.Outlined.MenuBook
    MainTab.PROGRESS -> if (selected) Icons.Rounded.Insights else Icons.Outlined.Insights
    MainTab.HOMEWORK -> if (selected) Icons.Rounded.Assignment else Icons.Outlined.Assignment
    MainTab.PROFILE -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
}
