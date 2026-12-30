package ru.bars33.diary.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.bars33.diary.data.Child
import ru.bars33.diary.data.RU_LOCALE
import ru.bars33.diary.data.markNumber
import ru.bars33.diary.data.relativeWeekLabel
import ru.bars33.diary.data.weekRangeLabel
import ru.bars33.diary.ui.LocalAppearance
import ru.bars33.diary.ui.LocalSubjectColors
import java.time.LocalDate

data class ToneColors(val container: Color, val content: Color)

private val LightSubjectTones = listOf(
    ToneColors(Color(0xFFDDE1FF), Color(0xFF2438A6)),
    ToneColors(Color(0xFFD7F2E3), Color(0xFF146B46)),
    ToneColors(Color(0xFFFFE3C2), Color(0xFF7A4A00)),
    ToneColors(Color(0xFFFFD9E2), Color(0xFF8F2347)),
    ToneColors(Color(0xFFD9ECFF), Color(0xFF0B5A8A)),
    ToneColors(Color(0xFFEADFFF), Color(0xFF5B2EA6)),
    ToneColors(Color(0xFFCFF3F4), Color(0xFF0B5F63)),
    ToneColors(Color(0xFFF2E3C9), Color(0xFF63502A))
)

private val DarkSubjectTones = listOf(
    ToneColors(Color(0xFF2B3F9E), Color(0xFFDDE1FF)),
    ToneColors(Color(0xFF145C3E), Color(0xFFB5F0D0)),
    ToneColors(Color(0xFF6E4600), Color(0xFFFFE0B8)),
    ToneColors(Color(0xFF7E2648), Color(0xFFFFD9E2)),
    ToneColors(Color(0xFF0E4F77), Color(0xFFCDE7FF)),
    ToneColors(Color(0xFF522A94), Color(0xFFE9DDFF)),
    ToneColors(Color(0xFF0C565A), Color(0xFFC5F1F2)),
    ToneColors(Color(0xFF54432A), Color(0xFFF0E0C4))
)

@Composable
fun isDarkScheme(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f

@Composable
fun gradeColors(mark: String): ToneColors {
    val dark = isDarkScheme()
    return when (markNumber(mark)) {
        5 -> if (dark) ToneColors(Color(0xFF0E5A36), Color(0xFFA6F5C4))
        else ToneColors(Color(0xFFC9F2D8), Color(0xFF0B5132))

        4 -> if (dark) ToneColors(Color(0xFF1E448C), Color(0xFFD6E3FF))
        else ToneColors(Color(0xFFD6E3FF), Color(0xFF123A86))

        3 -> if (dark) ToneColors(Color(0xFF6A4A00), Color(0xFFFFE0A6))
        else ToneColors(Color(0xFFFFE0A6), Color(0xFF6B4200))

        2 -> if (dark) ToneColors(Color(0xFF93000A), Color(0xFFFFDAD6))
        else ToneColors(Color(0xFFFFDAD6), Color(0xFF93000A))

        else -> ToneColors(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

@Composable
fun subjectTone(subject: String): ToneColors {
    LocalSubjectColors.current[subject]?.let { custom ->
        val base = Color(custom)
        val content = if (base.luminance() > 0.55f) Color(0xFF1B1B1F) else Color.White
        return ToneColors(base, content)
    }
    val palette = if (isDarkScheme()) DarkSubjectTones else LightSubjectTones
    val index = ((subject.hashCode() % palette.size) + palette.size) % palette.size
    return palette[index]
}

@Composable
fun GradeBadge(
    mark: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val hidden = LocalAppearance.current.hideMarks
    val tone = if (hidden) {
        ToneColors(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
    } else {
        gradeColors(mark)
    }
    val fontSize = when {
        size >= 48.dp -> 20.sp
        size >= 40.dp -> 16.sp
        size >= 34.dp -> 15.sp
        else -> 13.sp
    }
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = size, minHeight = size)
            .animateContentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(tone.container),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (hidden) "•" else mark.trim().uppercase(RU_LOCALE),
            color = tone.content,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
    }
}

@Composable
fun WeekSwitcher(
    weekStart: LocalDate,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onCurrent: () -> Unit,
    modifier: Modifier = Modifier
) {
    val relative = relativeWeekLabel(weekStart)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpressiveFilledTonalIconButton(
                    onClick = onPrevious,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Предыдущая неделя")
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = weekRangeLabel(weekStart),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = relative ?: "Неделя",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ExpressiveFilledTonalIconButton(
                    onClick = onNext,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Следующая неделя")
                }
            }
            if (relative != "Текущая неделя") {
                Spacer(Modifier.height(2.dp))
                TextButton(
                    onClick = onCurrent,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(
                        Icons.Rounded.Today,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Текущая неделя", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun LoadingState(
    modifier: Modifier = Modifier,
    text: String = "Загрузка…"
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ExpressiveContainedLoadingIndicator(
            containerSize = 56.dp,
            indicatorSize = 44.dp
        )
        Spacer(Modifier.height(12.dp))
        M3WavyProgressIndicator(
            progress = 1f,
            modifier = Modifier.width(150.dp),
            isAnimated = true
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ErrorBanner(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Row(
            modifier = Modifier.padding(
                start = 16.dp,
                end = if (onRetry != null) 8.dp else 16.dp,
                top = 12.dp,
                bottom = 12.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            if (onRetry != null) {
                TextButton(
                    onClick = onRetry,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Text("Повторить")
                }
            }
        }
    }
}

@Composable
fun ChildSelector(
    children: List<Child>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (children.size <= 1) return
    var expanded by remember { mutableStateOf(false) }
    val appearance = LocalAppearance.current
    val selected = children.getOrNull(selectedIndex) ?: children.first()

    Box(modifier = modifier.fillMaxWidth()) {
        FilledTonalButton(
            onClick = { expanded = true },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp),
            shape = MaterialTheme.shapes.large,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Ребёнок",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f)
                )
                Text(
                    text = if (appearance.hideName) "•••• •••••"
                    else selected.name.ifBlank { "Ученик ${selectedIndex + 1}" },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Rounded.ExpandMore, contentDescription = null)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            children.forEachIndexed { index, child ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = child.name.ifBlank { "Ученик ${index + 1}" },
                                fontWeight = if (index == selectedIndex) FontWeight.SemiBold else FontWeight.Normal
                            )
                            if (child.school.isNotBlank()) {
                                Text(
                                    text = child.school,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelect(index)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (index == selectedIndex) Icons.Rounded.CheckCircle else Icons.Rounded.Person,
                            contentDescription = null
                        )
                    }
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke()
    }
}

@Composable
fun MetaText(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun formatAverage(value: Double): String = String.format(RU_LOCALE, "%.2f", value)

fun pluralize(count: Int, one: String, few: String, many: String): String {
    val mod100 = count % 100
    val mod10 = count % 10
    return when {
        mod100 in 11..14 -> many
        mod10 == 1 -> one
        mod10 in 2..4 -> few
        else -> many
    }
}
