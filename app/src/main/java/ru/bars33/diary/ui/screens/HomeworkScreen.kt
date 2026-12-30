package ru.bars33.diary.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.bars33.diary.data.HomeworkItem
import ru.bars33.diary.data.dayTitle
import ru.bars33.diary.data.formatRoom
import ru.bars33.diary.data.homeworkItemsWithEdits
import ru.bars33.diary.data.isImportantTalk
import ru.bars33.diary.data.relativeDayLabel
import ru.bars33.diary.ui.AppViewModel
import ru.bars33.diary.ui.LocalAppearance
import ru.bars33.diary.ui.UiState
import ru.bars33.diary.ui.components.ChildSelector
import ru.bars33.diary.ui.components.DayChipRow
import ru.bars33.diary.ui.components.EmptyState
import ru.bars33.diary.ui.components.ErrorBanner
import ru.bars33.diary.ui.components.LoadingState
import ru.bars33.diary.ui.components.MetaText
import ru.bars33.diary.ui.components.SectionHeader
import ru.bars33.diary.ui.components.WeekSwitcher
import ru.bars33.diary.ui.components.TextWithLinks
import ru.bars33.diary.ui.components.pluralize
import ru.bars33.diary.ui.components.subjectTone
import java.time.LocalDate
import kotlin.math.roundToInt

private enum class HomeworkFilter(val label: String) {
    ALL("Все"),
    TODO("К выполнению"),
    DONE("Готово")
}

private data class HomeworkEmptyInfo(
    val icon: ImageVector,
    val title: String,
    val message: String
)

private fun homeworkEmptyInfo(noItemsAtAll: Boolean, filter: HomeworkFilter): HomeworkEmptyInfo = when {
    noItemsAtAll -> HomeworkEmptyInfo(
        icon = Icons.Rounded.Assignment,
        title = "На этот день заданий нет",
        message = "Возможно, учителя ещё не добавили домашнее задание. Выберите другой день или обновите данные."
    )
    filter == HomeworkFilter.TODO -> HomeworkEmptyInfo(
        icon = Icons.Rounded.CheckCircle,
        title = "На этот день всё выполнено!",
        message = "Все задания на выбранный день отмечены как выполненные."
    )
    filter == HomeworkFilter.DONE -> HomeworkEmptyInfo(
        icon = Icons.Rounded.RadioButtonUnchecked,
        title = "На этот день пока ничего не выполнено",
        message = "Отмечайте выполненные задания за выбранный день, и они появятся здесь."
    )
    else -> HomeworkEmptyInfo(
        icon = Icons.Rounded.Assignment,
        title = "Заданий нет",
        message = "На выбранный день домашних заданий нет."
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeworkScreen(
    state: UiState,
    viewModel: AppViewModel,
    listState: LazyListState = rememberLazyListState()
) {
    val colors = MaterialTheme.colorScheme
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val user = state.user
    val child = user?.children?.getOrNull(state.selectedChild) ?: user?.children?.firstOrNull()
    val hasData = state.data.days.isNotEmpty()
    val weekStart = state.weekStart
    val weekEnd = weekStart.plusDays(6)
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
                            text = "Домашние задания",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        val subtitle = when {
                            state.isDemo -> "Демо-режим" + child?.name?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                            child != null -> listOf(child.name, child.school)
                                .filter { it.isNotBlank() }
                                .joinToString(" · ")
                            else -> "Задания на неделю"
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
                text = "Загружаем задания…"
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
                    title = "Не удалось загрузить задания",
                    message = "Проверьте подключение к интернету и попробуйте ещё раз."
                )
            }

            else -> HomeworkContent(
                state = state,
                viewModel = viewModel,
                padding = padding,
                listState = listState,
                selectedDate = selectedDate
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeworkContent(
    state: UiState,
    viewModel: AppViewModel,
    padding: PaddingValues,
    listState: LazyListState = rememberLazyListState(),
    selectedDate: LocalDate = state.selectedDay
) {
    val colors = MaterialTheme.colorScheme
    val appearance = LocalAppearance.current
    val items = remember(state.data.days, state.homeworkEdits, appearance.hideImportantTalk) {
        homeworkItemsWithEdits(state.data.days, state.homeworkEdits)
            .filterNot { appearance.hideImportantTalk && it.lesson.isImportantTalk() }
    }
    val dayItems = remember(items, selectedDate) {
        items.filter { it.date == selectedDate }
    }
    val doneCount = dayItems.count { it.key in state.homeworkDone }
    var filterName by rememberSaveable { mutableStateOf(HomeworkFilter.ALL.name) }
    val filter = HomeworkFilter.entries.firstOrNull { it.name == filterName } ?: HomeworkFilter.ALL
    val filtered = remember(dayItems, filterName, state.homeworkDone) {
        dayItems.filter { item ->
            when (filter) {
                HomeworkFilter.ALL -> true
                HomeworkFilter.TODO -> item.key !in state.homeworkDone
                HomeworkFilter.DONE -> item.key in state.homeworkDone
            }
        }
    }
    val children = state.user?.children.orEmpty()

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
                weekStart = state.weekStart,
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
                weekStart = state.weekStart,
                selectedDate = selectedDate,
                daysWithContent = remember(items) { items.map { it.date }.toSet() },
                onSelectDate = { viewModel.selectDay(it) },
                showWeekends = !appearance.hideWeekends
            )
        }

        item(key = "progress") {
            val allDone = dayItems.isNotEmpty() && doneCount == dayItems.size
            HomeworkProgressCard(
                done = doneCount,
                total = dayItems.size,
                allDone = allDone,
                onToggleAll = {
                    viewModel.setHomeworkDone(dayItems.map { it.key }, !allDone)
                }
            )
        }

        item(key = "filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HomeworkFilter.entries.forEach { entry ->
                    val selected = entry == filter
                    FilterChip(
                        selected = selected,
                        onClick = { filterName = entry.name },
                        label = { Text(entry.label) },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(FilterChipDefaults.IconSize)
                                )
                            }
                        } else {
                            null
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.secondaryContainer,
                            selectedLabelColor = colors.onSecondaryContainer,
                            selectedLeadingIconColor = colors.onSecondaryContainer
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty") {
                val info = homeworkEmptyInfo(dayItems.isEmpty(), filter)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = colors.surfaceContainerLow,
                    contentColor = colors.onSurface
                ) {
                    EmptyState(
                        icon = info.icon,
                        title = info.title,
                        message = info.message,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }
        } else {
            item(key = "hw-header") {
                HomeworkDayHeader(date = selectedDate, items = dayItems, doneKeys = state.homeworkDone)
            }
            items(items = filtered, key = { it.key }) { item ->
                HomeworkCard(
                    item = item,
                    done = item.key in state.homeworkDone,
                    onToggle = { viewModel.toggleHomeworkDone(item.key) }
                )
            }
        }

        item(key = "footer") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Отметки «Выполнено» и правки хранятся только на этом устройстве и не отправляются в сервис.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HomeworkProgressCard(
    done: Int,
    total: Int,
    allDone: Boolean,
    onToggleAll: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val fraction = if (total > 0) done.toFloat() / total else 0f
    val percent = (fraction * 100f).roundToInt()

    Card(
        modifier = Modifier.fillMaxWidth(),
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
                        text = "Выполнено",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = done.toString(),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimaryContainer
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "из $total",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onPrimaryContainer.copy(alpha = 0.8f),
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }
                Surface(
                    modifier = Modifier.size(58.dp),
                    shape = CircleShape,
                    color = colors.primary
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$percent%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimary
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = colors.primary,
                trackColor = colors.onPrimaryContainer.copy(alpha = 0.15f),
                strokeCap = StrokeCap.Round
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .toggleable(
                        value = allDone,
                        enabled = total > 0,
                        role = Role.Checkbox,
                        onValueChange = { onToggleAll() }
                    )
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = allDone,
                    onCheckedChange = null,
                    enabled = total > 0,
                    colors = CheckboxDefaults.colors(
                        checkedColor = colors.onPrimaryContainer,
                        uncheckedColor = colors.onPrimaryContainer.copy(alpha = 0.7f),
                        checkmarkColor = colors.primaryContainer
                    )
                )
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (allDone) {
                            "Все задания на день выполнены"
                        } else {
                            "Отметить все задания за день"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.onPrimaryContainer
                    )
                    if (total > 0) {
                        Text(
                            text = "Выполнено $done из $total",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPrimaryContainer.copy(alpha = 0.75f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeworkDayHeader(
    date: LocalDate,
    items: List<HomeworkItem>,
    doneKeys: Set<String>
) {
    val colors = MaterialTheme.colorScheme
    val done = items.count { it.key in doneKeys }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = dayTitle(date),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            relativeDayLabel(date)?.let { relative ->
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
        val subtitle = buildString {
            append(items.size)
            append(' ')
            append(pluralize(items.size, "задание", "задания", "заданий"))
            if (done > 0) {
                append(" · выполнено ")
                append(done)
            }
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant
        )
    }
}

@Composable
private fun HomeworkCard(
    item: HomeworkItem,
    done: Boolean,
    onToggle: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val appearance = LocalAppearance.current
    val tone = subjectTone(item.lesson.discipline)
    val shape = RoundedCornerShape(appearance.cornerRadiusDp.dp)
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val meta = listOfNotNull(
        item.lesson.startTime.takeIf { it.isNotBlank() },
        item.lesson.room.takeIf { it.isNotBlank() }?.let(::formatRoom)
    ).joinToString(" · ")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .toggleable(
                value = done,
                role = Role.Checkbox,
                onValueChange = { onToggle() }
            ),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (done) colors.surfaceContainerLowest else colors.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 14.dp, top = 10.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Checkbox(
                checked = done,
                onCheckedChange = null,
                modifier = Modifier.padding(top = 2.dp)
            )
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = tone.container
                ) {
                    Text(
                        text = item.lesson.discipline,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tone.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Top) {
                    TextWithLinks(
                        text = item.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (done) colors.onSurfaceVariant else colors.onSurface,
                        maxLines = Int.MAX_VALUE,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(item.text))
                            Toast.makeText(context, "Домашнее задание скопировано", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Копировать домашнее задание",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                if (meta.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    MetaText(icon = Icons.Rounded.Schedule, text = meta)
                }
            }
        }
    }
}
