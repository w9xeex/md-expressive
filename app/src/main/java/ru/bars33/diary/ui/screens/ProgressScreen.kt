package ru.bars33.diary.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Room
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.bars33.diary.data.DiaryDay
import ru.bars33.diary.data.Mark
import ru.bars33.diary.data.SubjectAverage
import ru.bars33.diary.data.TotalsInfo
import ru.bars33.diary.data.dayTitle
import ru.bars33.diary.data.formatRoom
import ru.bars33.diary.data.markNumber
import ru.bars33.diary.data.withoutImportantTalk
import ru.bars33.diary.ui.AppViewModel
import ru.bars33.diary.ui.LocalAppearance
import ru.bars33.diary.ui.ProgressMode
import ru.bars33.diary.ui.UiState
import ru.bars33.diary.ui.components.ChildSelector
import ru.bars33.diary.ui.components.DayChipRow
import ru.bars33.diary.ui.components.EmptyState
import ru.bars33.diary.ui.components.ErrorBanner
import ru.bars33.diary.ui.components.GradeBadge
import ru.bars33.diary.ui.components.LoadingState
import ru.bars33.diary.ui.components.MetaText
import ru.bars33.diary.ui.components.TextWithLinks
import ru.bars33.diary.ui.components.WeekSwitcher
import ru.bars33.diary.ui.components.formatAverage
import ru.bars33.diary.ui.components.pluralize
import ru.bars33.diary.ui.components.subjectTone
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(
    state: UiState,
    viewModel: AppViewModel,
    listState: LazyListState = rememberLazyListState()
) {
    val colors = MaterialTheme.colorScheme
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val user = state.user
    val child = user?.children?.getOrNull(state.selectedChild) ?: user?.children?.firstOrNull()
    val hasData = state.data.days.isNotEmpty() ||
        state.data.averages?.self?.isNotEmpty() == true ||
        state.data.totals?.subjects?.isNotEmpty() == true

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
                            text = "Успеваемость",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val subtitle = when {
                            state.isDemo -> "Демо-режим" + child?.name?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                            child != null -> listOf(child.name, child.school)
                                .filter { it.isNotBlank() }
                                .joinToString(" · ")
                            else -> "Средние и итоговые оценки"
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
                text = "Загружаем успеваемость…"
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
                    title = "Не удалось загрузить успеваемость",
                    message = "Проверьте подключение к интернету и попробуйте ещё раз."
                )
            }

            else -> ProgressContent(
                state = state,
                viewModel = viewModel,
                padding = padding,
                listState = listState
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProgressContent(
    state: UiState,
    viewModel: AppViewModel,
    padding: PaddingValues,
    listState: LazyListState = rememberLazyListState()
) {
    val colors = MaterialTheme.colorScheme
    val appearance = LocalAppearance.current
    val days = remember(state.data.days, appearance.hideImportantTalk) {
        state.data.days
            .map { it.withoutImportantTalk(appearance.hideImportantTalk) }
            .sortedBy { it.date }
    }
    val averages = state.data.averages?.withoutImportantTalk(appearance.hideImportantTalk)?.self.orEmpty()
    val totals = state.data.totals?.withoutImportantTalk(appearance.hideImportantTalk)
    val children = state.user?.children.orEmpty()
    val weekStart = state.weekStart
    val weekEnd = weekStart.plusDays(6)
    val selectedInWeek = !state.selectedDay.isBefore(weekStart) && !state.selectedDay.isAfter(weekEnd)
    val selectedDate = if (selectedInWeek) state.selectedDay else weekStart
    val daysByDate = remember(days) { days.associateBy { it.date } }
    val selectedDay = daysByDate[selectedDate]
    val subjects = remember(averages, state.progressMode) {
        if (state.progressMode == ProgressMode.TOTALS) emptyList() else averages
    }
    val today = LocalDate.now()

    androidx.compose.runtime.LaunchedEffect(weekStart, state.selectedDay, state.progressMode) {
        if (!selectedInWeek) viewModel.selectDay(weekStart)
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

        item(key = "mode") {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ProgressMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = state.progressMode == mode,
                        onClick = { viewModel.setProgressMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = ProgressMode.entries.size
                        ),
                        icon = {}
                    ) {
                        Text(
                            text = mode.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (state.error != null) {
            item(key = "error") {
                ErrorBanner(message = state.error, onRetry = viewModel::refresh)
            }
        }

        if (state.progressMode == ProgressMode.TOTALS) {
            if (totals == null || totals.subjects.isEmpty()) {
                item(key = "totals-empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = colors.surfaceContainerLow
                    ) {
                        EmptyState(
                            icon = Icons.Rounded.EventNote,
                            title = "Итоговых оценок пока нет",
                            message = "Они появятся, когда учителя выставят оценки за период."
                        )
                    }
                }
            } else {
                item(key = "totals-header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Итоговые оценки",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (totals.period.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.secondaryContainer
                            ) {
                                Text(
                                    text = totals.period,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
                item(key = "totals") {
                    TotalsCard(totals)
                }
            }
        } else {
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

            item(key = "averages-header") {
                val period = state.data.averages?.subPeriod.orEmpty()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedDay == null) "Средние баллы" else dayTitle(selectedDate),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (period.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.secondaryContainer
                        ) {
                            Text(
                                text = period,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (subjects.isEmpty()) {
                item(key = "averages-empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = colors.surfaceContainerLow
                    ) {
                        EmptyState(
                            icon = Icons.Rounded.EventNote,
                            title = "Средних баллов пока нет",
                            message = "Они появятся, когда в дневнике появятся оценки."
                        )
                    }
                }
            } else {
                items(subjects, key = { "avg-${it.subject}" }) { item ->
                    SubjectAverageCard(
                        item = item,
                        day = selectedDay,
                        date = selectedDate
                    )
                }
            }
        }
    }
}

@Composable
private fun SubjectAverageCard(
    item: SubjectAverage,
    day: DiaryDay?,
    date: LocalDate
) {
    val colors = MaterialTheme.colorScheme
    val appearance = LocalAppearance.current
    val tone = subjectTone(item.subject)
    var expanded by rememberSaveable(item.subject, date) { mutableStateOf(false) }
    val lessons = remember(day, item.subject) {
        day?.lessons?.filter { it.discipline == item.subject }.orEmpty().sortedBy { it.number }
    }
    val marks = remember(day, item.subject) {
        day?.lessons
            ?.filter { it.discipline == item.subject }
            ?.flatMap { it.marks }
            .orEmpty()
    }
    Column(Modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(appearance.cornerRadiusDp.dp))
                .clickable { expanded = !expanded },
            shape = RoundedCornerShape(appearance.cornerRadiusDp.dp),
            colors = CardDefaults.cardColors(containerColor = tone.container)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (appearance.compactCards) 10.dp else 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = item.subject,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tone.content,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (day != null && lessons.isNotEmpty()) {
                        val countText = buildString {
                            append(lessons.size)
                            append(' ')
                            append(pluralize(lessons.size, "урок", "урока", "уроков"))
                            if (marks.isNotEmpty()) {
                                append(" · ")
                                append(marks.size)
                                append(' ')
                                append(pluralize(marks.size, "оценка", "оценки", "оценок"))
                            }
                        }
                        Text(
                            text = countText,
                            style = MaterialTheme.typography.labelSmall,
                            color = tone.content.copy(alpha = 0.8f)
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = formatAverage(item.average),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = tone.content
                )
            }
        }

        if (expanded) {
            Spacer(Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = colors.surfaceContainerLow
            ) {
                Column(Modifier.padding(14.dp)) {
                    if (marks.isEmpty() && lessons.isEmpty()) {
                        Text(
                            text = "В этот день уроков по предмету нет.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    } else {
                        lessons.forEachIndexed { index, lesson ->
                            if (index > 0) {
                                Spacer(Modifier.height(8.dp))
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))
                                Spacer(Modifier.height(8.dp))
                            }
                            val time = listOf(lesson.startTime, lesson.endTime)
                                .filter { it.isNotBlank() }
                                .joinToString("–")
                            if (time.isNotBlank()) {
                                MetaText(icon = Icons.Rounded.Schedule, text = time)
                                Spacer(Modifier.height(4.dp))
                            }
                            if (lesson.teacher.isNotBlank()) {
                                MetaText(icon = Icons.Rounded.Person, text = lesson.teacher)
                                Spacer(Modifier.height(4.dp))
                            }
                            if (lesson.room.isNotBlank()) {
                                MetaText(icon = Icons.Rounded.Room, text = formatRoom(lesson.room))
                                Spacer(Modifier.height(4.dp))
                            }
                            if (appearance.showLessonTopics && lesson.topic.isNotBlank()) {
                                Text(
                                    text = "Тема: ${lesson.topic}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Spacer(Modifier.height(4.dp))
                            }
                            if (lesson.homework.isNotEmpty()) {
                                Text(
                                    text = "Домашнее задание",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.primary
                                )
                                lesson.homework.forEach { task ->
                                    TextWithLinks(
                                        text = "• $task",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                            }
                            if (lesson.marks.isNotEmpty()) {
                                lesson.marks.forEach { mark ->
                                    MarkRow(mark)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarkRow(mark: Mark) {
    Row(
        modifier = Modifier.padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GradeBadge(mark.value, size = 30.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            text = mark.description.ifBlank { "Оценка" },
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TotalsCard(totals: TotalsInfo) {
    val colors = MaterialTheme.colorScheme
    val maxValues = totals.subjects.values.maxOfOrNull { it.size } ?: 0
    val columns = maxOf(maxValues, totals.periodTypes.size)
    if (columns == 0) return

    val labels = when {
        totals.periodTypes.size >= columns -> totals.periodTypes.take(columns)
        totals.periodTypes.isNotEmpty() -> totals.periodTypes + List(columns - totals.periodTypes.size) { "" }
        totals.period.isNotBlank() -> listOf(totals.period) + List(columns - 1) { "" }
        else -> List(columns) { "Период ${it + 1}" }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Предмет",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.width(148.dp)
                )
                labels.forEach { label ->
                    Box(
                        modifier = Modifier.width(68.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))
            totals.subjects.forEach { (subject, values) ->
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = subject,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .width(148.dp)
                            .padding(end = 8.dp)
                    )
                    for (index in 0 until columns) {
                        val value = values.getOrNull(index)?.trim().orEmpty()
                        Box(
                            modifier = Modifier.width(68.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (markNumber(value) != null) {
                                GradeBadge(value, size = 30.dp)
                            } else {
                                Text(
                                    text = if (value.isBlank() || value == "0") "—" else value,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(
                    color = colors.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}
