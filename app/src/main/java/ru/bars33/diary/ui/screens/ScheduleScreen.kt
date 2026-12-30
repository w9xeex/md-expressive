package ru.bars33.diary.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Room
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.bars33.diary.data.DiaryDay
import ru.bars33.diary.data.Lesson
import ru.bars33.diary.data.dayTitle
import ru.bars33.diary.data.endOfWeek
import ru.bars33.diary.data.formatDayMonth
import ru.bars33.diary.data.formatRoom
import ru.bars33.diary.data.formatWeekday
import ru.bars33.diary.data.relativeDayLabel
import ru.bars33.diary.data.withoutImportantTalk
import ru.bars33.diary.ui.AppViewModel
import ru.bars33.diary.ui.LocalAppearance
import ru.bars33.diary.ui.UiState
import ru.bars33.diary.ui.components.ChildSelector
import ru.bars33.diary.ui.components.EmptyState
import ru.bars33.diary.ui.components.ErrorBanner
import ru.bars33.diary.ui.components.GradeBadge
import ru.bars33.diary.ui.components.LoadingState
import ru.bars33.diary.ui.components.MetaText
import ru.bars33.diary.ui.components.DayChipRow
import ru.bars33.diary.ui.components.WeekSwitcher
import ru.bars33.diary.ui.components.pluralize
import ru.bars33.diary.ui.components.subjectTone
import java.time.DayOfWeek
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(state: UiState, viewModel: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val user = state.user
    val child = user?.children?.getOrNull(state.selectedChild) ?: user?.children?.firstOrNull()
    val hasData = state.data.days.isNotEmpty()
    val weekStart = state.weekStart
    val weekEnd = weekStart.endOfWeek()
    val selectedInWeek = !state.selectedDay.isBefore(weekStart) && !state.selectedDay.isAfter(weekEnd)
    val selectedDate = if (selectedInWeek) state.selectedDay else weekStart

    LaunchedEffect(weekStart, state.selectedDay) {
        if (!selectedInWeek) viewModel.selectDay(weekStart)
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
                            text = "Расписание",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val subtitle = when {
                            state.isDemo -> "Демо-режим" + child?.name?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                            child != null -> listOf(child.name, child.school)
                                .filter { it.isNotBlank() }
                                .joinToString(" · ")
                            else -> "Уроки по дням недели"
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
                    if (state.isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(end = 16.dp)
                                .size(22.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        IconButton(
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
                text = "Загружаем расписание…"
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
                    title = "Не удалось загрузить расписание",
                    message = "Проверьте подключение к интернету и попробуйте ещё раз."
                )
            }

            else -> ScheduleContent(
                state = state,
                viewModel = viewModel,
                padding = padding,
                selectedDate = selectedDate
            )
        }
    }
}

@Composable
internal fun ScheduleContent(
    state: UiState,
    viewModel: AppViewModel,
    padding: PaddingValues,
    selectedDate: LocalDate
) {
    val colors = MaterialTheme.colorScheme
    val appearance = LocalAppearance.current
    val weekStart = state.weekStart
    val daysByDate = remember(state.data.days, appearance.hideImportantTalk) {
        state.data.days
            .map { it.withoutImportantTalk(appearance.hideImportantTalk) }
            .associateBy { it.date }
    }
    val selectedDay = daysByDate[selectedDate]
    val lessons = remember(selectedDay) { selectedDay?.lessons.orEmpty().sortedBy { it.number } }
    val children = state.user?.children.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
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
                ChildSelector(
                    children = children,
                    selectedIndex = state.selectedChild,
                    onSelect = viewModel::selectChild
                )
            }
        }

        item(key = "week") {
            WeekSwitcher(
                weekStart = weekStart,
                onPrevious = { viewModel.changeWeek(-1) },
                onNext = { viewModel.changeWeek(1) },
                onCurrent = viewModel::goToCurrentWeek
            )
        }

        if (state.error != null) {
            item(key = "error") {
                ErrorBanner(message = state.error, onRetry = viewModel::refresh)
            }
        }

        item(key = "day-chips") {
            DayChipRow(
                weekStart = weekStart,
                selectedDate = selectedDate,
                daysWithContent = remember(daysByDate) {
                    daysByDate.filterValues { it.lessons.isNotEmpty() }.keys
                },
                onSelectDate = { viewModel.selectDay(it) },
                showWeekends = !appearance.hideWeekends
            )
        }

        item(key = "day-header") {
            DayHeader(
                selectedDate = selectedDate,
                day = selectedDay,
                lessonCount = lessons.size
            )
        }

        if (lessons.isEmpty()) {
            item(key = "empty") {
                val relative = relativeDayLabel(selectedDate)
                val kind = selectedDay?.kind?.takeIf { it.isNotBlank() }
                val isSunday = selectedDate.dayOfWeek == DayOfWeek.SUNDAY
                val title = when {
                    kind != null -> kind
                    isSunday -> "Выходной"
                    else -> "Уроков нет"
                }
                val message = when {
                    kind?.contains("каникул", ignoreCase = true) == true ->
                        "Каникулы — лучшее время для отдыха и прогулок."
                    isSunday || kind?.contains("выход", ignoreCase = true) == true ->
                        "Сегодня выходной. Отдохните и наберитесь сил перед новой неделей."
                    kind != null -> "В этот день занятий нет: $kind."
                    relative == "Завтра" -> "На завтра уроки ещё не добавлены. Загляните позже."
                    else -> "В расписании на этот день пока нет уроков. Возможно, изменения ещё не внесены."
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = colors.surfaceContainerLow,
                    contentColor = colors.onSurface
                ) {
                    EmptyState(
                        icon = Icons.Rounded.EventBusy,
                        title = title,
                        message = message,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }
        } else {
            itemsIndexed(
                items = lessons,
                key = { index, lesson ->
                    "lesson-${selectedDate.toEpochDay()}-$index-${lesson.id}-${lesson.number}"
                }
            ) { _, lesson ->
                ScheduleLessonCard(lesson)
            }
        }
    }
}

@Composable
private fun DayHeader(
    selectedDate: LocalDate,
    day: DiaryDay?,
    lessonCount: Int
) {
    val colors = MaterialTheme.colorScheme
    val relative = relativeDayLabel(selectedDate)
    val kind = day?.kind?.takeIf { it.isNotBlank() }
    val today = LocalDate.now()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = relative ?: formatWeekday(selectedDate),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            val subtitle = if (relative != null) {
                dayTitle(selectedDate)
            } else {
                formatDayMonth(selectedDate) + if (selectedDate.year != today.year) " ${selectedDate.year}" else ""
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }
        when {
            lessonCount > 0 -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.primaryContainer
                ) {
                    Text(
                        text = "$lessonCount ${pluralize(lessonCount, "урок", "урока", "уроков")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            kind != null -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.secondaryContainer
                ) {
                    Text(
                        text = kind,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduleLessonCard(lesson: Lesson) {
    val colors = MaterialTheme.colorScheme
    val appearance = LocalAppearance.current
    val tone = subjectTone(lesson.discipline)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(appearance.cornerRadiusDp.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow, contentColor = colors.onSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (appearance.compactCards) 10.dp else 14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.width(64.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tone.container,
                    modifier = Modifier.size(38.dp)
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
                Spacer(Modifier.height(8.dp))
                Text(
                    text = lesson.startTime.ifBlank { "—" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                if (lesson.endTime.isNotBlank()) {
                    Text(
                        text = lesson.endTime,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = lesson.discipline,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (lesson.marks.isNotEmpty()) {
                        Spacer(Modifier.width(8.dp))
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            lesson.marks.take(2).forEach { mark ->
                                GradeBadge(mark.value, size = 30.dp)
                            }
                        }
                    }
                }
                if (appearance.showLessonTopics && lesson.topic.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = lesson.topic,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (lesson.teacher.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    MetaText(
                        icon = Icons.Rounded.Person,
                        text = lesson.teacher,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (lesson.room.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    MetaText(
                        icon = Icons.Rounded.Room,
                        text = formatRoom(lesson.room),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (lesson.homework.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Assignment,
                                contentDescription = null,
                                tint = colors.onSecondaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Есть домашнее задание",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}
