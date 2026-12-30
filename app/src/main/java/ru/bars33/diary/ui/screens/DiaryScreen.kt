package ru.bars33.diary.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Room
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.bars33.diary.data.DiaryDay
import ru.bars33.diary.data.Lesson
import ru.bars33.diary.data.WeekStats
import ru.bars33.diary.data.applyHomeworkEdits
import ru.bars33.diary.data.calculateWeekStats
import ru.bars33.diary.data.dayTitle
import ru.bars33.diary.data.formatRoom
import ru.bars33.diary.data.withoutImportantTalk
import ru.bars33.diary.data.homeworkItems
import ru.bars33.diary.data.homeworkItemsWithEdits
import ru.bars33.diary.data.isImportantTalk
import ru.bars33.diary.data.relativeDayLabel
import ru.bars33.diary.ui.AppViewModel
import ru.bars33.diary.ui.DiaryBlock
import ru.bars33.diary.ui.LocalAppearance
import ru.bars33.diary.ui.MainTab
import ru.bars33.diary.ui.UiState
import ru.bars33.diary.ui.components.ChildSelector
import ru.bars33.diary.ui.components.DayChipRow
import ru.bars33.diary.ui.components.EmptyState
import ru.bars33.diary.ui.components.ErrorBanner
import ru.bars33.diary.ui.components.ExpressiveIconButton
import ru.bars33.diary.ui.components.GradeBadge
import ru.bars33.diary.ui.components.LoadingState
import ru.bars33.diary.ui.components.M3CircularWavyLoader
import ru.bars33.diary.ui.components.MetaText
import ru.bars33.diary.ui.components.SectionHeader
import ru.bars33.diary.ui.components.TextWithLinks
import ru.bars33.diary.ui.components.WeekSwitcher
import ru.bars33.diary.ui.components.formatAverage
import ru.bars33.diary.ui.components.gradeColors
import ru.bars33.diary.ui.components.pluralize
import ru.bars33.diary.ui.components.subjectTone
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryScreen(
    state: UiState,
    viewModel: AppViewModel,
    listState: LazyListState = rememberLazyListState()
) {
    val colors = MaterialTheme.colorScheme
    val appearance = LocalAppearance.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val user = state.user
    val child = user?.children?.getOrNull(state.selectedChild) ?: user?.children?.firstOrNull()
    val hasData = state.data.days.isNotEmpty()
    var showHomeworkEditor by rememberSaveable { mutableStateOf(false) }
    var showSchedule by rememberSaveable { mutableStateOf(false) }
    val weekStart = state.weekStart
    val weekEnd = weekStart.plusDays(6)
    val selectedInWeek = !state.selectedDay.isBefore(weekStart) && !state.selectedDay.isAfter(weekEnd)
    val selectedDate = if (selectedInWeek) state.selectedDay else weekStart

    LaunchedEffect(weekStart, state.selectedDay) {
        if (!selectedInWeek) viewModel.selectDay(weekStart)
    }
    // Подсветка урока после перехода из «Успеваемости» гаснет через несколько секунд.
    LaunchedEffect(state.highlightLessonId, state.highlightLessonDate) {
        if (state.highlightLessonId != null) {
            kotlinx.coroutines.delay(4000)
            viewModel.clearHighlight()
        }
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
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .pointerInput(appearance.privacyEnabled) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        viewModel.setPrivacyEnabled(!appearance.privacyEnabled)
                                    }
                                )
                            }
                    ) {
                        Text(
                            text = if (showSchedule) "Расписание" else "Главное меню",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val rawSubtitle = when {
                            state.isDemo -> "Демо-режим" + child?.name?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                            child != null -> listOf(child.name, child.school)
                                .filter { it.isNotBlank() }
                                .joinToString(" · ")
                            else -> "Оценки и уроки"
                        }
                        val childName = child?.name.orEmpty()
                        val childSchool = child?.school.orEmpty()
                        val subtitle = when {
                            appearance.hideName && appearance.hideSchool -> "•••••• · ••••••"
                            appearance.hideName && childName.isNotBlank() -> rawSubtitle.replace(childName, "••••••")
                            appearance.hideSchool && childSchool.isNotBlank() -> rawSubtitle.replace(childSchool, "••••••")
                            appearance.hideName && child == null -> "Демо-режим".takeIf { state.isDemo } ?: "••••••"
                            appearance.hideSchool && child == null -> "Демо-режим".takeIf { state.isDemo } ?: "••••••"
                            else -> rawSubtitle
                        }
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    if (!showSchedule) {
                        ExpressiveIconButton(
                            onClick = { showHomeworkEditor = true },
                            enabled = hasData
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Изменить домашнее задание")
                        }
                    }
                    if (state.isRefreshing) {
                        M3CircularWavyLoader(
                            modifier = Modifier
                                .padding(end = 16.dp)
                                .size(22.dp),
                            size = 22.dp
                        )
                    } else {
                        ExpressiveIconButton(
                            onClick = viewModel::refresh,
                            enabled = !state.isLoading
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Обновить")
                        }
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
        when {
            state.isLoading && !hasData -> LoadingState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                text = "Загружаем дневник…"
            )

            state.error != null && !hasData -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ErrorBanner(message = state.error, onRetry = viewModel::refresh)
                Spacer(Modifier.height(8.dp))
                EmptyState(
                    icon = Icons.Rounded.EventBusy,
                    title = "Не удалось загрузить дневник",
                    message = "Проверьте подключение к интернету и попробуйте ещё раз."
                )
            }

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = padding.calculateTopPadding())
            ) {
                DiaryModeSwitcher(
                    showSchedule = showSchedule,
                    onDiary = { showSchedule = false },
                    onSchedule = { showSchedule = true }
                )
                val contentPadding = PaddingValues(0.dp)
                if (showSchedule) {
                    ScheduleContent(
                        state = state,
                        viewModel = viewModel,
                        padding = contentPadding,
                        selectedDate = selectedDate
                    )
                } else {
                    DiaryContent(
                        state = state,
                        viewModel = viewModel,
                        padding = contentPadding,
                        listState = listState,
                        selectedDate = selectedDate
                    )
                }
            }
        }
    }

    if (showHomeworkEditor || state.editHomeworkSubject != null) {
        HomeworkEditorDialog(
            state = state,
            onEdit = viewModel::setHomeworkEdit,
            onDismiss = {
                showHomeworkEditor = false
                viewModel.clearEditHomeworkTarget()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiaryModeSwitcher(
    showSchedule: Boolean,
    onDiary: () -> Unit,
    onSchedule: () -> Unit
) {
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 4.dp)
    ) {
        SegmentedButton(
            selected = !showSchedule,
            onClick = onDiary,
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            icon = {}
        ) {
            Text("Главное", maxLines = 1)
        }
        SegmentedButton(
            selected = showSchedule,
            onClick = onSchedule,
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            icon = {}
        ) {
            Text("Расписание", maxLines = 1)
        }
    }
}

@Composable
private fun AnimatedEntry(content: @Composable () -> Unit) {
    val visibleState = remember { androidx.compose.animation.core.MutableTransitionState(false) }
    visibleState.targetState = true
    AnimatedVisibility(
        visibleState = visibleState,
        enter = fadeIn(androidx.compose.animation.core.tween(280)) +
            expandVertically(spring(dampingRatio = 0.82f, stiffness = 360f)),
        exit = fadeOut(androidx.compose.animation.core.tween(160)) +
            shrinkVertically(spring(dampingRatio = 0.9f, stiffness = 420f))
    ) {
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiaryContent(
    state: UiState,
    viewModel: AppViewModel,
    padding: PaddingValues,
    listState: LazyListState = rememberLazyListState(),
    selectedDate: LocalDate = state.selectedDay
) {
    val colors = MaterialTheme.colorScheme
    val appearance = LocalAppearance.current
    val days = remember(state.data.days, state.homeworkEdits, appearance.hideImportantTalk) {
        applyHomeworkEdits(state.data.days, state.homeworkEdits)
            .map { it.withoutImportantTalk(appearance.hideImportantTalk) }
            .sortedBy { it.date }
    }
    val daysByDate = remember(days) { days.associateBy { it.date } }
    val selectedDay = daysByDate[selectedDate]
    val children = state.user?.children.orEmpty()
    val stats = remember(days) { calculateWeekStats(days) }
    var sheetSubject by rememberSaveable { mutableStateOf<String?>(null) }
    var sheetLessonId by rememberSaveable { mutableStateOf<String?>(null) }
    var sheetLessonDate by rememberSaveable { mutableStateOf<Long?>(null) }

    LaunchedEffect(sheetSubject) {
        if (sheetSubject != null) viewModel.ensurePeriodLoaded()
    }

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
        if (children.size > 1) {
            item(key = "child") {
                AnimatedEntry {
                    ChildSelector(
                        children = children,
                        selectedIndex = state.selectedChild,
                        onSelect = viewModel::selectChild
                    )
                }
            }
        }

        if (state.error != null) {
            item(key = "error") {
                ErrorBanner(message = state.error, onRetry = viewModel::refresh)
            }
        }

        // Порядок блоков главного экрана настраивается в «Профиль → Оформление → Блоки главного экрана».
        appearance.diaryBlocks.forEach { block ->
            when (block) {
                DiaryBlock.WEEK -> item(key = "week") {
                    AnimatedEntry {
                        WeekSwitcher(
                            weekStart = state.weekStart,
                            onPrevious = { viewModel.changeWeek(-1) },
                            onNext = { viewModel.changeWeek(1) },
                            onCurrent = viewModel::goToCurrentWeek
                        )
                    }
                }

                DiaryBlock.OVERVIEW -> item(key = "overview") {
                    AnimatedEntry {
                        OverviewCards(
                            state = state,
                            stats = stats,
                            days = days,
                            selectedDay = selectedDate,
                            viewModel = viewModel
                        )
                    }
                }

                DiaryBlock.SUMMARY -> if (appearance.showWeekAverage) {
                    item(key = "summary") {
                        AnimatedEntry {
                            WeekSummaryCard(
                                stats = stats,
                                fallbackAverage = state.data.averages?.total,
                                subPeriod = state.data.averages?.subPeriod.orEmpty()
                            )
                        }
                    }
                }

                DiaryBlock.CHIPS -> item(key = "day-chips") {
                    AnimatedEntry {
                        DayChipRow(
                            weekStart = state.weekStart,
                            selectedDate = selectedDate,
                            daysWithContent = remember(daysByDate) {
                                daysByDate.filterValues { it.lessons.isNotEmpty() }.keys
                            },
                            onSelectDate = { viewModel.selectDay(it) },
                            showWeekends = !appearance.hideWeekends
                        )
                    }
                }

                DiaryBlock.RECENT -> item(key = "recent") {
                    AnimatedEntry {
                        RecentMarksCard(days = days)
                    }
                }

                DiaryBlock.DAYS -> {
                    item(key = "days-header") {
                        val daysWithLessons = days.count { it.lessons.isNotEmpty() }
                        SectionHeader(
                            title = "Уроки и оценки",
                            trailing = {
                                if (daysWithLessons > 0 && !appearance.hideLessons) {
                                    Text(
                                        text = "$daysWithLessons ${pluralize(daysWithLessons, "день", "дня", "дней")} с уроками",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        )
                    }
                    when {
                        appearance.hideLessons -> item(key = "days-private") {
                            PrivateContentCard(
                                title = "Уроки скрыты",
                                message = "Режим приватности скрывает расписание и список уроков. Отключите его в настройках или двойным тапом по имени."
                            )
                        }

                        days.isEmpty() -> item(key = "days-empty") {
                            EmptyState(
                                icon = Icons.Rounded.EventBusy,
                                title = "На этой неделе нет данных",
                                message = "Возможно, уроки ещё не добавлены или неделя выходная. Попробуйте выбрать другую неделю."
                            )
                        }

                        else -> item(key = "selected-day-${selectedDate.toEpochDay()}") {
                            AnimatedEntry {
                                DaySection(
                                    day = selectedDay ?: DiaryDay(date = selectedDate),
                                    homeworkEdits = state.homeworkEdits,
                                    viewModel = viewModel,
                                    highlightDate = state.highlightLessonDate,
                                    highlightLessonId = state.highlightLessonId,
                                    onOpenLesson = { date, lesson ->
                                        sheetLessonDate = date.toEpochDay()
                                        sheetLessonId = lesson.id
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val openLessonDate = sheetLessonDate
    val openLesson = if (sheetLessonId != null && openLessonDate != null) {
        daysByDate[LocalDate.ofEpochDay(openLessonDate)]?.lessons?.firstOrNull { it.id == sheetLessonId }
    } else {
        null
    }
    if (openLesson != null && openLessonDate != null) {
        LessonDetailSheet(
            lesson = openLesson,
            date = LocalDate.ofEpochDay(openLessonDate),
            state = state,
            onEditHomework = {
                val date = LocalDate.ofEpochDay(openLessonDate)
                val lessonId = openLesson.id
                sheetLessonId = null
                sheetLessonDate = null
                viewModel.selectLessonForEdit(date, lessonId)
            },
            onOpenSubjectStats = {
                val subject = openLesson.discipline
                sheetLessonId = null
                sheetLessonDate = null
                sheetSubject = subject
            },
            onDismiss = {
                sheetLessonId = null
                sheetLessonDate = null
            }
        )
    }

    val openSubject = sheetSubject
    if (openSubject != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { sheetSubject = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            SubjectSheetContent(
                subject = openSubject,
                state = state,
                viewModel = viewModel,
                onOpenLesson = { date, lessonId ->
                    viewModel.openDiaryForLesson(date, lessonId)
                    sheetSubject = null
                },
                onDismiss = { sheetSubject = null }
            )
        }
    }
}

/** Плашка «содержимое скрыто режимом приватности». */
@Composable
internal fun PrivateContentCard(title: String, message: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surfaceContainerLow,
        contentColor = colors.onSurface
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(32.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun OverviewCards(
    state: UiState,
    stats: WeekStats,
    days: List<DiaryDay>,
    selectedDay: LocalDate,
    viewModel: AppViewModel
) {
    val colors = MaterialTheme.colorScheme
    val appearance = LocalAppearance.current
    val average = stats.average ?: state.data.averages?.total
    val pendingHomework = remember(days, state.homeworkEdits, state.homeworkDone, appearance.hideImportantTalk) {
        homeworkItemsWithEdits(days, state.homeworkEdits)
            .filterNot { appearance.hideImportantTalk && it.lesson.isImportantTalk() }
            .count { it.key !in state.homeworkDone }
    }
    val lessonsToday = remember(days, selectedDay) {
        days.firstOrNull { it.date == selectedDay }?.lessons?.size ?: 0
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KeyMetricCard(
                title = "Средний балл",
                value = when {
                    appearance.hideMarks -> "•.••"
                    average != null -> formatAverage(average)
                    else -> "—"
                },
                subtitle = state.data.averages?.subPeriod?.takeIf { it.isNotBlank() } ?: "за неделю",
                container = colors.primaryContainer,
                content = colors.onPrimaryContainer,
                onClick = { viewModel.selectTab(MainTab.PROGRESS) },
                modifier = Modifier.weight(1f)
            )
            KeyMetricCard(
                title = "Оценки за неделю",
                value = if (appearance.hideMarks) "•" else stats.counts.values.sum().toString(),
                subtitle = "5: ${stats.counts[5] ?: 0} · 4: ${stats.counts[4] ?: 0} · 3: ${stats.counts[3] ?: 0} · 2: ${stats.counts[2] ?: 0}",
                container = colors.secondaryContainer,
                content = colors.onSecondaryContainer,
                onClick = { viewModel.selectTab(MainTab.PROGRESS) },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KeyMetricCard(
                title = "Домашние задания",
                value = if (appearance.hideHomework) "••" else pendingHomework.toString(),
                subtitle = if (pendingHomework == 0) "всё выполнено" else "осталось сделать",
                container = colors.tertiaryContainer,
                content = colors.onTertiaryContainer,
                onClick = { viewModel.selectTab(MainTab.HOMEWORK) },
                modifier = Modifier.weight(1f)
            )
            KeyMetricCard(
                title = "Уроков в выбранный день",
                value = if (appearance.hideLessons) "••" else lessonsToday.toString(),
                subtitle = dayTitle(selectedDay),
                container = colors.surfaceContainerHigh,
                content = colors.onSurface,
                onClick = { viewModel.selectTab(MainTab.DIARY) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun KeyMetricCard(
    title: String,
    value: String,
    subtitle: String,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = content.copy(alpha = 0.8f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = content
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = content.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecentMarksCard(days: List<DiaryDay>) {
    val colors = MaterialTheme.colorScheme
    val recent = remember(days) {
        days.sortedByDescending { it.date }.flatMap { day ->
            day.lessons.sortedBy { it.number }.flatMap { lesson ->
                lesson.marks.map { mark -> Triple(day.date, lesson, mark) }
            }
        }.take(6)
    }
    if (recent.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(title = "Последние оценки")
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = colors.surfaceContainerLow,
                contentColor = colors.onSurface
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                recent.forEachIndexed { index, (date, lesson, mark) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GradeBadge(mark.value, size = 34.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = lesson.discipline,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitle = buildString {
                                append(dayTitle(date))
                                if (mark.description.isNotBlank()) {
                                    append(" · ")
                                    append(mark.description)
                                }
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (index != recent.lastIndex) {
                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekSummaryCard(
    stats: WeekStats,
    fallbackAverage: Double?,
    subPeriod: String
) {
    val colors = MaterialTheme.colorScheme
    val hideMarks = LocalAppearance.current.hideMarks
    val average = stats.average ?: fallbackAverage
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = 0.82f, stiffness = 380f)),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = colors.primaryContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Средний балл за неделю",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = if (hideMarks) "•.••" else average?.let(::formatAverage) ?: "—",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimaryContainer
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "из 5",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onPrimaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }
                if (subPeriod.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.primary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = subPeriod,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(5, 4, 3, 2).forEach { grade ->
                    val tone = gradeColors(grade.toString())
                    val count = stats.counts[grade] ?: 0
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = tone.container
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (hideMarks) "•" else count.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = tone.content
                            )
                            Text(
                                text = gradeWord(grade),
                                style = MaterialTheme.typography.labelSmall,
                                color = tone.content.copy(alpha = 0.85f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun gradeWord(grade: Int): String = when (grade) {
    5 -> "пятёрки"
    4 -> "четвёрки"
    3 -> "тройки"
    else -> "двойки"
}

@Composable
private fun DaySection(
    day: DiaryDay,
    homeworkEdits: Map<String, String>,
    viewModel: AppViewModel,
    highlightDate: LocalDate? = null,
    highlightLessonId: String? = null,
    onOpenLesson: (LocalDate, Lesson) -> Unit = { _, _ -> }
) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = dayTitle(day.date),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    relativeDayLabel(day.date)?.let { relative ->
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.primaryContainer
                        ) {
                            Text(
                                text = relative,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                if (day.lessons.isNotEmpty()) {
                    val marksCount = day.lessons.sumOf { it.marks.size }
                    val text = buildString {
                        append(day.lessons.size)
                        append(' ')
                        append(pluralize(day.lessons.size, "урок", "урока", "уроков"))
                        if (marksCount > 0) {
                            append(" · ")
                            append(marksCount)
                            append(' ')
                            append(pluralize(marksCount, "оценка", "оценки", "оценок"))
                        }
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        if (day.lessons.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = colors.surfaceContainerLow,
                contentColor = colors.onSurface
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EventBusy,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = day.kind?.takeIf { it.isNotBlank() } ?: "Уроков нет",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        } else {
            val lessonSpacing = if (LocalAppearance.current.compactCards) 5.dp else 8.dp
            Column(verticalArrangement = Arrangement.spacedBy(lessonSpacing)) {
                day.lessons.sortedBy { it.number }.forEach { lesson ->
                    LessonCard(
                        lesson = lesson,
                        highlighted = day.date == highlightDate && lesson.id == highlightLessonId,
                        onEditHomework = { viewModel.selectLessonForEdit(day.date, lesson.id) },
                        onOpenLesson = { onOpenLesson(day.date, lesson) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LessonCard(
    lesson: Lesson,
    highlighted: Boolean = false,
    onEditHomework: () -> Unit,
    onOpenLesson: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val appearance = LocalAppearance.current
    val tone = subjectTone(lesson.discipline)
    val shape = RoundedCornerShape(appearance.cornerRadiusDp.dp)
    val contentPadding = if (appearance.compactCards) 10.dp else 14.dp
    val hasHomework = lesson.homework.isNotEmpty() && !appearance.hideHomework

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onOpenLesson),
        shape = shape,
        border = if (highlighted) BorderStroke(2.dp, colors.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) colors.surfaceContainerHigh else colors.surfaceContainerLow,
            contentColor = colors.onSurface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Surface(
                    shape = RoundedCornerShape(appearance.cornerRadiusDp.dp * 0.7f),
                    color = tone.container,
                    contentColor = tone.content,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = lesson.number.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tone.content
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = lesson.discipline,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (appearance.showLessonTopics && lesson.topic.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        TextWithLinks(
                            text = lesson.topic,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val time = listOf(lesson.startTime, lesson.endTime)
                            .filter { it.isNotBlank() }
                            .joinToString("–")
                        if (time.isNotBlank()) {
                            MetaText(icon = Icons.Rounded.Schedule, text = time)
                            if (lesson.room.isNotBlank()) Spacer(Modifier.width(10.dp))
                        }
                        if (lesson.room.isNotBlank()) {
                            MetaText(
                                icon = Icons.Rounded.Room,
                                text = formatRoom(lesson.room),
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                    }
                }
                if (lesson.marks.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        lesson.marks.take(2).forEach { mark ->
                            GradeBadge(mark.value)
                        }
                        if (lesson.marks.size > 2) {
                            Text(
                                text = "+${lesson.marks.size - 2}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasHomework) {
                    Icon(
                        imageVector = Icons.Rounded.Assignment,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = lesson.homework.first().replace('\n', ' '),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = onEditHomework,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Изменить домашнее задание",
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    Text(
                        text = "Открыть оценки и задания",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Открыть предмет",
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Диалог изменения домашнего задания: выбор предмета (по расписанию недели), выбор дня,
 * ввод нового текста. Всё сохраняется только на этом устройстве.
 */
@Composable
private fun HomeworkEditorDialog(
    state: UiState,
    onEdit: (key: String, text: String) -> Unit,
    onDismiss: () -> Unit
) {
    val items = remember(state.data.days, state.homeworkEdits) {
        homeworkItems(applyHomeworkEdits(state.data.days, state.homeworkEdits))
    }
    val subjects = remember(items, state.data.days) {
        state.data.days
            .flatMap { it.lessons }
            .map { it.discipline }
            .filter { it.isNotBlank() }
            .distinct()
    }
    val subjectsWithHomework = remember(items) {
        items.map { it.lesson.discipline }.filter { it.isNotBlank() }.distinct()
    }
    val dateFormatter = remember { java.time.format.DateTimeFormatter.ofPattern("d MMMM", ru.bars33.diary.data.RU_LOCALE) }

    val preselectSubject = state.editHomeworkSubject
    val preselectDate = state.editHomeworkDate
    var subject by remember(preselectSubject) {
        mutableStateOf(
            preselectSubject?.takeIf { it in subjects }
                ?: subjectsWithHomework.firstOrNull()
                ?: subjects.firstOrNull().orEmpty()
        )
    }
    var dateText by remember(preselectDate) { mutableStateOf(preselectDate.orEmpty()) }

    val datesForSubject = remember(subject, state.data.days) {
        state.data.days
            .filter { day -> day.lessons.any { it.discipline == subject && it.homework.isNotEmpty() } }
            .map { it.date }
            .sorted()
    }
    val selectedDate = remember(subject, dateText, datesForSubject) {
        datesForSubject.firstOrNull { it.toString() == dateText } ?: datesForSubject.firstOrNull()
    }
    val matches = remember(items, subject, selectedDate) {
        items.filter { it.lesson.discipline == subject && (selectedDate == null || it.date == selectedDate) }
    }
    val match = matches.firstOrNull()
    // Исходный текст с сервера (без локальных правок) — для показа и сброса.
    val originalItems = remember(state.data.days) { homeworkItems(state.data.days) }
    val originalMatch = originalItems.firstOrNull { it.key == match?.key }
    val editsInWeek = state.homeworkEdits.count { (key, _) -> items.any { it.key == key } }
    // Текст подставляется для выбранного предмета/дня и сбрасывается при их смене.
    var text by remember(match?.key, match?.text) { mutableStateOf(match?.text.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Домашнее задание") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                val colors = MaterialTheme.colorScheme
                Text(
                    text = "Выберите предмет и день, затем измените текст. Изменения видны только на этом устройстве.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                if (subjects.isEmpty()) {
                    Text(
                        text = "Нет предметов на этой неделе.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Text(
                        text = "Предмет",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 128.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        subjects.forEach { entry ->
                            val selected = entry == subject
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        subject = entry
                                        dateText = ""
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                }
                            ) {
                                Text(
                                    text = entry,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                    if (datesForSubject.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "День",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            datesForSubject.forEach { date ->
                                val selected = date == selectedDate
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            dateText = date.toString()
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    }
                                ) {
                                    Text(
                                        text = date.format(dateFormatter).replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Текст задания",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        placeholder = { Text("Например: № 12, стр. 45") }
                    )
                    if (match != null && originalMatch != null) {
                        val edited = state.homeworkEdits[match.key] != null
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                if (edited) {
                                    Text(
                                        text = "Изменено локально",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.primary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                }
                                Text(
                                    text = "Исходный текст",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = originalMatch.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                TextButton(
                                    onClick = {
                                        onEdit(match.key, "")
                                        text = originalMatch.text
                                    },
                                    enabled = edited,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Text("Сбросить к исходному")
                                }
                            }
                        }
                    }
                    if (editsInWeek > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Правки этой недели: $editsInWeek",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (match != null) onEdit(match.key, text.trim())
                    onDismiss()
                },
                enabled = match != null && text.isNotBlank()
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.extraLarge
    )
}
