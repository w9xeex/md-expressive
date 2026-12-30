package ru.bars33.diary.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Room
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.bars33.diary.data.Lesson
import ru.bars33.diary.data.dayTitle
import ru.bars33.diary.data.formatRoom
import ru.bars33.diary.ui.LocalAppearance
import ru.bars33.diary.ui.UiState
import ru.bars33.diary.ui.components.GradeBadge
import ru.bars33.diary.ui.components.TextWithLinks
import ru.bars33.diary.ui.components.formatAverage
import ru.bars33.diary.ui.components.subjectTone
import java.time.LocalDate

/**
 * Полноэкранная шторка урока в духе МЭШ Expressive: предмет, оценка, время/кабинет/учитель,
 * задание на урок, оценки с описаниями, комментарий и переход ко всем оценкам по предмету.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LessonDetailSheet(
    lesson: Lesson,
    date: LocalDate,
    state: UiState,
    onEditHomework: () -> Unit,
    onOpenSubjectStats: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val appearance = LocalAppearance.current
    val tone = subjectTone(lesson.discipline)
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---- Шапка урока: предмет, дата, оценка и чипы с деталями ----
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = colors.surfaceContainerLow,
                contentColor = colors.onSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(tone.container),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = null,
                                tint = tone.content,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = lesson.discipline,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitle = buildString {
                                append(dayTitle(date))
                                if (lesson.number > 0) {
                                    append(" · урок ")
                                    append(lesson.number)
                                }
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                        if (lesson.marks.isNotEmpty()) {
                            Spacer(Modifier.width(8.dp))
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                GradeBadge(lesson.marks.first().value, size = 48.dp)
                                if (lesson.marks.size > 1) {
                                    Text(
                                        text = "+${lesson.marks.size - 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (lesson.topic.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        TextWithLinks(
                            text = lesson.topic,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val time = listOf(lesson.startTime, lesson.endTime)
                            .filter { it.isNotBlank() }
                            .joinToString(" – ")
                        if (time.isNotBlank()) {
                            DetailChip(Icons.Rounded.Schedule, time)
                        }
                        if (lesson.room.isNotBlank()) {
                            DetailChip(Icons.Rounded.Room, formatRoom(lesson.room))
                        }
                        if (lesson.teacher.isNotBlank()) {
                            DetailChip(Icons.Rounded.Person, lesson.teacher)
                        }
                    }
                }
            }

            // ---- Задание на урок ----
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = colors.surfaceContainerLow,
                contentColor = colors.onSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Assignment,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Заданное на этот урок задание",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (!appearance.hideHomework) {
                            IconButton(onClick = onEditHomework) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Изменить домашнее задание",
                                    tint = colors.primary
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    when {
                        appearance.hideHomework -> Text(
                            text = "Домашние задания скрыты режимом приватности.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )

                        lesson.homework.isEmpty() -> Text(
                            text = "На этот урок задание не задано.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )

                        else -> lesson.homework.forEachIndexed { index, homework ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                TextWithLinks(
                                    text = homework,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(vertical = 6.dp)
                                )
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(homework))
                                        Toast.makeText(
                                            context,
                                            "Домашнее задание скопировано",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Копировать домашнее задание",
                                        tint = colors.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (index != lesson.homework.lastIndex) {
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                            }
                        }
                    }
                }
            }

            // ---- Оценки за урок с описаниями ----
            if (lesson.marks.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = colors.surfaceContainerLow,
                    contentColor = colors.onSurface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Оценки за урок",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        lesson.marks.forEachIndexed { index, mark ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GradeBadge(mark.value, size = 34.dp)
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = mark.description.ifBlank { "Оценка" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (index != lesson.marks.lastIndex) {
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                            }
                        }
                    }
                }
            }

            // ---- Комментарий и посещаемость ----
            if (lesson.comment.isNotBlank() || lesson.attendance.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = colors.surfaceContainerLow,
                    contentColor = colors.onSurface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (lesson.comment.isNotBlank()) {
                            Text(
                                text = "Комментарий учителя",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.primary
                            )
                            TextWithLinks(
                                text = lesson.comment,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                        lesson.attendance.takeIf { it.isNotBlank() }?.let { attendance ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.tertiaryContainer,
                                contentColor = colors.onTertiaryContainer
                            ) {
                                Text(
                                    text = "Посещаемость: $attendance",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // ---- Средний балл по предмету и кнопка «Статистика» ----
            val average = state.data.averages?.self
                ?.firstOrNull { it.subject.trim().equals(lesson.discipline.trim(), ignoreCase = true) }
                ?.average
            val averageText = when {
                appearance.hideMarks -> "•.••"
                average != null -> formatAverage(average)
                else -> "—"
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = colors.tertiaryContainer,
                contentColor = colors.onTertiaryContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Оценки по предмету",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onTertiaryContainer.copy(alpha = 0.8f)
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = averageText,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "средний балл за период",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onTertiaryContainer.copy(alpha = 0.8f),
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    FilledTonalButton(onClick = onOpenSubjectStats) {
                        Text("Статистика")
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailChip(icon: ImageVector, text: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceContainerHighest,
        contentColor = colors.onSurface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
