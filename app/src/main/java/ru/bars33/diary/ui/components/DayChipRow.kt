package ru.bars33.diary.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.bars33.diary.data.shortWeekday
import java.time.LocalDate

/**
 * Ряд из семи дней недели — общий компонент выбора дня для «Расписания», «Успеваемости» и «Заданий».
 */
@Composable
fun DayChipRow(
    weekStart: LocalDate,
    selectedDate: LocalDate,
    daysWithContent: Set<LocalDate>,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    showWeekends: Boolean = true
) {
    val today = LocalDate.now()
    val lastOffset = if (showWeekends) 6L else 4L
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        for (offset in 0L..lastOffset) {
            val date = weekStart.plusDays(offset)
            DayChip(
                date = date,
                selected = date == selectedDate,
                isToday = date == today,
                hasContent = date in daysWithContent,
                onClick = { onSelectDate(date) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun DayChip(
    date: LocalDate,
    selected: Boolean,
    isToday: Boolean,
    hasContent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    val container = if (selected) colors.primary else colors.surfaceContainerLow
    val content = if (selected) colors.onPrimary else colors.onSurface
    val border = if (!selected && isToday) BorderStroke(1.5.dp, colors.primary) else null
    // (рамка только у невыбранного «сегодня»)

    Surface(
        modifier = modifier
            .height(68.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = container,
        contentColor = content,
        border = if (selected) null else border
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = shortWeekday(date),
                style = MaterialTheme.typography.labelSmall,
                color = content.copy(alpha = if (selected) 0.9f else 0.7f),
                maxLines = 1
            )
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = content
            )
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(
                        if (hasContent) {
                            if (selected) colors.onPrimary else colors.primary
                        } else {
                            Color.Transparent
                        }
                    )
            )
        }
    }
}
